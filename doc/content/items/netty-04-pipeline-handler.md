# ChannelPipeline 与 ChannelHandler：一条双向链表上的顺序问题

> 标签：Netty、Pipeline、ChannelHandler

pipeline 这一层最容易出的事，都不是"不会用"，而是**顺序错了、方向错了**。同一段代码，`addLast` 放在解码器前面拿到的是原始 `ByteBuf`，放在后面拿到的是业务对象；同样一个 `write`，用 `ctx.write` 和 `channel.write` 会从链表的不同位置出发，中间经过的 handler 完全不同。结果要么丢一个压缩，要么丢一个加密，`tcpdump` 看是一堆看不懂的字节，日志里什么错都没有。

这篇把 pipeline 的结构、传播规则、异常路径说清，然后给出几个真实会踩的顺序陷阱。

## 一、结构：一条双向链表，两个方向

每个 `Channel` 有且只有一个 `ChannelPipeline`，内部是 `head ↔ handler × N ↔ tail` 的双向链表。`head` 和 `tail` 是 Netty 内置的哨兵，负责把事件交给真正的 IO 操作。

- **Inbound 事件**（读到的数据、连接建立/断开、异常、超时）从 `head` 往 `tail` 传播。
- **Outbound 事件**（`write`、`flush`、`read`、`connect`、`close`）从 `tail` 往 `head` 传播。

注意"从 tail 往 head"，意思是**越靠近 tail 的 outbound handler 越先被写到**。所以 `addLast(MessageToByteEncoder)` 之后 `addLast(otherOutbound)`，编码器会排在写出路径的**后面**执行——这不是 bug，是链表方向决定的。

![Pipeline 的双向链表与事件传播方向](assets/netty-04-pipeline.svg)

传播靠 `ChannelHandlerContext`：

- `ctx.fireChannelRead(msg)` → 交给下一个 **inbound** handler
- `ctx.write(msg)` → 交给**前一个** outbound handler
- `ctx.channel().write(msg)` → 从 **tail** 重新开始整条 outbound 链

## 二、`ctx.write` 与 `channel.write` 差的那一个参数

```java
// 场景：pipeline 为 [inbound-log, encoder, handler, decoder]
ctx.write(msg);            // handler 之后（更靠近 head）的那几个 outbound 才执行 → 经过 encoder ✅
ctx.channel().write(msg);  // 从 tail 开始 → 经过所有 outbound，包括 handler 之后的 ✅ / ❌ 视情况
```

规则可以这么记：**`ctx.write` 从"我"出发往回走，`channel.write` 从链表末端出发**。在 handler 里写回响应用 `ctx.write` 通常是正确的——你只想经过自己之前的编码器；而 `channel.write` 适合"我想走完整条链"的场景（比如你在一个独立的线程里，或者你确定要把消息重新过一遍所有处理）。

![两条写路径的起点差异](assets/netty-04-write-path.svg)

一个具体的坑：把日志 handler 放在 encoder **之前**，用 `ctx.write` 打出来的日志是编码后的二进制；放在 encoder **之后**，看到的是业务对象。哪个对取决于你想看什么，但很多人是在排查问题时才发现自己一直看的是另一种。

## 三、三类 handler 的顺序纪律

1. **解码器必须靠前**：`ByteToMessageDecoder` 要把 `ByteBuf` 转成对象，后面的 handler 才有对象可用。
2. **编码器必须靠后**：`MessageToByteEncoder` 要把对象转成 `ByteBuf`，它越靠近 tail，越晚执行——所以"靠后"指的是 `addLast` 靠后，实际它在写出方向上先跑。
3. **空闲检测放最前面**：`IdleStateHandler` 需要看到所有读事件（哪怕没人消费），放后面可能因为上游 `break` 掉 `fireChannelRead` 而失效。

`WebSocketServerProtocolHandshakeHandler`、`SslHandler` 这类自带协议状态的 handler 更要放到最前——`SslHandler` 必须在任何解码器之前，否则你解的是密文。

## 四、`@Sharable` 与状态

handler 默认**不是**共享的：一个 `Channel` 一份实例，所以成员变量天然是线程私有的（都在同一个 EventLoop 线程里）。

加 `@Sharable` 表示"我把这个实例复用到多个 Channel"，此时：

- 成员变量可能被多个 EventLoop 线程同时访问，**必须自己保证线程安全**；
- Netty 在 `addLast` 时会检查已注册，非 sharable 的实例被复用会直接抛 `ChannelPipelineException`。

`IdleStateHandler`、`SslHandler`（每个连接一份状态）不是 sharable；无状态的编解码器、日志 handler 可以 sharable。判断标准只有一条：**有没有跨连接共享的可变状态**。

## 五、异常：pipeline 里最容易被忽略的路径

`exceptionCaught` 也是 inbound 事件，**从当前 handler 往后传**，直到有人处理或到达 tail（tail 会打日志并关闭连接）。

这意味着一个顺序细节：如果异常在你的 handler 之前抛出（比如解码器解析失败），而解码器后面没有 `exceptionCaught`，事件会继续往后走；但如果你在自己 handler 里 `ctx.fireExceptionCaught` 之后又 `ctx.close()`，后面的 handler 收到的就是"已关闭的连接"。

推荐写法：

```java
@Override
public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
    if (cause instanceof TooLongFrameException) {
        ctx.close();                      // 协议级错误：直接断
        return;
    }
    log.warn("连接 {} 处理异常", ctx.channel().remoteAddress(), cause);
    ctx.close();                          // 不要 swallow，Netty 的连接状态已经不干净了
}
```

**不要在 `exceptionCaught` 里继续用 `ctx.write` 回错误包再指望连接还能用**——除非你确定异常发生在解码阶段之前并且已经 `skip` 掉了脏数据。半包错乱之后再写，客户端拿到的是拼接错误的字节。

## 六、Future / Promise：异步写回的正确姿势

`ChannelFuture` 是 `Future` 的扩展，多了 `isSuccess`、`cause`、`addListener`。写操作返回的 `ChannelFuture` 在**写完成**时（不是 flush 完成时）才算完成——真正的落盘在 `flush` 之后。

```java
ctx.writeAndFlush(response).addListener((ChannelFutureListener) f -> {
    if (!f.isSuccess()) {
        log.warn("写回失败，原因 {}", f.cause().getMessage());
        f.channel().close();
    }
});
```

`Promise` 是"可以手动完成"的 `Future`，用来把回调式 API 包装成异步结果：

```java
Promise<Result> promise = ctx.executor().newPromise();
someAsyncCall(result -> promise.setSuccess(result));
promise.addListener(f -> ctx.writeAndFlush(buildResponse(f.getNow())));
```

要点：`Promise` 的 `setSuccess` 必须在同一个 EventLoop 线程里做（或者用 `executor.execute` 切回去），否则监听器的回调线程不确定。

## 七、几条能直接照抄的顺序模板

```text
服务端（二进制协议）
  IdleStateHandler → SslHandler → LengthFieldBasedFrameDecoder → ProtobufDecoder
  → 业务 handler → ProtobufEncoder → LengthFieldPrepender

服务端（HTTP）
  HttpServerCodec → HttpObjectAggregator(1MB) → 业务 handler
  （不要自己再拼 HttpRequestDecoder + HttpResponseEncoder，除非要插自定义帧处理）

客户端
  SslHandler → FrameDecoder → 业务 handler → Encoder → 连接空闲重连 handler
```

每次调整顺序后，最有效的验证不是读代码，而是**在 handler 里打一行类型日志**：`log.info("{} got {}", ctx.name(), msg.getClass().getSimpleName())`。看一眼就知道自己拿到的是 `ByteBuf` 还是 `FullHttpRequest`。

下一篇往下扎一层：`ByteBuf`。上面所有"读写指针""引用计数""池化"的讨论，最终都会落到一个具体问题——这块内存到底谁负责还。

---

_Netty 系列 04｜基于 Netty 4.1.x_
