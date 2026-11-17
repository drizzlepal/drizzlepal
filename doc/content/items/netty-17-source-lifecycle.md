# 源码解析：一次请求的完整生命周期，从 bind 到 doWrite

> 标签：Netty、源码解析、请求生命周期

排查"请求没响应"时，最难的不是看日志，而是先确定这个连接现在停在哪一跳：是没 accept、没注册、没读，还是读了但没写出去？这四个位置的现象在某些监控上长得一样——连接是 ESTABLISHED，服务端 CPU 不高，客户端就是收不到回应。

这篇按 4.1.x 的调用链把这条路走一遍，每一跳给到类名和方法名，方便直接下断点。顺序是：装配 → 绑定 → accept → 转交 worker → 读 → 解码 → 写 → 收尾。看完之后，上面那句"停在哪一跳"应该能落到具体某一帧。

## 一、bind：注册发生在绑定之前

`AbstractBootstrap.bind(port)` 先 `validate()`，然后 `initAndRegister()`：

```text
bind()
└─ initAndRegister()
   ├─ channelFactory.newChannel()          // 反射 new NioServerSocketChannel
   ├─ init(channel)                        // ServerBootstrap: 装 ServerBootstrapAcceptor、设 option
   └─ config().group().register(channel)   // 提交给 boss EventLoop
```

`register` 是异步的：`register0` 被包成 task 塞进 boss 线程的队列。真正干活的是 `AbstractChannel$AbstractUnsafe.register0`，顺序很关键：

```java
doRegister();                              // javaChannel().register(selector, 0, this)
neverRegistered = false;
registered = true;
pipeline.invokeHandlerAddedIfNeeded();
safeSetSuccess(promise);
pipeline.fireChannelRegistered();
if (isActive()) {
    if (firstRegistration) pipeline.fireChannelActive();
    else if (config().isAutoRead()) beginRead();
}
```

`doRegister` 传的 `interestOps` 是 **0**，不是 `OP_ACCEPT`。理由很实在：`ServerSocketChannel` 这时还没 bind，如果 selector 立刻报 accept 就绪，`accept()` 会抛 `NotYetBoundException`。注册这一跳只做"把 fd 挂进 selector"，关心什么事件是后面的事。

`invokeHandlerAddedIfNeeded()` 是另一个容易被忽略的点。在 channel 注册之前 `addLast` 的 handler，`handlerAdded` 不会当场调用；pipeline 会把它挂进待执行链表，等注册完成再统一执行。`ChannelInitializer.initChannel` 就发生在这里——所以它跑在 EventLoop 线程上、跑在 `fireChannelRegistered` 之前，而不是在 `addLast` 那一行。

`initAndRegister` 返回后，`doBind0` 再提交一次：

```java
channel.eventLoop().execute(() -> channel.bind(localAddress, promise)
        .addListener(ChannelFutureListener.CLOSE_ON_FAILURE));
```

`channel.bind` → `pipeline.bind` → `HeadContext.bind` → `unsafe.bind` → `doBind` → `javaChannel().bind(localAddress, config().getBacklog())`。`SO_BACKLOG` 在这里进入内核，超过 `somaxconn` 的部分会被静默截断。

绑定成功后，`AbstractUnsafe.bind` 的结尾是：

```java
if (!wasActive && isActive()) {
    invokeLater(() -> pipeline.fireChannelActive());
}
safeSetSuccess(promise);
```

`invokeLater` 在 EventLoop 线程内就是"塞进队列"。所以 **promise 先成功，`channelActive` 后触发**：`bind().sync()` 返回时，`channelActive` 可能还没跑完。这也是"端口在监听但第一个请求超时"的一种解释。

`channelActive` 传到 `HeadContext` 时做两件事：

```java
public void channelActive(ChannelHandlerContext ctx) {
    ctx.fireChannelActive();
    readIfIsAutoRead();        // → channel.read() → unsafe.beginRead() → doBeginRead()
}
```

`AbstractNioChannel.doBeginRead()` 这步才把 `OP_ACCEPT` 或进 `interestOps`。整条链：注册（0）→ 绑定 → active → beginRead（`OP_ACCEPT`）。少任何一跳，accept 都不会发生，而这几跳全在 boss 线程上串行。

顺带解释两个和这段顺序有关的现象。其一，`option()` 设的参数（`SO_BACKLOG`、`SO_REUSEADDR`）在 `doBind` 之前生效，所以它们作用于监听 socket；`childOption()` 则是在 accept 之后由 `ServerBootstrapAcceptor` 逐条设到子连接上，两者不会互相影响，配错层也不报错（第 07 篇）。其二，`channelActive` 触发之前，pipeline 上已经装好了 `ServerBootstrapAcceptor`——它是在 `init(channel)` 里加进去的，早于任何 accept。所以第一个连接进来时不会"pipeline 还没准备好"。

要在这里下断点，`AbstractChannel$AbstractUnsafe.register0`、`AbstractUnsafe.bind`、`HeadContext.channelActive` 三处基本够用。想确认某个参数到底有没有生效，在 `doBind` 之后打 `config().getOptions()`，比在配置代码里读一遍可靠。

端口冲突这类失败也有固定路径：`doBind` 抛 `BindException` → `safeSetFailure(promise)` → `closeIfClosed()`。`doBind0` 里还给这个 promise 挂了 `CLOSE_ON_FAILURE`，所以 `bind().sync()` 抛异常时 channel 已经关了，不需要再手动 close，重复 close 只会多一条无效的日志。

## 二、accept：一批收进来，再统一分发

`NioEventLoop.processSelectedKey` 看到 `OP_ACCEPT` 调 `unsafe.read()`，实现是 `AbstractNioMessageChannel$NioMessageUnsafe.read()`：

```java
do {
    int localRead = doReadMessages(readBuf);
    if (localRead == 0) break;
    if (localRead < 0) { closed = true; break; }
    allocHandle.incMessagesRead(localRead);
} while (continueReading(allocHandle));

for (int i = 0; i < size; i++) {
    readPending = false;
    pipeline.fireChannelRead(readBuf.get(i));
}
```

注意这是两段循环：先把新连接收进 `readBuf`，再统一 fire。所以一批 accept 出来的连接在 pipeline 上是连续处理的，中间不会插进别的 IO 事件。

`NioServerSocketChannel.doReadMessages` 只做一件事：

```java
SocketChannel ch = SocketUtils.accept(javaChannel());
if (ch != null) {
    buf.add(new NioSocketChannel(this, ch));
    return 1;
}
```

`new NioSocketChannel(parent, ch)` 直接把 JDK 的 `SocketChannel` 包进来，`isActive()` 立刻为 true——连接在 accept 那一刻就已经建立。这一点决定了后面注册时会直接进 `channelActive` 分支。

fire 之后，pipeline 上第一个接住它的是 `ServerBootstrapAcceptor`（`ServerBootstrap.init` 里加的，不在你的 childHandler 里）：

```java
public void channelRead(ChannelHandlerContext ctx, Object msg) {
    final Channel child = (Channel) msg;
    child.pipeline().addLast(childHandler);
    setChannelOptions(child, childOptions, logger);
    setAttributes(child, childAttrs);
    childGroup.register(child).addListener(...);
}
```

顺序值得记住：`addLast(childHandler)` 在 `setChannelOptions` 之前。因为 child 此刻还没注册，`handlerAdded` 被推迟到 `childGroup.register(child)` 的 `register0` 里执行——也就是说，`initChannel` 拿到 channel 时，`childOption` 已经设好了。这也解释了 `ChannelInitializer.handlerAdded` 里那个 `isRegistered()` 判断：注册前加进来的走延迟路径，注册后加的直接执行，两条路都靠 `initMap` 保证只 init 一次。

这件事还有一个直接后果：`initChannel` 是跑在 worker 的 EventLoop 线程上的，而且是在 `register0` 中间。在里面做一次同步查询、读一次配置中心、解析一个大证书，卡住的是这根线程上的所有连接，不只是新来的这一个。初始化要做的重活，挪到 `handlerAdded` 之后的异步任务里，或者交给专门的初始化线程池。

`childGroup.register(child)` 是这一跳的关键：`next()` 轮询选一个 worker `EventLoop`，把注册任务提交到那根线程。**从这行之后，这个连接的所有事件都在 worker 上，boss 再也不碰它**——这也是 boss 只需要 1 根线程的原因。

反过来说，如果 boss 线程被拖住，代价不是某条连接慢，而是 accept 整体停摆：内核的全连接队列先满，再往上就丢 SYN，客户端按 TCP 的重传退避慢慢等。现象是"连接建立耗时忽高忽低"，而服务端业务线程完全空闲。所以监听 Channel 上除了 `ServerBootstrapAcceptor` 不该再挂任何 handler 逻辑，尤其是会阻塞的那种。

worker 上的 `register0` 与服务端 Channel 的流程一样，差别在 `isActive()` 已经是 true，所以 `fireChannelRegistered` 之后紧跟 `fireChannelActive`，`beginRead` 把 `OP_READ` 挂上。

## 三、read：一次读多少是算出来的

`OP_READ` 就绪 → `processSelectedKey` → `unsafe.read()` → `AbstractNioByteChannel$NioByteUnsafe.read()`：

```java
final RecvByteBufAllocator.Handle allocHandle = recvBufAllocHandle();
allocHandle.reset(config);

do {
    byteBuf = allocHandle.allocate(allocator);            // 按预测值分配
    allocHandle.lastBytesRead(doReadBytes(byteBuf));      // socket.read
    if (allocHandle.lastBytesRead() <= 0) {
        byteBuf.release();
        byteBuf = null;
        close = allocHandle.lastBytesRead() < 0;          // < 0 是 EOF
        break;
    }
    allocHandle.incMessagesRead(1);
    readPending = false;
    pipeline.fireChannelRead(byteBuf);
    byteBuf = null;                                       // 所有权已转移
} while (allocHandle.continueReading());

allocHandle.readComplete();
pipeline.fireChannelReadComplete();
```

这段里有三个判断值得细看。

**1. 缓冲区大小是猜的。** 默认 `AdaptiveRecvByteBufAllocator`：初值 2048，范围 64 ~ 65536，内部一张从 16 开始每次翻倍的 `SIZE_TABLE`。

```java
public void lastBytesRead(int bytes) {
    if (bytes == attemptedBytesRead()) {     // 只有读满了才参与预测
        record(bytes);
    }
    super.lastBytesRead(bytes);
}

private void record(int actualReadBytes) {
    if (actualReadBytes <= SIZE_TABLE[max(0, index - 1)]) {
        if (decreaseNow) { index = max(index - 1, minIndex); ... }
        else decreaseNow = true;             // 连续两次不满才降
    } else if (actualReadBytes >= nextReceiveBufferSize) {
        index = min(index + 4, maxIndex);    // 一次升四档
        nextReceiveBufferSize = SIZE_TABLE[index];
    }
}
```

升档快（+4 档 = 16 倍）、降档慢（-1 档且要连续两次），这个不对称是刻意的。升慢了，大数据量传输会退化成"每次读 2KB、回 selector 再看一次"，延迟明显变差；降得激进，突发流量来了又要反复扩容。`readComplete()` 之后还会用 `totalBytesRead` 再记一次，所以一轮里读到的总量也参与修正。

`allocHandle.allocate(allocator)` 内部是 `allocator.ioBuffer(guess())`：从池里要一块 direct 内存，容量就是预测值。所以猜大了的代价不是"多占系统内存"，而是池里那块 buffer 被用掉一部分、剩余容量在本次读里浪费；猜小了的代价是同一批数据要分几次读、多几次 selector 往返。这也解释了为什么慢速小包场景下 `AdaptiveRecvByteBufAllocator` 会把尺寸降到 64B 附近——它按实际到达量收敛，而不是死守一个"看起来合理"的值。

**2. 一个读事件只读一次缓冲区。** `continueReading()` 的条件是：

```java
config.isAutoRead()
  && (!respectMaybeMoreData || attemptedBytesRead == lastBytesRead)   // 上次把 buffer 读满了
  && totalMessages < maxMessagePerRead
```

`AdaptiveRecvByteBufAllocator` 继承的 `DefaultMaxMessagesRecvByteBufAllocator` 无参构造把 `maxMessagesPerRead` 设成了 **1**（`this(1)`）。所以在 4.1.137 里，这个 `do-while` 实际只跑一轮——"一次事件多读几次"的收益被"预测一个更大的 buffer"取代了。网上大量"默认 16 次"的说法来自更早的版本，对着当前代码会误判。

**3. 一次读事件可能一条消息都凑不齐。** `fireChannelRead` 先把 `ByteBuf` 交给 `ByteToMessageDecoder.channelRead`，它把不够一帧的字节攒进 `cumulation`，`callDecode` 循环只对完整帧触发下游 `fireChannelRead`。所以业务 handler 看到的是"0 条、1 条或 N 条消息"，而不是"一个 TCP 段"。这是第 06 篇拆包问题的落点。

还有一个字段容易被漏掉：`readPending`。`doBeginRead` 里置 true，读到数据或读到 EOF 时置 false，`AUTO_READ=false` 的读写路径靠它表达"已经有读在路上了"。如果你手写了 `ctx.read()` 却发现没反应，看两处：`readPending` 还是不是 true，以及 `interestOps` 里 `OP_READ` 还在不在——`doBeginRead` 只在 `(interestOps & readInterestOp) == 0` 时才或上，所以数据到达之前的重复 read 是空操作。

对应的开关在 `AbstractNioChannel.doBeginRead`：`AUTO_READ=false` 时，`channelActive` 之后的 `readIfIsAutoRead()` 不会触发，`OP_READ` 一直不挂，直到业务侧显式 `ctx.read()`。这条路径的好处是"处理不过来就别收"，代价是漏一次 `read()` 就再也收不到数据，而且现象和"对端不发"完全一样。

![读事件内部：一次 allocate、一次 read、一次预测修正](assets/netty-17-read-loop.svg)

## 四、write：先进链表，再进内核

业务里 `ctx.writeAndFlush(msg)`，出站事件沿 pipeline **反向**走：

```text
ctx.writeAndFlush(msg)
└─ AbstractChannelHandlerContext.write(msg, promise)
   └─ findContextOutbound()            // 跳过只实现 ChannelInboundHandler 的节点
      └─ HeadContext.write() → unsafe.write()
         └─ ChannelOutboundBuffer.addMessage(msg, size, promise)
```

`addMessage` 做四件事：

```java
Entry entry = Entry.newInstance(msg, size, total(msg), promise);   // 走 Recycler
// 挂到 tailEntry 链尾，unflushedEntry 若为空则指向它
((AbstractReferenceCountedByteBuf) msg).touch();                   // 给泄漏检测留痕
incrementPendingOutboundBytes(entry.pendingSize, false);            // 水位线在这一行算
```

`flush()` 才是"允许发"：

```java
public final void flush() {
    outboundBuffer.addFlush();   // unflushedEntry 接到 flushedEntry，promise.setUncancellable()
    flush0();
}
```

`addFlush` 里如果 promise 已被取消（调用方超时放弃了），会 `entry.cancel()` 并 `decrementPendingOutboundBytes`——这是"还没写出去就失败"的正规路径，buffer 会被释放，不会漏。

`flush0` 在 `AbstractNioUnsafe` 里有一层短路：如果当前 `interestOps` 已经带 `OP_WRITE`（说明上一轮没写完、正在等可写），直接返回，交给 `processSelectedKey` 里的 `forceFlush()`。这避免了同一次 flush 反复白跑。

真正的写在 `NioSocketChannel.doWrite(ChannelOutboundBuffer in)`：

```java
int writeSpinCount = config().getWriteSpinCount();      // 默认 16
do {
    if (in.isEmpty()) { clearOpWrite(); return; }
    ByteBuffer[] nioBuffers = in.nioBuffers(1024, maxBytesPerGatheringWrite);
    switch (in.nioBufferCount()) {
        case 0:  writeSpinCount -= doWrite0(in); break;            // FileRegion 等
        case 1:  localWrittenBytes = ch.write(nioBuffers[0]); break;
        default: localWrittenBytes = ch.write(nioBuffers, 0, nioBufferCnt); break;   // writev
    }
    in.removeBytes(localWrittenBytes);
    --writeSpinCount;
} while (writeSpinCount > 0);
incompleteWrite(writeSpinCount < 0);
```

三个细节：

- **gathering write**：最多 1024 个 `ByteBuffer` 一次系统调用（`writev`）。所谓"批量写省系统调用"就落在这里，不是应用层拼一个大 buffer。`maxBytesPerGatheringWrite` 会按"想写多少、实际写了多少"动态调：写满就翻倍，写得不到一半就减半。
- **`writeSpinCount` 默认 16**：一次 flush 最多试 16 轮。写完 `clearOpWrite`；写不完且还有配额，`incompleteWrite(true)` 挂 `OP_WRITE` 等可写事件；配额用完则 `incompleteWrite(false)`，把 `flushTask` 重新排进队列。
- **`removeBytes` 会把对应 promise 置成功**，但那只是"字节进了内核缓冲区"。对端收没收到，这一层不知道。

`ctx.write` 和 `channel.write` 的差别也在这里显形：`channel.write` 从 pipeline 尾部（tail）开始往 HeadContext 走，会经过所有出站 handler；`ctx.write` 从当前 handler 的下一个出站节点开始，跳过它前面的编码器。写回响应时如果用 `ctx.write`，而编码器在它前面，编出来的就是原始对象，`doWrite` 会因"unsupported message type"直接抛。这类错误不会在编译期暴露，只会在运行时第一次写回时出现。

`write` 时如果不需要结果，传 `ctx.voidPromise()` 可以省掉一次 promise 对象的分配与 listener 链表；代价是失败无人知。响应式栈里大量使用这个技巧，手写 handler 时要自己判断值不值。

还有一个常被读错的地方：**4.1 的 NIO 实现不会在读事件结束时自动 flush**。读循环末尾只有 `fireChannelReadComplete()`，`HeadContext.channelReadComplete` 里也只有 `readIfIsAutoRead()`。所以 `write` 不 `flush` 就是不发——这和 08 篇的水位线是同一个机制的两面。

## 五、关闭与异常：链路的后半段

**对端关闭（EOF）**：`doReadBytes` 返回 -1，`closeOnRead(pipeline)`：

```java
if (!isInputShutdown0()) {
    if (isAllowHalfClosure(config())) {
        shutdownInput();
        pipeline.fireUserEventTriggered(ChannelInputShutdownEvent.INSTANCE);
    } else {
        close(voidPromise());
    }
}
```

允许半关闭时只关读方向，还能继续写（`Connection: close` 场景需要）；不允许就直接关整条连接。

`SO_LINGER` 在这里有个反直觉的处理。`NioSocketChannelUnsafe.prepareToClose` 里，如果 `soLinger > 0`，会先 `doDeregister()` 把 fd 从 selector 摘掉，再把真正关闭的动作交给 `GlobalEventExecutor`。原因是：设了 linger 的 socket 在 `close()` 之后还会在内核里停留一段时间，如果 fd 还挂在 epoll 上，selector 会反复报就绪，EventLoop 空转烧 CPU。所以"开了 `SO_LINGER` 之后 CPU 打满"不是玄学，是这段代码在替你收拾。

**主动关闭**：`channel.close()` → `pipeline.close()` → `HeadContext.close` → `unsafe.close` → `doClose0` → `deregister` → `fireChannelUnregistered` → `fireChannelInactive`。过程中 `ChannelOutboundBuffer` 里没发出去的消息会被 `failFlushed(new ClosedChannelException(), ...)` 逐条失败并释放——这是"关连接时堆外内存没泄"的关键一步，也是很多"关闭时偶发 LEAK 日志"的现场。

**handler 抛异常**：`AbstractChannelHandlerContext.invokeChannelRead` 捕获 Throwable → `notifyHandlerException` → `invokeExceptionCaught`，沿 pipeline 往后传。如果一路传到 `TailContext`，它只打一条 warn：

```text
An exceptionCaught() event was fired, and it reached at the tail of the pipeline.
```

看到这条日志，说明 pipeline 里没有任何 handler 处理异常，连接状态已经不可信——Netty 不会替你关它，`TailContext` 只负责记录。

**IO 层异常**：`processSelectedKey` 的 catch 里 `unsafe.close(unsafe.voidPromise())`；`NioByteUnsafe.read` 的 catch 里若异常是 `IOException` 或 `OutOfMemoryError`，会先把已读到的数据 fire 出去，再关连接。宁可关，也不要在一个坏掉的 fd 上反复空转。

![一次请求的八跳：断点该打在哪](assets/netty-17-request-path.svg)

## 六、一张对照表：现象 → 该看哪一跳

定位手段不要一开始就上"pipeline 全量日志"。`LoggingHandler` 打开 DEBUG 是每帧一条，高 QPS 下它自己就能把服务压垮，真正的现场还会被淹掉。更省的做法是三个点：`channelActive` / `channelInactive` 各打一条带 `channel.id()` 的日志（判断连接有没有走到注册）；`channelWritabilityChanged` 打点（判断是不是写不出去）；`userEventTriggered` 里判 `IdleStateEvent`（判断是不是被空闲检测关的）。再加上 `-Dio.netty.leakDetection.level=simple`，绝大多数"卡在哪一跳"的问题就能收敛到下面这张表。

| 现象 | 大概率停在哪 |
| --- | --- |
| 端口在监听，连接建不上 | `newChannel`（fd 用尽）或 `SO_BACKLOG` / `somaxconn` 满 |
| 连接建立，服务端无任何回调 | `register0` 没跑（EventLoop 队列堵）、`channelActive` 没触发 |
| 收到字节，业务 handler 不触发 | `fireChannelRead` 之后：`cumulation` 还没凑够一帧 |
| 业务处理完，客户端收不到 | 只 `write` 没 `flush`；或 `doWrite` 写了部分，`OP_WRITE` 一直没就绪 |
| 连接莫名被关 | `closeOnRead`（对端 EOF）、`IdleStateHandler` 超时、异常传到 tail |
| 关闭时出现 LEAK | `failFlushed` 之后仍有引用被业务侧持有 |

## 七、收束

源码路径的价值不在于背下来，而在于出问题时能一次排掉一半可能。上面每一跳都有明确的进入条件和退出方式，缺一个条件，链路就停在那里，而且停在哪儿是可以在断点里确认的——这比在日志里找线索快得多。

三处最常被记错的地方，值得单独列一下：`doRegister` 传的 `interestOps` 是 0，`OP_ACCEPT` / `OP_READ` 是 `doBeginRead` 才挂上的；`bind` 的 promise 先成功、`channelActive` 后触发，所以"绑定成功"不等于"已就绪"；`childHandler` 的 `initChannel` 不在 boss 线程上跑，它在 worker 的 `register0` 里执行。

这个系列后面还有一篇测试与排查：怎么在不改业务代码的前提下，把这些跳的耗时和状态变成可观测的指标。

---

_Netty 系列 17｜基于 Netty 4.1.x_
