# 零拷贝与写入流控：write 之后数据去了哪

> 标签：Netty、零拷贝、背压

`channel.write(msg)` 返回的时候，数据并没有发出去。它只是被放进了一个链表，真正的 `send`/`write` 发生在 `flush`（或者 EventLoop 下一轮自动 flush）。理解这条链路，才能理解为什么服务端会突然堆外内存暴涨、为什么 `isWritable()` 是背压的抓手、为什么"零拷贝"在 SSL 场景下会失效。

## 一、"零拷贝"其实是四件事

这个词被用得太泛，至少包括四种不同的东西：

| 层面 | 手段 | 省掉的是 |
| --- | --- | --- |
| 系统调用 | `sendfile`（`FileRegion`） | 内核态↔用户态的一次拷贝 |
| 内存映射 | `mmap` | 同上，但可随机访问 |
| Netty 内存层 | `CompositeByteBuf` / `slice` / `wrappedBuffer` | 用户态内的数组拷贝 |
| 协议层 | 直接传 `ByteBuf` 而不转 `byte[]` | 一次装箱/解箱与数组复制 |

真正影响吞吐的是前两种，真正影响代码写法的是后两种。

```java
// 文件发送：走 sendfile，数据不进 JVM 堆
FileRegion region = new DefaultFileRegion(fileChannel, 0, fileChannel.size());
ctx.writeAndFlush(region);
```

`FileRegion` 的收益很清楚：一个 500MB 的文件，走堆内 `byte[]` 要经历"读进堆→拷到堆外→交给 socket"，两次完整的内存带宽；走 `sendfile` 只有内核态内部的 DMA。**但它和 SSL 不兼容**——加密必须看见明文，内核没法替你加密。所以 TLS 场景要用 `ChunkedFile` + `ChunkedWriteHandler`，让数据分块经过 `SslHandler`。

![四条零拷贝路径各自省掉哪一次拷贝](assets/netty-08-zero-copy.svg)

## 二、write 到 socket 的完整路径

```text
channel.write(msg)
  └─ pipeline 反向传播（编码器依次处理）
      └─ HeadContext.write → unsafe.write(msg, promise)
          └─ ChannelOutboundBuffer.addMessage(msg)   // 入链表，未发送
channel.flush()
  └─ ChannelOutboundBuffer.addFlush()               // 标记可写
      └─ flush0() → doWrite() → socket.write(...)   // 真正尝试写
          └─ 写不完 → 注册 OP_WRITE，等下次可写事件继续
```

三个推论，每条都能解释一类线上问题：

1. **只 `write` 不 `flush` = 数据不发**。除了 EventLoop 每轮结束的自动 flush（有 `FlushConsolidationHandler` 时），没人会替你 flush。
2. **`write` 的 `ChannelFuture` 完成不代表数据到了对端**，只代表写进了内核缓冲区（`doWrite` 成功）。
3. **写不完的数据继续留在 `ChannelOutboundBuffer`**，而且它是**堆外/池化内存**——慢消费者会让它越积越多。

`ChannelOutboundBuffer` 里存的是"待写消息链"，每条消息可能是 `ByteBuf`、`FileRegion` 或一个 `Entry`。它同时维护一个**总字节数**，这个数就是水位线判断的依据。

## 三、水位线与 isWritable

```java
.childOption(ChannelOption.WRITE_BUFFER_WATER_MARK,
        new WriteBufferWaterMark(32 * 1024, 64 * 1024))   // 低 / 高
```

- 未发送字节数 > **高水位**（默认 64KB）→ `channel.isWritable()` 变 false，`channelWritabilityChanged` 触发。
- 降到 **低水位**（默认 32KB）以下 → 恢复 true。

**它不是自动刹车**，只是一个信号。你不看它，它什么也不做，缓冲区照样涨到 OOM。

正确的用法是在业务侧按这个信号生产：

```java
if (!ctx.channel().isWritable()) {
    // 别硬写：暂停上游（消息队列、数据库游标、文件读取），注册可写回调后再继续
    pendingSource.pause();
    ctx.channel().closeFuture().addListener(f -> pendingSource.close());
}
```

对服务端推送场景（IM、行情、SSE），典型做法是：`channelWritabilityChanged` 里把该 Channel 挂到"慢消费者"列表，暂停给它推数据，或者干脆断开——**推送系统里，宁可断开也不能无限缓冲**，一个卡住的客户端吃掉几百 MB 堆外内存是完全可以发生的。

![write → ChannelOutboundBuffer → flush 的水位线路径](assets/netty-08-write-flow.svg)

## 四、`autoRead=false` 与读侧背压

写侧靠水位线，读侧靠 `AUTO_READ`：

```java
.childOption(ChannelOption.AUTO_READ, false)
```

关掉自动读之后，EventLoop 不再主动从 socket 读，直到你显式 `ctx.read()`。这是"消费端处理不过来就别收"的实现方式——比读进内存再丢弃要诚实得多。

典型用法是**处理完一批再读下一批**：

```java
@Override
public void channelReadComplete(ChannelHandlerContext ctx) {
    if (queue.isEmpty()) {
        ctx.read();          // 上一批处理完了，允许再读
    }
}
```

代价是**吞吐会下降**（读的时机由业务控制，可能空转），所以只在对延迟不敏感、但对内存敏感的场景用。

## 五、批量 flush：`FlushConsolidationHandler`

在 pipeline 里放一个 `FlushConsolidationHandler`（Netty 4.1 自带，`explicitFlushAfterFlushes` 参数控制阈值），它会把一轮事件循环内多次 `flush()` 合并成一次系统调用。

```java
pipeline.addLast(new FlushConsolidationHandler(256, true));
```

适用：一个 `channelRead` 里连写多条消息的场景（RPC 批量响应、游戏帧同步）。**别在延迟敏感的应答路径上随便开**——它在合并期间会让数据多等一个事件循环周期（默认 1ms 级），对 P99 敏感的场景要先量。

## 六、零拷贝在响应式栈里变了形

如果用的是 Reactor Netty / WebFlux，同样的机制换了名字：

- `write` 对应 `NettyOutbound.send(Publisher)`；
- 水位线对应 `request(n)` 的预取（`limitRate`）；
- `FlushConsolidationHandler` 由框架自动装配；
- 但**堆外内存的归属问题没变**：`DataBuffer` 仍然包着 `ByteBuf`，仍然靠引用计数，仍然会在异常路径和取消订阅时漏。

所以第 05 篇那三条引用计数规则，在响应式栈里一字不改地适用。

## 七、排查这类问题的三个观察点

1. **`ChannelOutboundBuffer` 的总字节数**：没有直接指标，但 `PendingWriteBytes` 在 Micrometer 的 Netty 集成里有；自己实现的话在 `channelWritabilityChanged` 里打点。
2. **`isWritable()` 长时间为 false**：说明对端读得太慢或链路拥塞，这时候内存增长是果不是因。
3. **堆外内存曲线与连接数脱钩**：某个连接持续积压，用 `ss -tn` 看它的 `Recv-Q`/`Send-Q` 能直接定位。

下一篇转个方向：连接不会永远活着。心跳、空闲检测、断线重连，是长连接服务能长期跑下去的三件基础设施。
