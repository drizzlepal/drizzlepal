# ByteBuf 与内存管理：谁负责把这块内存还回去

> 标签：Netty、ByteBuf、内存管理

Netty 的内存问题是那种"不出事则已，出事就是事故"的类型。堆内对象有 GC 兜底，堆外的 `DirectByteBuf` 没有——漏一个，进程的 RSS 就一直涨，直到 `OutOfMemoryError: Direct buffer memory` 或者被容器 OOMKill 掉，而堆 dump 里什么都看不到。

所以这篇不是 ByteBuf 的 API 罗列，而是回答三个问题：**这块内存从哪来、被谁持有着、什么时候还**。搞清这三个，`IllegalReferenceCountException` 和 LEAK 日志就不会再是玄学。

## 一、ByteBuf 相比 ByteBuffer 改了什么

`ByteBuffer` 只有一个 `position`，读和写要来回 `flip()`，一旦忘了就是读到自己刚写的垃圾。`ByteBuf` 把它拆成两个指针：

```text
+-------------------+------------------+------------------+
|   可丢弃（已读）   |  可读（未读数据）  |    可写（空闲）   |
+-------------------+------------------+------------------+
0             readerIndex         writerIndex        capacity
```

- `readableBytes() = writerIndex - readerIndex`，对应"还有多少没读"
- `writableBytes() = capacity - writerIndex`，写满时按需扩容到 `maxCapacity`
- `discardReadBytes()` 把已读部分挪走（会有一次内存拷贝，别在热路径频繁调）
- `clear()` 只重置两个指针，不擦数据

第二个差别是**引用计数**。`ByteBuf` 实现了 `ReferenceCounted`，`refCnt` 归零时才真正释放。这意味着它的生命周期不能交给 GC，必须由代码显式归还。

第三类是"视图"能力：`slice()` / `duplicate()` / `readRetainedSlice()` 生成的新 buffer 与原 buffer **共享同一块内存和同一个引用计数**。这一点是所有 double-free 和 use-after-free 的源头。

## 二、三类缓冲区：先选对容器

| 类型 | 内存位置 | 创建方式 | 什么时候用 |
| --- | --- | --- | --- |
| Heap | JVM 堆 | `Unpooled.heapBuffer()` / `PooledByteBufAllocator.heapBuffer()` | 需要 `array()` 直接拿数组、做纯计算 |
| Direct | 堆外 | `PooledByteBufAllocator.directBuffer()`（默认） | 网络读写，省掉一次内核↔堆的拷贝 |
| Composite | 取决于子 buffer | `CompositeByteBuf` / `Unpooled.wrappedBuffer(a, b)` | 拼多个片段而不拷贝 |

网络路径默认走 Direct，原因很实在：socket 读写的目标就是内核缓冲区，堆内数组必须先拷到堆外再交给 `read()`，一次大包就是两次内存带宽。代价是分配和释放比堆内贵——所以 Netty 又加了一层池化。

## 三、池化内存：Arena → Chunk → Page → Subpage

`PooledByteBufAllocator` 默认开启（`-Dio.netty.allocator.type=pooled|unpooled`）。它的结构是典型的两级分配：

```text
PooledByteBufAllocator
 ├─ PoolArena（direct 与 heap 各一组，数量约 2 × CPU 核数）
 │   ├─ PoolChunk（默认 16MB，按完全二叉树管理）
 │   │   ├─ Page（默认 8KB，chunk 的叶子节点）
 │   │   └─ Subpage（小于 8KB 的请求，在同一 Page 内切分，tiny/small/normal 三档）
 │   └─ PoolSubpage 链表（按 size class 归位，便于快速复用）
 └─ PoolThreadCache（每线程 tiny/small/normal 三级缓存）
```

分配路径是这样走的：

1. 先看 **`PoolThreadCache`**。线程私有的缓存命中就直接返回，完全无锁——这是绝大多数请求的真实路径。
2. 缓存没有，进 **`PoolArena`** 分配。arena 有自己的锁（`synchronized` 或 `ConcurrentHashMap` 视实现），相同 size 的请求会先查 subpage 链表。
3. 还不够，从 **`PoolChunk`** 里找连续 page；chunk 用完就再申请一个 16MB 的大块（这一层直接向 `ByteBuffer.allocateDirect` 要）。

三个可调参数，多数场景不用动，但值得知道：

- `-Dio.netty.allocator.pageSize` / `maxOrder`：决定 page 大小与 chunk 大小（`chunkSize = pageSize << maxOrder`）。
- `-Dio.netty.allocator.numDirectArenas` / `numHeapArenas`：arena 数量，默认按核数取，容器里核数虚高会浪费内存。
- `-Dio.netty.allocator.useCacheForAllThreads=false`：给非 EventLoop 线程（业务池）关掉线程缓存，线程数多时能省一大块。

**内存账本**：`PooledByteBufAllocatorMetric` 能读到 `numArenas`、`chunkSize`、`directArenas()` 的每 arena 指标（`chunkSize`、`normalCacheSize`、`smallCacheSize` 等）。线上想确认"池子是不是真的在复用"，看 `PoolArenaMetric.numActiveAllocations()` 与 chunk 数的增长关系，比看 RSS 可靠。

![ByteBuf 的结构与池化分配路径](assets/netty-05-bytebuf.svg)

## 四、引用计数：三条规则

```java
ByteBuf buf = ctx.alloc().buffer();
try {
    buf.writeBytes(data);          // refCnt = 1
    ctx.write(buf);                // 所有权转移给写出队列，不要再碰 buf
} catch (Throwable t) {
    ReferenceCountUtil.release(buf);  // 只在没交出去的时候还
    throw t;
}
```

规则一：**谁最后持有，谁释放**。入站的 `msg` 交到你手里时 `refCnt=1`，你读完必须 `release()`；出站的 buffer 交给 `write()` 后由写出队列在 flush 完成后释放。

规则二：**`retain()` 与 `release()` 必须配对**。`slice()` / `duplicate()` / `retainedSlice()` 出来的视图，`refCnt` 是共享的——release 任意一个视图，原 buffer 都可能被释放。要安全地留下一个引用，用 `retainedSlice()`（内部 `retain`）而不是 `slice()`。

规则三：**别信"反正 GC 会回收"**。堆内 buffer 泄漏最终会被 GC 带走，堆外不会。`refCnt` 不为 0 的 Direct buffer 永远不会释放。

几处容易漏的内存责任点：

- **`SimpleChannelInboundHandler`** 帮你 `release` 了（`autoRelease=true` 默认），换成 `ChannelInboundHandlerAdapter` 就全归你。这是最常见的"一会儿漏一会儿 double free"的根因——两种基类混用。
- **`MessageToByteEncoder`** 里 `out` 是框架给的，别自己 `release`；但编错了中途抛异常，框架会释放。
- **`writeAndFlush` 之后再 `release`** = double free，会抛 `IllegalReferenceCountException`。
- **异步回调里用 buffer**：`ctx.write(buf).addListener(f -> buf.getByte(0))` —— 这时 buffer 可能已经被释放，要 `retain()` 一份进去。

![引用计数的责任转移与常见泄漏点](assets/netty-05-refcount.svg)

## 五、泄漏检测：怎么用、怎么读

`ResourceLeakDetector` 采样追踪未释放的 buffer，级别由 `-Dio.netty.leakDetection.level` 控制：

| 级别 | 采样开销 | 适用 |
| --- | --- | --- |
| `disabled` | 0 | 不推荐 |
| `simple` | 约 1%（默认） | 生产可开 |
| `advanced` | 更高 | 预发/压测 |
| `paranoid` | 每个 buffer 都追（`targetRecords=113`） | 只在本机复现 |

报错长这样：

```text
LEAK: ByteBuf.release() was not called before it's garbage-collected.
Recent access records:
 #1: io.netty.buffer.ByteBufUtil.appendSummary(...)
Created at:
 #1: io.netty.buffer.PooledByteBufAllocator.newDirectBuffer(...)
 #2: io.netty.buffer.AbstractByteBufAllocator.directBuffer(...)
 #3: com.example.MyHandler.channelRead(MyHandler.java:42)
```

**看 `Created at` 里第一个出现在自己包名下的栈**，那就是漏掉的地方。`paranoid` 只在本机开，别带上生产——它的采样是所有 buffer，吞吐会掉一个量级。

## 六、堆外上限：`-XX:MaxDirectMemorySize` 管不管用

结论有点反直觉：**默认情况下 Netty 自己记账，不看 `-XX:MaxDirectMemorySize`**。

`PlatformDependent` 读 `-Dio.netty.maxDirectMemory`：

- 不设或为负（默认）：走"无 cleaner"的分配方式，自己维护计数，上限取估算的 `MaxDirectMemory`。
- `=0`：放弃自管理，回到 JDK 的 `ByteBuffer.allocateDirect`，这时 `-XX:MaxDirectMemorySize` 才生效。
- `>0`：把上限固定成这个值。

所以排查堆外 OOM 时，先确认到底谁在管账。容器里更麻烦——`Runtime.maxMemory()` 读的是容器限制，而堆外估算可能不准，建议显式设 `-Dio.netty.maxDirectMemory=<实际允许值>`，让 OOM 发生在你能看到指标的地方，而不是被内核杀掉。

## 七、几条能落地的规矩

1. **handler 只选一种基类**，要么统一 `SimpleChannelInboundHandler`，要么统一手动 `release`。混用是最高频的泄漏源。
2. **不要在 handler 之外长期持有 `ByteBuf`**。真要留，`retainedDuplicate()` 存一份，用完 `release`。
3. **大包场景设 `maxCapacity`**，别让 `writeBytes` 默默扩到几百 MB。
4. **压测时开 `advanced`**，生产留 `simple`；`paranoid` 只在本机。
5. **监控 `PlatformDependent.usedDirectMemory()`**，把它和池化指标一起打到 dashboard，比等 OOM 强。

下一篇换个话题：粘包拆包。上面这些 buffer 最终要在解码器里被切成一条条消息，切错的表现是"偶尔少一条"或者"解析到一半报错"。
