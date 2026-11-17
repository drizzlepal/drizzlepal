# 为什么是 Netty：从 BIO 到 Reactor

> 标签：Netty、IO 模型

我第一次被 Netty 说服，不是因为它的性能数字，而是因为一个跑了两天就卡死的 Echo 服务。BIO 版本写得极简：`ServerSocket.accept()` 拿到连接，丢进线程池，读、写、关。压到 500 个长连接时，机器没满、内存没满、CPU 也不高，新连接就是进不来——线程池满了，每个线程都卡在 `read()` 上等数据。

那次之后我才认真看 Reactor。结论先说：**Netty 解决的不是「怎么读写 socket」，而是「一个线程怎么同时照看几千个连接，还不被其中任何一个拖住」**。这篇文章把从 BIO 到 Reactor 的那几步走完，最后落到 Netty 的模块划分和一个能跑的最小 Echo。

## 一、三种 IO 的代价在哪

| 模型 | 谁在等数据 | 一个线程管几个连接 | 主要代价 |
| --- | --- | --- | --- |
| BIO（`InputStream.read`） | 线程阻塞等 | 1 | 线程数与连接数线性绑定，上下文切换和栈内存都跟着涨 |
| NIO（`Selector`） | 内核替你等，事件通知 | 数千 | 编程模型复杂：状态机、半包、写未就绪要自己记 |
| AIO（`AsynchronousChannel`） | 内核完成后再回调 | 数千 | Linux 上实现长期不理想（`io_uring` 之前），生态没跟上 |

BIO 的问题不是慢，是**阻塞点不可控**：`read()` 阻塞、`write()` 也会阻塞（对端窗口满），连接一多，线程池就被"占用中"而不是"忙碌中"填满。C10K 问题本质是这个。

NIO 换掉了等待方式：`Selector.select()` 返回就绪的 key，谁有数据读谁。代价是控制权交回来了——你不再有一段顺序代码，而是一个事件循环加一堆状态。半包要缓存、写要判 `OP_WRITE`、连接要按 key 挂上下文。Netty 干的事，就是把这堆状态管理收进框架，让你重新写出接近顺序语义的 handler。

## 二、Reactor 的三种形态

Reactor 模式只有一句话：**一个或多个线程跑事件循环，事件分发给 handler，绝不阻塞**。形态差别在"谁来做 accept、谁来做读写"。

- **单线程**：一个 Reactor 干 accept + 读写 + 分发。Redis 6 之前就是这条路子。简单，但一个 handler 里的慢操作会拖死所有连接。
- **多线程**：一个 Reactor 只负责 accept 和读写，业务处理扔给线程池。吞吐上来了，但 accept 仍是单点。
- **主从多线程**：MainReactor 只 accept，把连接注册到 SubReactor 池，SubReactor 各自跑自己的事件循环。**这就是 Netty 的 BossGroup / WorkerGroup**。

![BIO、NIO 与主从 Reactor 的线程归属](assets/netty-01-reactor-models.svg)

关键的工程收益来自下面这条不变量：一个 `Channel` 从注册那一刻起，就固定绑定到某一个 `EventLoop`（也就是某一个线程）上。同一个连接的读、写、编解码、`channelRead` 回调全在这一个线程里串行执行。**没有锁，也不需要锁**——这是 Netty 性能与可维护性的共同来源，代价是往那根线程上扔阻塞操作，整个 EventLoop 上所有连接一起卡。

## 三、Netty 的模块怎么切

`io.netty` 下这些包不是随手分的，每个对应一个可替换的关注点：

| 模块 | 负责 | 你能换掉的东西 |
| --- | --- | --- |
| `transport` | 传输实现与事件循环 | `NioEventLoopGroup` ↔ `EpollEventLoopGroup` ↔ `KQueueEventLoopGroup` |
| `buffer` | 字节容器与内存分配 | `PooledByteBufAllocator` ↔ `UnpooledByteBufAllocator` |
| `codec` | 编解码与协议 | HTTP / WebSocket / MQTT / Protobuf，或自己的 `ByteToMessageDecoder` |
| `handler` | 业务侧可插拔逻辑节点 | SSL、空闲检测、聚合、背压 |
| `common` | `EventLoop`、`Future`、`Promise`、时间轮 | — |
| `bootstrap` | 启动装配 | `ServerBootstrap` / `Bootstrap` |

![Netty 模块划分与依赖方向](assets/netty-01-modules.svg)

换传输只改一个 `EventLoopGroup` 类型；换序列化只改 pipeline 里一个 handler——这是分层真正兑现的地方，不是目录好看。

## 四、最小 Echo：一次跑通就够理解一半

```java
public final class EchoServer {
    public static void main(String[] args) throws InterruptedException {
        EventLoopGroup boss = new NioEventLoopGroup(1);
        EventLoopGroup worker = new NioEventLoopGroup();
        try {
            ServerBootstrap bootstrap = new ServerBootstrap()
                    .group(boss, worker)
                    .channel(NioServerSocketChannel.class)
                    .option(ChannelOption.SO_BACKLOG, 1024)
                    .childOption(ChannelOption.TCP_NODELAY, true)
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ch.pipeline().addLast(new EchoHandler());
                        }
                    });
            ChannelFuture future = bootstrap.bind(8080).sync();
            future.channel().closeFuture().sync();
        } finally {
            boss.shutdownGracefully();
            worker.shutdownGracefully();
        }
    }
}

@Sharable
final class EchoHandler extends ChannelInboundHandlerAdapter {
    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        ByteBuf in = (ByteBuf) msg;
        try {
            ctx.writeAndFlush(in.retain());   // 交给下游写出，引用计数自己还
        } finally {
            in.release();                     // 入站的这份引用必须还
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        cause.printStackTrace();
        ctx.close();
    }
}
```

这段代码有三处值得停一下：

1. `boss` 只给 1 个线程。accept 是极轻的操作，多个线程抢 accept 只会增加竞争；真正吃线程的是 worker。
2. `childHandler` 是每个新连接各自建 pipeline，`handler` 是 ServerChannel 自己的——两者不是一回事，配错会发现 handler 只跑一次。
3. `msg` 是 `ByteBuf`，引用计数在 Netty 里是强制的。`writeAndFlush` 会把引用转移给写出队列，所以先 `retain()` 再让 `finally` 里的 `release()` 配对。漏掉一个 `release`，就是一次堆外内存泄漏；多 release 一次，就是 `IllegalReferenceCountException`。这个话题在 05 会展开，现在只要记住：**Netty 没有 GC 兜底，引用计数是契约不是建议。**

## 五、什么情况下不该上 Netty

Netty 的复杂度是实打实的税，不是所有人都该交。

- **短连接、低并发**：一个 Tomcat + 线程池能撑住的量级，上 Netty 只是把可维护性换成还没用上的性能。
- **团队没有事件循环经验**：Netty 的事故里，一半以上是"在 EventLoop 里做了阻塞操作"或"忘了 release"。这类问题不会在测试里暴露，会在流量峰值时集中爆发。
- **需要成熟的 HTTP 语义**：直接用 Spring WebFlux / Reactor Netty，别自己拿 `HttpServerCodec` 拼路由、分块、压缩和 keep-alive——那些坑别人已经踩完了。

反过来说，如果你的业务是**长连接、自定义协议、或者连接数与线程数必须解耦**，那 Netty 基本是 Java 里的默认答案：IM、推送、网关、RPC、物联网接入，都属于这一类。

## 六、下一篇要解决的事

Reactor 给了模型，但模型跑在内核能力上。第 02 篇往下走一层：`Selector` 到底怎么被唤醒，`select` / `poll` / `epoll` 的差别在哪，Netty 为什么要自己重建 `Selector`，以及什么时候该把 `NioEventLoopGroup` 换成 `EpollEventLoopGroup`。

---

_Netty 系列 01｜基于 Netty 4.1.x_
