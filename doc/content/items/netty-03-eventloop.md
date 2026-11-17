# EventLoop 与线程模型：一根线程要照看多少连接

> 标签：Netty、EventLoop、线程模型

第 02 篇讲了 `Selector` 怎么被唤醒。这一篇讲它被谁唤醒、醒来之后干什么、以及为什么"在 handler 里查一次数据库"能让整个网关雪崩。

`EventLoop` 是 Netty 线程模型的全部。它只有一个循环，循环里只有三段：**等事件、处理事件、跑队列**。听起来简单，但每一段都有它自己的约束，而且这些约束会直接决定你的代码能不能上生产。

## 一、`EventLoop` 的两个身份

`EventLoop` 同时是 `EventExecutor`：

- 作为 **IO 线程**：跑 `select`，收发字节，驱动 pipeline。
- 作为 **执行器**：接受 `execute(Runnable)` 提交的任务，在自己的线程里跑。

两个身份共用一根线程，所以 `eventLoop.execute(...)` 其实就是"把这活排到自己前面那根线程的任务队列"。这一点支撑了 Netty 最常用的一招——**跨线程切回 IO 线程**：

```java
// 在业务线程里想写回连接：不要直接 channel.write（会加锁），交给它自己的 EventLoop
channel.eventLoop().execute(() -> channel.writeAndFlush(data));
```

## 二、Boss 与 Worker 的分工

`ServerBootstrap.group(bossGroup, workerGroup)` 里两个 Group 的职责完全不同：

| | Boss（MainReactor） | Worker（SubReactor） |
| --- | --- | --- |
| 线程数 | 通常 1 | 默认 `CPU 核数 × 2` |
| 干什么 | `accept` 新连接，注册到 Worker | 该连接上所有读写、编解码、handler 回调 |
| 阻塞代价 | 无法再 accept 新连接 | 这根线程上**所有**连接一起停 |

默认线程数来自 `NettyRuntime.availableProcessors() * 2`，可用 `-Dio.netty.eventLoopThreads=N` 覆盖。这个 `×2` 不是玄学：Netty 的 `EventLoop` 线程大部分时间在 `epoll_wait` 里挂着，多给一倍是为了在部分线程处理事件时，仍有线程能接住新就绪的 fd。**但它不是"连接均摊"的保证**——`Channel` 到 `EventLoop` 是按注册顺序轮询分配的，热点连接全落在同一个 EventLoop 上是完全可能的。

![Boss、Worker 与业务线程池的分工](assets/netty-03-thread-model.svg)

## 三、run 循环：三段与被忽略的第四件事

```java
// NioEventLoop.run()：简化
for (;;) {
    int strategy = selectStrategy.calculateStrategy(selectNowSupplier, hasTasks());
    switch (strategy) {
        case SelectStrategy.SELECT:
            select(wakenUp.getAndSet(false));        // 1. 等事件（最多阻塞到下一个定时任务到期）
            break;
        default:
    }
    processSelectedKeys();                            // 2. 处理 IO 事件
    ranTasks = runAllTasks();                         // 3. 跑任务队列
    if (ranTasks == 0 && ioRatio < 100) { ... }       // 配额耗尽就提前返回
}
```

三段之间的比例由 `ioRatio` 控制，默认 **50**。注意它的量纲是**时间比**，不是"50% 时间做 IO"：一轮里 IO 花了 `ioTime` 纳秒，那么本轮给任务队列的预算是 `ioTime * (100 - ioRatio) / ioRatio`。所以：

- `ioRatio = 100`：不限任务时间，跑到队列空为止。适合 IO 轻、任务多。
- `ioRatio = 50`：任务时间 ≈ IO 时间。默认值，多数场景够用。
- 调小（如 30）：偏向 IO，任务会被更频繁地打断。**高吞吐网络服务可以这么调，但会让批量任务变慢**。

![EventLoop 一轮的三段与 ioRatio 配额](assets/netty-03-runloop.svg)

第四件事容易被忽略：**定时任务**。`schedule()` / `scheduleAtFixedRate()` 的到期时间参与 `select` 的超时计算，所以一个 10 秒一次的定时任务会把 `select` 的最长阻塞时间压到 10 秒以内。这不是缺点——它保证了定时任务不会因为没流量而饿死。

## 四、"不要阻塞 EventLoop"到底在说什么

`EventLoop` 的线程数固定，每个线程负责 N 个连接。**只要有任何一个 handler 在这根线程上阻塞，它负责的 N 个连接全部停摆**。停摆期间：新数据不被读取（对端发送窗口塞满，写到阻塞）、心跳不被响应（连接被判死）、超时不触发（定时任务排在阻塞后面）。

典型的阻塞源，按出现频率排：

1. **JDBC 同步调用**。最常见的杀手。数据库抖动 200ms，这根线程上的所有连接延迟全部 +200ms。
2. `Thread.sleep` / `future.get()` / `CountDownLatch.await()`：任何等待型调用。
3. **同步 HTTP 客户端**：`RestTemplate`、`HttpURLConnection`、甚至某些版本的 `Feign` 默认实现。
4. **Reactor 的 `block()`**：在 WebFlux 里调用了阻塞式 API 的典型姿势。
5. **大对象序列化 / 压缩 / 加密**：CPU 密集型，虽然不"阻塞"，但占用时间同样可观。
6. **日志同步落盘**：`FileAppender` 未开异步，磁盘一抖全停。

正确的隔离方式有两层，选一层就够：

- **业务线程池（推荐）**：pipeline 上加 `EventExecutorGroup`，把耗时 handler 挪出去。注意它改变的是 handler 的执行线程，`ByteBuf` 的引用计数责任不变。
- **异步客户端**：数据库用 R2DBC，HTTP 用 `WebClient` / 异步 SDK，从源头不产生阻塞。

```java
EventExecutorGroup businessGroup = new DefaultEventExecutorGroup(16);
bootstrap.childHandler(new ChannelInitializer<SocketChannel>() {
    @Override
    protected void initChannel(SocketChannel ch) {
        ch.pipeline()
          .addLast(new IdleStateHandler(30, 0, 0))
          .addLast(new FrameDecoder())
          .addLast(businessGroup, new BlockingBusinessHandler());   // 只在业务池里跑
    }
});
```

一旦上了业务池，"同一个 Channel 的 handler 串行执行"这个保证仍然成立（Netty 会按 Channel 绑定到同一个 `EventExecutor`），但并行度来自池的线程数。**代价是丢掉了"无锁"这个红利**，所以共享状态要自己加保护。

## 五、检测：别等出事才想起来

- **BlockHound**：字节码层面给阻塞方法装上探针，一旦在标记为"非阻塞"的线程上调用就抛异常。接入简单，但会误报（比如 `ThreadLocal` 初始化、类加载造成的锁竞争），需要维护白名单。
- **自己埋点**：在 handler 入口记录 `System.nanoTime()`，超过阈值打 WARN。比 BlockHound 温和，能捕获"没有阻塞但很慢"的情况。
- **`jstack` 采样**：连续抓 5 次，看同一 EventLoop 线程是否总在同一处。

## 六、优雅关闭

```java
boss.shutdownGracefully(0, 5, TimeUnit.SECONDS);      // quietPeriod=0 立即开始
worker.shutdownGracefully(5, 15, TimeUnit.SECONDS);   // 静默 5s 后再关，给在途请求留时间
```

`shutdownGracefully(quietPeriod, timeout, unit)` 的语义常被读错：

- `quietPeriod`：**连续这么久没有新任务提交**才真正开始关闭。取值大于 0 意味着"再等等，可能还有活"。
- `timeout`：最长等多久，超时强制退出。
- 返回的 `Future` 要 `sync()`，否则主线程先退出，进程被杀，等同于不优雅。

关闭期间新连接被拒绝、已有连接跑完在途消息——这才是"优雅"的全部含义。它和保护现场无关，只和"别把已经收下的请求丢掉"有关。

下一篇进 pipeline：同样一段业务代码，放在 `addLast` 的什么位置，决定了它拿到的是字节还是对象；`ctx.write` 和 `channel.write` 差一个参数，输出路径却完全相反。

---

_Netty 系列 03｜基于 Netty 4.1.x_
