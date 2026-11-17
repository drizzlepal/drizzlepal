# 手写一个 RPC：18 字节协议、请求关联与超时预算

> 标签：Netty、RPC、协议设计

自己实现一个 RPC 框架，多数人第一反应是挑序列化方案——Protobuf 还是 Hessian，Kryo 到底快多少。真写到能用的程度会发现序列化是最不打紧的一块，换成 JSON 也能跑。决定这个东西能不能上生产的，是三件很具体的事：

- 一条 TCP 连接上同时跑着几百个请求，响应回来时你怎么知道它属于谁；
- 调用超时之后，那张等待表里留下的东西谁负责清；
- 一个慢接口，会不会把整台机器的 IO 线程一起拖住。

这三个问题分别落在协议头的 `requestId`、客户端 pending 表的一次 `tryFailure`、以及服务端的分发与线程池隔离上。下面这个实现是一次练习，目标不是替代 Dubbo，而是把这几步自己走一遍。走完之后再回头看 Dubbo 的 16 字节头和 gRPC 的 HTTP/2 流，很多设计选择就有理由了。

![一次 RPC 调用经过的六段路](assets/netty-12-rpc-call.svg)

## 一、协议：18 字节定长头 + 变长包体

协议头必须定长。原因不在于省字节，而在于**解码器要能只读前 N 个字节就知道这一帧有多长**。如果头部是变长的（比如 JSON 头），你得先解出长度字段才能知道头有多长，这就成了自指。

```text
 offset 0                                                       offset 18
 |<---------------------- 18 字节定长头 ---------------------->|
 +--------+-----+------+------+--------+------------------+-------------+
 | magic  | ver | type | ser  | status |   requestId      | bodyLength  |
 |  2 B   | 1 B | 1 B  | 1 B  |  1 B   |       8 B        |    4 B      |
 +--------+-----+------+------+--------+------------------+-------------+
 magic=0xCAFE  ver=1  type=0..3  ser=0..2  status=0  requestId(long)  bodyLength
 之后是 body：N 字节，长度由 bodyLength 指定，内容由 ser 决定怎么解
```

逐字段说清楚，每个都有它挡掉的一类故障：

| 偏移 | 长度 | 字段 | 作用与不设的后果 |
| --- | --- | --- | --- |
| 0 | 2 | magic | 固定 `0xCAFE`。运维把健康检查的 HTTP 请求打到 RPC 端口时，服务端立刻识别并断开，而不是把它当成长度 0x4745 的巨型帧去分配内存 |
| 2 | 1 | version | 灰度期间新旧版本混跑，版本不匹配直接回错误帧，比解到一半抛 `ClassCastException` 好排查得多 |
| 3 | 1 | type | 0 请求 / 1 响应 / 2 心跳 / 3 单向。心跳复用同一个解码器，不需要单独一条连接或单独一套 pipeline |
| 4 | 1 | serType | 序列化方式按帧协商，服务端能同时接受 JSON 和 Protobuf，迁移期不用一刀切 |
| 5 | 1 | status | 响应码。请求帧恒为 0，响应帧非 0 表示错误，错误详情放 body |
| 6 | 8 | requestId | 请求与响应的唯一纽带。用 `long` 而不是 `int`，是为了避免高 QPS 下回绕撞号 |
| 14 | 4 | bodyLength | 包体字节数，**不含头**。这个约定直接决定了 `lengthAdjustment=0` |

比 Dubbo 的 16 字节多了两个字节，就多在这两个 1 字节字段上：`type` 和 `status`。多花的两个字节换来的是心跳、单向调用、错误响应三种帧共用一条解码路径——我觉得这笔账划算。如果协议里没有 `type`，心跳只能靠"包体为空"来猜，而空包体在业务里是完全合法的。

有了这个布局，定界交给 Netty 自带的解码器就够了，不用自己写累积逻辑：

```java
public final class RpcHeader {
    public static final short MAGIC = (short) 0xCAFE;
    public static final byte  VERSION = 1;
    public static final int   HEADER_LEN = 18;
    public static final int   LEN_OFFSET = 14;              // bodyLength 的起始偏移
    public static final int   MAX_BODY   = 8 * 1024 * 1024; // 8MB，业务侧的硬上限
}

// 入站第一个 handler：只做定界，不解析语义
pipeline.addLast(new LengthFieldBasedFrameDecoder(
        RpcHeader.HEADER_LEN + RpcHeader.MAX_BODY,  // maxFrameLength
        RpcHeader.LEN_OFFSET,                       // 长度字段在第 14 字节
        4,                                          // 长度字段 4 字节
        0,                                          // adjustment=0：bodyLength 就是包体长度
        0                                           // strip=0：头要留给自己解
));
```

`initialBytesToStrip=0` 是刻意的。第 06 篇里多数场景会剥掉长度字段，但这里不能剥——魔数、版本、`status` 都在头里，剥了就得再猜。代价是自定义解码器要多走一次 `readableBytes() >= 18` 的判断，几乎不花钱。

`maxFrameLength` 设成 `18 + 8MB` 而不是一个整数，是因为它校验的是**整帧长度**，把头的 18 字节算进去才不会在边界上误杀一个刚好 8MB 的包。这个值同时是内存放大的闸门：对端声明一个 800MB 的包体，`LengthFieldBasedFrameDecoder` 会在分配之前就抛 `TooLongFrameException`。设成 512MB 等于把闸门拆了。

## 二、编解码：把引用计数的账算明白

```java
public final class RpcEncoder extends MessageToByteEncoder<RpcMessage> {

    @Override
    protected void encode(ChannelHandlerContext ctx, RpcMessage msg, ByteBuf out) {
        ByteBuf body = msg.body();                     // 序列化结果，所有权已转给本方法
        out.writeShort(RpcHeader.MAGIC);
        out.writeByte(RpcHeader.VERSION);
        out.writeByte(msg.type());
        out.writeByte(msg.serType());
        out.writeByte(msg.status());
        out.writeLong(msg.requestId());
        out.writeInt(body.readableBytes());
        out.writeBytes(body);                          // 拷贝进 out，readerIndex 前移
        body.release();                                // 拷完立刻还，别等 GC
    }
}
```

`writeBytes(body)` 是一次真实的内存拷贝。想省掉它就得用 `CompositeByteBuf` 把头和体拼成一个逻辑缓冲区，但那样每个出站消息多一个 `CompositeByteBuf` 对象，小包场景反而更亏。RPC 的包体通常几十到几百字节，直接拷更划算——**别为了"零拷贝"三个字在小包上做优化**。

`body.release()` 这一行是必须的，但理由跟直觉相反：`MessageToByteEncoder` 确实会在 `encode` 返回后调一次 `ReferenceCountUtil.release(msg)`，可它释放的是 `RpcMessage` 这个包装对象——它不是 `ReferenceCounted`，这一下等于什么也没做。里面那个 `ByteBuf` 编码器不认识，得自己还。漏掉的症状是堆外内存曲线一路向上，而 `ResourceLeakDetector` 默认的 `SIMPLE` 级别只采样约 1% 的分配，漏报很常见；排查时把 `-Dio.netty.leakDetection.level=advanced` 打开，才能看到最近一次访问的栈。

解码端：

```java
public final class RpcDecoder extends ByteToMessageDecoder {

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        // 上游 LengthFieldBasedFrameDecoder 已保证 in 恰好是一帧
        if (in.readableBytes() < RpcHeader.HEADER_LEN) {
            throw new DecoderException("frame shorter than header");
        }
        short magic = in.readShort();
        if (magic != RpcHeader.MAGIC) {
            throw new DecoderException("bad magic: 0x" + Integer.toHexString(magic & 0xFFFF));
        }
        byte version = in.readByte();
        if (version != RpcHeader.VERSION) {
            throw new DecoderException("unsupported version: " + version);
        }
        byte type   = in.readByte();
        byte ser    = in.readByte();
        byte status = in.readByte();
        long requestId = in.readLong();
        int  bodyLen   = in.readInt();

        if (bodyLen < 0 || bodyLen != in.readableBytes()) {
            throw new DecoderException("body length mismatch: " + bodyLen + " vs " + in.readableBytes());
        }
        // retainedSlice 会让底层 buffer 的引用计数 +1，父 buffer 被框架释放后仍然有效
        ByteBuf body = in.readRetainedSlice(bodyLen);
        out.add(RpcMessage.decode(type, ser, status, requestId, body));
    }
}
```

三个细节值得说：

1. **magic 不对就抛异常，不要试图重新同步。** 有些实现会在字节流里搜下一个 `0xCAFE` 然后继续解，这在被中间设备改写过的流量上会解出乱七八糟的帧，把问题推到很远的地方。断开连接、让客户端重连，是最省事的处理。
2. **`bodyLen != in.readableBytes()` 要校验。** 上游按长度定界，正常情况这两个数必然相等；不相等说明有 bug 或者对端在说谎，早失败比晚失败便宜。
3. **用 `readRetainedSlice` 而不是 `readSlice`。** `readSlice` 返回的是共享底层内存的视图但不加引用计数，`ByteToMessageDecoder` 在 `decode` 返回后会释放累积缓冲区，视图就悬空了。`readRetainedSlice` 内部做了 `retain()`，责任明确转移到你手上。

这里我把反序列化放在 IO 线程里做（`RpcMessage.decode` 里直接解出参数对象）。简单，而且不用跨线程管引用计数。代价是一个 5MB 的响应会占住 EventLoop 几毫秒——如果压测发现某个 loop 的延迟毛刺和包体大小相关，再改成 retain 之后丢给业务线程解，那时候引用计数的责任也跟着转过去。

## 三、客户端：连接池 + requestId + Promise

先回答一个绕不开的问题：为什么需要连接池，一条连接多路复用不够吗？

Dubbo 的默认做法就是单连接多路复用——一个 consumer 对一个 provider 只建一条连接，所有请求靠 `requestId` 区分。这在请求都是小包、耗时均匀时确实最优：省连接、省文件描述符、省握手。

但有两个场景它会变差：

- **大小包混跑**。TCP 的有序性意味着字节必须按顺序送出，一个 2MB 的响应还在往后写，后面的小响应就得排在它后面等。RPC 里一个"导出报表"接口和一个"查用户"接口共用一条连接，后者会被前者拖累。这跟 HTTP/2 的应用层队头阻塞是同一类问题，只是一个发生在帧层，一个发生在字节层。
- **单连接上的丢包**。一次丢包触发重传，整条连接上所有在途请求一起等，尾延迟直接起飞。

所以我的做法是：**默认每 provider 一个连接池，池大小按并发度和包体分布定，通常 2~8 条**；同时保留"小包专用单连接"的模式给心跳和元数据查询。这是取舍，不是定论——如果你的接口耗时都在 1ms 量级、包体都在 1KB 以内，单连接多路复用更省资源。

```java
public final class RpcClient implements AutoCloseable {

    private final ConcurrentMap<Long, DefaultPromise<RpcResponse>> pending = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong();
    private final HashedWheelTimer timer =
            new HashedWheelTimer(50, TimeUnit.MILLISECONDS, 512);
    private final ChannelPool pool;   // 内部是 Channel[]，round-robin 取，跳过 !isActive()

    public RpcResponse invoke(RpcRequest req, long timeoutMs) throws Exception {
        long requestId = seq.incrementAndGet();
        Channel ch = pool.acquire();

        // Promise 绑定到 channel 的 EventLoop：listener 会在 IO 线程上跑，不用再加同步
        DefaultPromise<RpcResponse> promise = new DefaultPromise<>(ch.eventLoop());
        pending.put(requestId, promise);                    // 先登记

        RpcMessage msg = RpcMessage.request(requestId, req);
        ch.writeAndFlush(msg).addListener((ChannelFuture f) -> {
            if (!f.isSuccess()) {                           // 写出失败：立即清表并失败
                DefaultPromise<RpcResponse> p = pending.remove(requestId);
                if (p != null) {
                    p.tryFailure(f.cause());
                }
            }
        });

        Timeout timeout = timer.newTimeout(t -> {
            DefaultPromise<RpcResponse> p = pending.remove(requestId);   // 超时也要清表
            if (p != null) {
                p.tryFailure(new RpcTimeoutException(requestId, timeoutMs));
            }
        }, timeoutMs, TimeUnit.MILLISECONDS);

        try {
            return promise.get(timeoutMs, TimeUnit.MILLISECONDS);
        } finally {
            timeout.cancel();
            pending.remove(requestId);                      // 第三条路径：正常返回后兜底
        }
    }

    // 由响应 handler 调用
    void onResponse(RpcResponse resp) {
        DefaultPromise<RpcResponse> p = pending.remove(resp.requestId());
        if (p != null) {
            p.trySuccess(resp);
        }
        // 摘不到说明已经超时，迟到响应直接丢弃，不抛异常、不记 ERROR 日志
    }
}
```

几个决定成败的点：

**登记必须在写出之前。** 反过来写的窗口是这样的：请求已经发出，对端处理完把响应写回来，而响应的处理发生在另一条线程（这个 channel 的 EventLoop）上——它不会等你这一行 `pending.put` 执行完。业务线程还没来得及登记，`onResponse` 已经查不到这个 `requestId`，按"迟到响应"丢掉，调用方白等到超时。两行代码的顺序，在这里就是正确与间歇性超时的差别。

**三条清理路径一条都不能少。** 写出失败、超时、正常返回，任何一条漏了 `pending.remove`，那张表就只增不减。我见过最隐蔽的版本是：只处理了正常返回，超时分支里 `tryFailure` 了但没 remove——`tryFailure` 会触发 listener，listener 里以为"失败了就不用管"，于是每个超时请求泄漏一个 `Promise` 加一个 `RpcResponse` 的引用。压测跑一晚上，堆里躺着几十万个没人认领的 Promise。

**`promise.get()` 里的超时和 `timer` 里的超时是双保险，不是冗余。** `HashedWheelTimer` 的精度取决于 tick 和负载，高负载下可能晚几十毫秒；`get(timeout)` 是硬上限。两者都在，才能保证调用方最多等 `timeoutMs`，不会因为定时器轮子转慢了就多等。

**迟到响应要静默丢弃。** 服务端不知道客户端已经超时，它一定会把响应写回来。这条响应到客户端时 `requestId` 已经从表里摘掉了，正确处理是忽略。往日志里打一条 WARN 是可以的，但别抛异常——那会把一个正常的超时放大成连接级的解码错误。

## 四、超时与重试：三层预算

超时不是一个数，是三层：

1. **连接超时**（`CONNECT_TIMEOUT_MILLIS`），建连阶段，通常 1~3 秒。
2. **客户端等待超时**，就是上面那个 `timeoutMs`，从写出到收到响应的总预算。
3. **服务端执行超时**，业务线程真正干活的时间上限。

第三层最容易被漏掉。客户端 500ms 就放弃了，服务端还在跑一个 8 秒的查询，线程、连接、数据库连接全被占着。所以 `requestId` 之外还要把 **deadline 传下去**——最省事的做法是把它塞进包体（`RpcRequest.deadline`），业务线程在开始执行前检查一次剩余预算，已经为负就直接回 `BUSY`，不做无用功。

```java
// 业务线程入口，执行前先看预算
long remaining = req.deadline() - System.currentTimeMillis();
if (remaining <= 0) {
    ctx.writeAndFlush(RpcMessage.error(req.requestId(), Status.EXPIRED));
    return;
}
```

然后是重试。重试之所以危险，是因为它把"一次调用"变成了"多次副作用"，前提必须写清楚：

- **只重试可安全重放的失败**：建连失败、写出失败（请求没出去）、服务端明确回 `BUSY`。读超时**不能**默认重试——请求可能已经执行完了，只是响应在路上丢了。
- **非幂等接口一次都不重试**。判断依据不能靠调用方自觉，要在接口元数据里标 `idempotent = false`，框架层拒绝重试。
- **重试要有总预算**。每次重试的时间必须从同一个 deadline 里扣，不能每试一次都重新给一个完整超时。三次重试各 1 秒，总耗时就是 3 秒，调用方的上层超时早就炸了。

```java
public RpcResponse invokeWithRetry(RpcRequest req, int maxAttempts, long budgetMs) throws Exception {
    long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(budgetMs);
    RuntimeException last = null;
    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
        long left = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
        if (left <= 0) {
            break;
        }
        try {
            return invoke(req, left);                       // 每次都用剩余预算，不重置
        } catch (RpcTransportException e) {                 // 只包建连失败和写出失败
            last = e;
            if (attempt == maxAttempts) {
                break;
            }
            pool.invalidate(e.channel());                   // 坏连接从池里摘掉，别复用
            long backoff = (20L << (attempt - 1)) + ThreadLocalRandom.current().nextInt(10);
            Thread.sleep(backoff);
        }
    }
    throw last != null ? last : new RpcTimeoutException(req.requestId(), budgetMs);
}
```

`pool.invalidate` 那行比退避更重要。连接已经坏了还留在池里，下一轮请求接着踩同一个坑，重试就变成了"用同样的方式失败三次"。至于退避，加上几十毫秒的随机抖动，是为了避免一批客户端在同一时刻齐步重试，把刚恢复的服务端再打挂一次。

## 五、服务端：分发与线程池隔离

服务端的核心约束只有一条：**EventLoop 线程里不能有阻塞调用**。一个 EventLoop 上挂着几百上千条连接，你在里面等一次数据库，这几百条连接全部停摆。

```java
public final class DispatcherHandler extends SimpleChannelInboundHandler<RpcMessage> {

    private final Map<String, ServiceInstance> registry;   // "OrderService#create" → 实现 + Method
    private final ExecutorService fastPool;                // 核心数 × 2，队列 1024
    private final ExecutorService slowPool;                // 核心数 × 4，队列 256

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, RpcMessage msg) {
        if (msg.type() == MsgType.HEARTBEAT) {
            ctx.writeAndFlush(RpcMessage.pong(msg.requestId()));   // 心跳就地回，不进池
            return;
        }
        ServiceInstance si = registry.get(msg.key());
        if (si == null) {
            ctx.writeAndFlush(RpcMessage.error(msg.requestId(), Status.NO_SERVICE));
            return;
        }
        ExecutorService pool = si.slow() ? slowPool : fastPool;
        try {
            pool.execute(() -> {
                RpcMessage resp;
                try {
                    resp = RpcMessage.response(msg.requestId(), si.invoke(msg));
                } catch (Throwable t) {
                    resp = RpcMessage.error(msg.requestId(), Status.BIZ_ERROR, t.getMessage());
                }
                ctx.writeAndFlush(resp);        // 跨线程安全：内部封装成任务切回 EventLoop
            });
        } catch (RejectedExecutionException e) {
            ctx.writeAndFlush(RpcMessage.error(msg.requestId(), Status.BUSY));  // 快速失败
        }
    }
}
```

![分发与线程池隔离](assets/netty-12-isolation.svg)

几个容易做错的地方：

**别用 `ChannelPipeline.addLast(EventExecutorGroup, handler)` 代替业务池。** Netty 自带的 `DefaultEventExecutorGroup` 能把 handler 挪出 EventLoop，看着很合适，但它的线程数和队列是全局的，做不到按接口分池，也没有拒绝策略——队列满了就是无限排队，最后全变成客户端超时。它适合"handler 里有轻量阻塞"的场景，不适合承载业务。

**队列必须有界，拒绝要快。** 无界队列把"拒绝"推迟成了"排队"，用户等 3 秒拿到一个超时，比等 20ms 拿到 `BUSY` 然后由客户端换个节点重试要差得多。线程池的真正作用是**限流**，不是缓冲。

**跨线程 write 是线程安全的，但顺序不保证。** `ctx.writeAndFlush` 从业务线程调用时，Netty 会检查 `executor.inEventLoop()`，不在就包成一个 `WriteTask` 投递给 EventLoop。所以不会有两个线程同时操作 `ChannelOutboundBuffer`。但两个业务线程的写谁先谁后是不确定的——同一个会话的消息要保序，就得绑到同一个业务线程（按 `userId` 哈希选池），或者在应用层带序号让客户端重排。

**`SimpleChannelInboundHandler` 的自动释放和异步处理的冲突。** 它的 `channelRead0` 返回后会 `release` 消息。上面这段代码在业务线程里只用了 `msg.requestId()` 和已经反序列化好的参数对象，没有碰 `ByteBuf`，所以安全。如果要在业务线程里读原始字节，必须 `msg.body().retain()` 之后再传，否则就是 use-after-free——这类 bug 在测试环境几乎不出现，因为释放后的内存往往还没被复用。

## 六、和 Dubbo、gRPC 比什么

| 维度 | 这个实现 | Dubbo 2.x（dubbo 协议） | gRPC |
| --- | --- | --- | --- |
| 传输 | 裸 TCP | 裸 TCP | HTTP/2 |
| 头 | 18 字节定长 | 16 字节定长 | 9 字节帧头 + HPACK 压缩的头块 |
| 请求关联 | `requestId` | `requestId` | `streamId` |
| 多路复用 | 有（单连接可选） | 有（默认单连接） | 有（一个连接多条 stream） |
| 流控 | 无，靠写水位线 | 无，靠 payload 上限 | 连接级 + 流级 window，有 `WINDOW_UPDATE` |
| 跨语言 | 取决于序列化 | 弱 | 强（protoc 生成） |
| 治理能力 | 自己写 | 服务发现、路由、熔断、SPI 全套 | 拦截器 + 生态 |
| 调试成本 | 要自己写抓包工具 | 有 telnet / QoS 命令 | 有 grpcurl，但 HTTP/2 帧不好读 |

三件事值得单独说。

**gRPC 的多路复用不等于没有队头阻塞。** 它的 stream 是在一条 TCP 连接上复用的，一旦这条连接丢包，所有 stream 一起等重传——这是 TCP 有序性决定的，HTTP/2 解决不了。真正被解决的是应用层的队头阻塞：一个慢响应不会挡住后面已经就绪的响应。这个区别在弱网环境下非常明显，也是很多团队"上了 gRPC 但尾延迟没改善"的原因。

**Dubbo 的 16 字节头是 `magic(2) + flag(1) + status(1) + requestId(8) + bodyLen(4)`，它把四样东西压进了一个 flag 字节的位域**：bit7 请求/响应、bit6 双向、bit5 事件（心跳）、低 5 位序列化 ID。我多花两个字节把 `type` 和 `ser` 拆成独立字段，换的是解码时可读和可扩展——5 位序列化 ID 只有 32 个位置，我的 `serType` 有 256 个。这不是更先进，是换了一种约束：它省字节，我省解释成本。

**gRPC 真正的优势在流控和跨语言，不在性能。** 它的帧开销其实不小：9 字节 HTTP/2 帧头，加上 gRPC 自己的 5 字节消息前缀（压缩标志 + 4 字节长度），再加 HPACK 头块。但 HTTP/2 的 `WINDOW_UPDATE` 让接收方可以按处理能力告诉发送方"先别发"，这是应用层背压的标准实现。自己写的协议要做到同等效果，得在协议里加窗口字段，或者退回第 08 篇讲的 `isWritable()` + `autoRead=false`——后者只能在连接粒度上刹车，做不到"这条 stream 慢、那条 stream 继续"。Dubbo 3 的 Triple 协议直接兼容 gRPC，本质上就是承认了这套东西自己造不划算。

那什么时候值得自研？我的判断是三个条件同时成立：调用双方都是自家服务、接口集合稳定、并且有现成框架满足不了的硬约束（比如必须在同一个连接上混跑二进制大包和文本小包，或者要精确控制每一个字节的头部开销）。少一个条件，用 Dubbo 或 gRPC 都更划算——你省下的不是开发时间，是往后三年里每次排查线上问题的时间。

## 七、这套东西的边界

写完能跑通，和能上生产之间还差几块，我清楚自己没做完：

- **没有服务发现**，provider 地址是配置里写死的。真要上，得接注册中心，还要处理地址列表变更时的连接池重建。
- **没有优雅停机**。现在 `close()` 直接断连接，在途请求全部失败。正确做法是先摘掉注册中心的地址、停止接受新请求、等在途请求跑完或超时，再关 EventLoop。
- **序列化只实现了 JSON**。`serType` 字段留着，但只有 0 号能用。
- **没有链路追踪和指标**。`requestId` 天然可以当 trace id 用，但没接出去。

这些恰好也是判断一个 RPC 框架成熟度的清单——协议和线程模型是骨架，剩下的是血肉。骨架错了很难改，血肉可以慢慢长。

下一篇换个方向：这套东西解决的是"请求-响应"，而 IM 和推送系统要解决的是"服务端主动找到某个人"。一个用户可能有三台设备、可能在两台网关上各挂一条连接、可能刚断线三十秒。那时候 `requestId` 帮不上忙，需要的是另一套东西：连接索引、消息序号、和一套能扛住百万连接的资源账。

---

_Netty 系列 12｜基于 Netty 4.1.x_
