# 从 Netty 到 WebFlux：四层之间，线程、背压和内存各自归谁

> 标签：Netty、Reactor Netty、WebFlux、背压

第一次把一个阻塞查询写进 WebFlux 的 `map` 时，我盯着日志里那根叫 `reactor-http-nio-4` 的线程想了很久：这个名字里没有 "worker"，也没有 "pool"，它到底是谁的线程，为什么一次 30ms 的 JDBC 调用能让整台机器的 QPS 掉一个数量级。

后来发现这类问题都有一个共同的形状：**你以为自己站的那一层，和代码实际运行的那一层，不是同一层**。以为 `map` 在业务线程池里跑，其实在 EventLoop 上；以为 `DataBuffer` 用完 GC 会收，其实它是池化堆外内存；以为 `WebClient` 的 `responseTimeout` 是"整个请求多久超时"，其实是"两次网络读之间最多隔多久"。

这篇把从 socket 到 `@GetMapping` 的这段路拆开，讲清楚中间四层各自守什么边界，以及线上那些"看起来像 WebFlux 的 bug"分别应该去哪一层找。

口径先说清楚：Spring Boot 3.x（3.4 / 3.5 对应 Reactor Netty 1.2.x，3.3 及以前是 1.1.x），Netty 4.1.x。文中标注「实测」的输出，是我在本机用 reactor-netty 1.2.18 + Netty 4.1.135 + spring-web 6.2.9 打的小探针跑出来的，不是从文档抄的；涉及数值的地方都写了条件，你的核数和版本不同，数字会变。

## 一、四层：从你的 Controller 到 epoll

除了你写的业务代码，中间有四层。它们在代码里各自有名字，但在一次请求里是串在一条线程上的：

![从业务代码到 epoll：四层各自管什么](assets/netty-19-layers.svg)

| 层 | 代表类型 | 守的边界 | 坏了的样子 |
| --- | --- | --- | --- |
| 业务代码 | `@RestController`、`Mono`/`Flux` | 语义：参数、事务、领域规则 | 阻塞、忘了订阅、异常被 `onErrorResume` 吃掉 |
| Spring WebFlux | `DispatcherHandler`、`HandlerMapping`、`WebFilter`、`HandlerAdapter` | 路由与横切：URL 到方法、过滤器顺序、返回值怎么写出 | 404/415、过滤器顺序反了、`@RequestBody` 解析失败 |
| 适配层 | `ReactorHttpHandlerAdapter`、`ReactorServerHttpRequest`、`HttpWebHandlerAdapter` | 对象翻译：Reactor Netty 的请求对象 ↔ Spring 的 `ServerHttpRequest`、`ByteBuf` ↔ `DataBuffer` | header 大小写/重复、body 没人消费、`DataBuffer` 泄漏 |
| Reactor Netty | `HttpServer`、`HttpClient`、`HttpServerOperations`、`ByteBufFlux` | 连接与请求生命周期：池、超时、背压、keep-alive | `PoolAcquireTimeoutException`、连接不复用、响应挂住 |
| Netty | `EventLoop`、`Channel`、`ChannelPipeline`、`ByteBuf` | 字节与事件：读写、编解码、引用计数、水位线 | 线程被阻塞、`IllegalReferenceCountException`、直接内存涨 |

服务端的调用链，把上面那张表变成一次具体的下探：

```text
NioEventLoop.run() → selectedKeys → unsafe.read()
  └─ reactor.left.httpCodec            HttpServerCodec（请求解码 / 响应编码）
      └─ reactor.left.httpTrafficHandler   HttpTrafficHandler（keep-alive、请求计数）
          └─ reactor.right.reactiveBridge  ChannelOperationsHandler（回调 → 数据流的桥）
              └─ HttpServerOperations.onInboundNext → handler.apply(req, res)
                  └─ ReactorHttpHandlerAdapter.apply
                      └─ HttpWebHandlerAdapter.handle（建 DefaultServerWebExchange）
                          └─ ExceptionHandlingWebHandler → FilteringWebHandler（WebFilter 链）
                              └─ DispatcherHandler.handle
                                  └─ HandlerMapping → HandlerAdapter → 你的方法返回 Mono
```

这条链有三个容易看漏的点。

**第一，`WebFilter` 不在 Reactor Netty 的 pipeline 里。** 它是 `FilteringWebHandler` 里的一条 `DefaultWebFilterChain`，跑在 `DispatcherHandler` 之前、但完全在 Spring 的对象模型内。所以你在 `WebFilter` 里做的事，和 Netty 的 handler 没有关系——想在字节层面拦东西，得用 `NettyServerCustomizer` 往 pipeline 里加 handler，不是 `WebFilter`。

**第二，`ReactorHttpHandlerAdapter` 是个 `BiFunction`，不是 `HttpHandler` 接口。** 在 Reactor Netty 1.x 里，`HttpServer.handle(...)` 收的是 `BiFunction<HttpServerRequest, HttpServerResponse, Publisher<Void>>`，Spring 这边正好把适配器实现成这个形状。这解释了为什么"Spring 的响应式栈和裸 Reactor Netty"能无缝接上：中间只隔着一个函数。

**第三，异常处理有两套。** `ExceptionHandlingWebHandler` 管业务异常到 HTTP 状态的映射（`@ControllerAdvice`、`ResponseStatusException`）；而连接级异常（读超时、连接被重置、写失败）在 Reactor Netty 那层就已经决定了连接的死活，走不到 `DispatcherHandler`。线上看到 500 和看到连接直接断，是两个层的事。

## 二、Reactor Netty 干的事：把回调翻译成数据流

Netty 的接口是回调：`channelRead(ctx, msg)`、`channelInactive(ctx)`、`write(msg, promise)`。Reactor 的接口是信号：`onNext`、`onComplete`、`onError`、`request(n)`、`cancel`。Reactor Netty 做的就是这两套语义之间的翻译，而翻译的现场就是那条 pipeline。

### pipeline 里到底有几个 handler

不用猜。起一个默认配置的 `HttpServer`，在 `doOnConnection` 里把 pipeline 名字打出来（实测）：

```text
[default] pipeline=[reactor.left.httpCodec,
                    reactor.left.httpTrafficHandler,
                    reactor.right.reactiveBridge,
                    DefaultChannelPipeline$TailContext#0]
```

只有三个，而且顺序固定：编解码在最前，流量统计在中间，桥接器在最后。`reactor.right.*` 这个前缀是 Reactor Netty 的约定——左边（`reactor.left.*`）是它加在入站方向前面的 handler，右边是它挂在末尾的桥。

加上 `readTimeout` 之后，再打一次（实测，只留 handler 名字）：

```text
[default]                ... httpCodec, httpTrafficHandler, reactiveBridge
[readTimeout 5s]         ... httpCodec, httpTrafficHandler, readTimeoutHandler, reactiveBridge
```

`reactor.left.readTimeoutHandler` 插在桥之前，意味着超时异常是从 Netty 的 `ReadTimeoutHandler` 抛出来、经桥变成 `onError` 的，而不是从你的业务代码里冒出来的。这解释了一个常见疑问：为什么 `readTimeout` 触发的异常在你的 `@ExceptionHandler` 里抓不到——它发生在请求还没进入 `DispatcherHandler` 的时候。

按需加进来的还有：`HttpContentCompressor`（开了 `compress`）、`SslHandler`（TLS）、`HttpServerCodec` 换成 h2 相关的几个（`H2OrHttp11Codec`、`H2MultiplexHandler`）、`AccessLogHandler`。想确认自己那套配置最终长什么样，`doOnChannelInit` 里打一次名字就够了，比翻文档快。

### 三个方向上的翻译

| Netty | Reactor Netty | Reactor |
| --- | --- | --- |
| `channelRead(ctx, HttpContent)` | `FluxReceive.onNext` | `Flux<DataBuffer>` 的 `onNext` |
| `channelRead` 直到 `LastHttpContent` | `FluxReceive.onComplete` | `onComplete` |
| 连接异常 / 读超时 | `FluxReceive.onError` | `onError`（不是 `onComplete`） |
| `channelInactive` | `onInboundComplete` / `onInboundError` | 对应上游终止 |
| `write(msg, promise)` | `NettyOutbound.send(Publisher)` | 订阅 Publisher，按 `request(n)` 拉 |
| 写不出去（超水位线） | `isWritable=false` | 暂停 `request(n)` |

四个推论，每条都能对上一种线上现象：

**你不订阅，body 就不读。** `req.receive()` 返回的是冷流，`request(n)` 来多少它才读多少；demand 用尽之后 `AUTO_READ` 会被关掉，socket 就不再从内核缓冲区取了（第四节有实测输出）。所以"请求体太大了，框架先整包读进内存再交给我"这个假设是错的——它是流式的，除非你自己 `aggregate()`，或者用 `@RequestBody` 让 codec 按 `max-in-memory-size` 聚合。

**`channelInactive` 不等于 `onComplete`。** 正常读完整个 body 才是 `onComplete`；客户端中途断开、或者服务端 `readTimeout` 触发，走的是 `onError`，异常类型通常是 `AbortedException` 或 `IOException`。把 body 处理写成 `doOnComplete` 里落库、指望"断开也会走一遍"，会丢数据。

**取消订阅基本等于放弃这条连接。** `res.send(publisher)` 的流被 cancel，意味着响应写不完，HTTP/1.1 的连接就没法再复用，Reactor Netty 会把它 dispose 掉。所以用 `Mono.timeout()` 兜底时，超时之后连接是废的，别指望它回池——这也是"总超时"比"响应超时"贵的地方。

**写侧是拉模式。** 你的 `Flux` 生产多快，取决于下游 `request` 多少。下游是 socket，`request` 的节奏由水位线决定——第 08 篇讲的 `ChannelOutboundBuffer` 和 `isWritable()`，在响应式里换了个名字继续存在。

## 三、线程模型：那根 `reactor-http-nio-N` 是谁的

先回答名字。我用 Spring 的 `ReactorResourceFactory`（Boot 自动配置里那个）建了一套 `LoopResources`，提交一个任务打线程名（实测）：

```text
plain LoopResources.create("http")        -> http-nio-1
LoopResources.create("reactor-http")      -> reactor-http-nio-1
Spring ReactorResourceFactory 默认         -> reactor-http-nio-1
```

所以 `reactor-http` 这个前缀是 `ReactorResourceFactory` 给的，`-nio` 由 `LoopResources` 拼上（native 传输时是 `-epoll`），最后的数字是 Netty `DefaultThreadFactory` 的全局计数器。三条实测结论值得记住：

1. **数字不是连接号，也不是线程池里的序号。** 我连续起了两个 server，看到的线程名是 `-2`、`-3`、`-5`。缺的号被 boss 线程和别的 EventLoopGroup 吃掉了。拿 `-N` 的大小去推断并发量是错的。
2. **一根线程服务多条连接。** 同一个连接上的所有回调固定在同一根线程，不同连接会被分到不同线程——这就是 Netty 的 EventLoop 亲和性，WebFlux 没有改变它。
3. **worker 数量默认等于核数。** 这台 16 核机器上 `LoopResources.DEFAULT_IO_WORKER_COUNT = 16`（实测），可用 `-Dreactor.netty.ioWorkerCount=N` 覆盖。容器里 `availableProcessors()` 常常是宿主机的核数，这时候要显式设小，否则 16 个 EventLoop 抢 2 个 CPU，光上下文切换就够呛。

### 阻塞的代价可以算

如果一次请求在 `reactor-http-nio` 上阻塞 30ms，这根线程在这 30ms 里不能处理任何其他连接的读写。单线程的理论上限就是 `1 / 0.03 ≈ 33` 次/秒，16 根线程加起来约 533 次/秒——注意这是"全部时间都花在阻塞调用上、且请求分布均匀"的乐观估算，真实值更低，因为一次请求往往不止一处阻塞。

对照一下：同一个 30ms 的查询放在 Tomcat 的 200 线程池里，单机的理论上限是 `200 / 0.03 ≈ 6600` 次/秒（同样只是估算）。两者差大约 12 倍，这就是开头那个 QPS 掉一个数量级的原因——不是 WebFlux 慢，是它把"线程数换吞吐"这条路堵死了，你必须让 EventLoop 上的代码真的不阻塞。

### 切线程：`publishOn` 和 `subscribeOn` 不是同义词

| 算子 | 影响哪一段 | 典型用途 |
| --- | --- | --- |
| `publishOn(scheduler)` | 它**下游**的 `onNext`/`onComplete` 在哪个线程执行 | 阻塞逻辑之前切走，之后切回来 |
| `subscribeOn(scheduler)` | 它**上游**的订阅动作（含 `Flux.fromCallable` 的执行）在哪个线程 | 包住一个阻塞的数据源 |
| `Schedulers.boundedElastic()` | 有界弹性池，阻塞任务的默认去处 | JDBC、文件 IO、老 SDK |

```java
Mono.fromCallable(() -> jdbc.queryForList(sql))     // 阻塞在这里
    .subscribeOn(Schedulers.boundedElastic())       // 决定它跑在哪
    .map(this::toDto);                              // 又回到 boundedElastic 的线程
```

`boundedElastic` 的默认规模（这台 16 核机器实测）：线程数 `10 × 核数 = 160`，队列 `100000`，可用 `reactor.schedulers.defaultBoundedElasticSize` / `...QueueSize` 调整。这两个数说明它并不"无限"——160 根线程全堵住、队列积到 10 万，下一个任务就是 `RejectedExecutionException`。真到了这一步，问题不在调度器，在你的下游。

`subscribeOn` 的坑在于它只影响"订阅动作"，对已经在跑的 `Flux` 无效。比如 `webClient.get().retrieve().bodyToMono(String.class).subscribeOn(boundedElastic())` 不会让 HTTP 请求跑到别的线程——请求本来就在 EventLoop 上异步进行，`subscribeOn` 只是把"发起订阅"挪了过去。

### BlockHound：把"偷偷阻塞"变成异常

`reactor-http-nio` 上阻塞不会抛异常，它只是慢，所以只能靠工具。BlockHound 在字节码层面给"标记为非阻塞的线程"装上探针，一旦检测到 `Thread.sleep`、`InputStream.read`、`synchronized` 长持有这类调用，直接抛 `BlockingOperationError`。

```java
// 只在测试/预发装，生产装上会明显掉吞吐
BlockHound.builder()
    .allowBlockingCallsInside("com.example.LegacySdk", "init")  // 明知故犯的地方显式豁免
    .install();
```

JDK 13+ 还需要加 `-XX:+AllowReducedBootstrapClassUse`，不然装不上；Spring Boot 默认不引入它，依赖要自己加。它的价值在于把"上线后 QPS 莫名下降"提前成"CI 里一个红色用例"——WebFlux 项目的测试里没有 BlockHound，等于线程模型这一块完全没有测试覆盖。

## 四、背压：Netty 的水位线，Reactor 的 `request(n)`

背压这个词在两层里各有一套实现，而且是真的连在一起的：

![一次请求体读取里，request(n) 怎么变成 AUTO_READ](assets/netty-19-bridge.svg)

读侧：Reactor 的 `request(n)` 到 `FluxReceive`，`FluxReceive` 直接操作 `Channel.config().setAutoRead(false)` 和 `channel.read()`。我打了一个探针：服务端 `req.receiveContent().limitRate(1).delayElements(300ms)`，客户端 POST 4MB，每收到一块就打一次 `isAutoRead()`（实测）：

```text
chunk=8192 autoRead=false refCnt=1
chunk=8192 autoRead=false refCnt=1
chunk=8192 autoRead=false refCnt=0
...
```

三件事同时被证实了：单块大小是 8192（默认接收缓冲，不是整包）；`request(1)` 消费完之后 `AUTO_READ` 立刻变 false，socket 不再读；`refCnt` 在延迟消费后可能已经是 0——第五节会展开这条。

写侧：`res.send(publisher)` 内部对上游 `request(n)`，`n` 由 `ChannelOperations` 根据水位线决定。`ChannelOutboundBuffer` 里的未发送字节超过高水位（默认 64KB）时停止 `request`，降到低水位以下再继续。所以"响应式自动处理背压"这句话成立的前提是：**你的上游真的尊重 `request(n)`**。

这里有个分水岭算子：

```java
// 无界缓冲：消费端慢，内存就一路涨到 OOM，且没有任何日志
flux.onBackpressureBuffer()

// 有界 + 策略：满了按策略处理，至少行为是可预期的
flux.onBackpressureBuffer(1024, BufferOverflowStrategy.DROP_OLDEST)
```

`onBackpressureBuffer()` 无参版本用的是无界队列（`Queues.unbounded()`）。它在"上游是 `Flux.interval`、下游是慢数据库"这种组合里几乎必然出事：内存增长的曲线是线性的、没有任何异常，直到容器 OOMKill。我在 code review 里看到这个算子会先问一句"你确定上游有限吗"，因为绝大多数人加它只是为了消掉一个 `OverflowException`。

请求体的聚合上限是另一处：`@RequestBody` 走 codec 聚合，受 `spring.codec.max-in-memory-size`（默认 256KB）约束，超了抛 `DataBufferLimitException`。`DataBufferUtils.join(flux)` 不带上限的那版没有这个保护，默认把所有块拼进内存——上传接口用它就等于把 `max-in-memory-size` 绕过去了。

## 五、内存：`DataBuffer` 只是 `ByteBuf` 的一层皮

Spring 的 `DataBuffer` 抽象是为了让上层不依赖 Netty。但在 WebFlux + Reactor Netty 的组合里，它是**同一块内存**：

```java
NettyDataBufferFactory factory = new NettyDataBufferFactory(PooledByteBufAllocator.DEFAULT);
NettyDataBuffer buffer = factory.wrap(byteBuf);   // 不拷贝，包一层
ByteBuf native = buffer.getNativeBuffer();        // 拿回原对象，refCnt 是同一个
```

`wrap(ByteBuf)` 不 retain、不拷贝，`NettyDataBuffer` 的 `release()` 直接减那个 `refCnt`。于是第 05 篇的三条规则原样搬过来，只是名字换了：

| 场景 | 谁负责 release |
| --- | --- |
| `ServerHttpRequest.getBody()` 的每个 `DataBuffer` | 订阅方。交给 `@RequestBody`/codec 时框架负责；自己 `subscribe` 就自己负责 |
| `res.writeWith(Publisher<DataBuffer>)` | 交给 Reactor Netty 后不要再碰，写完由它释放 |
| `DataBufferUtils.join(flux)` 的结果 | 调用方，`try/finally` 里 `DataBufferUtils.release(joined)` |
| `ClientResponse.bodyToMono(String.class)` | 框架内部释放，你不用管 |
| `WebClient` 下载到文件 | 用 `DataBufferUtils.write(...)`，它自己管 |

`DataBufferUtils.release` 返回 `boolean`：已经释放过返回 `false`，不抛异常。这一点比 Netty 的 `release()` 友好，也让"重复释放"从崩溃变成一个静默的 false——排查时要留意。

我在探针里踩了一个真实的坑，值得抄下来当反面案例。给入站内容加了 300ms 的 `delayElements`，然后逐个打 `refCnt`（实测输出见上一节），有几块已经是 `refCnt=0`：**框架在同步回调返回后就释放了它们**。也就是说，把 `DataBuffer`/`HttpContent` 从回调里带出去（放进队列、`Mono.fromCallable` 的闭包、异步日志），必须 `retain()`，否则你手里是一个已释放的句柄，读的时候 `IllegalReferenceCountException`，或者更糟——读到别人复用的数据。

同一个探针里我多写了一句 `content.release()`，立刻得到：

```text
io.netty.util.IllegalReferenceCountException: refCnt: 0, decrement: 1
```

Reactor Netty 在桥里已经替你释放了入站的 `HttpContent`。所以"我要不要 release"的答案不是固定的，取决于你拿到的对象在谁的所有权里——这也是为什么第 05 篇要求 handler "只选一种基类"：混着用，责任就没法推理。

### 复现一次泄漏

不要靠猜。三步就够，全部可执行：

1. 开 `-Dio.netty.leakDetection.level=paranoid`（只在本机，采样 100% 会明显掉吞吐），复现请求路径。
2. 打开 `PooledByteBufAllocator` 的 metric，把 `usedDirectMemory` 和连接数一起打到面板上——**堆外内存曲线与连接数脱钩，就是泄漏**；两者同涨同落是慢消费者，不是泄漏。
3. 看 LEAK 报告里 `Created at` 第一个落在自己包名下的栈。`paranoid` 下它几乎必然指到那一行。

第 05 篇讲的 `ResourceLeakDetector` 采样和这里完全一致，因为下层就是同一个对象。差别只在于：在 WebFlux 里"漏"的位置更隐蔽，往往在某个 `doOnNext` 里把 `DataBuffer` 存进了缓存或队列。

## 六、WebClient：连接池、三个超时、一个 DNS

`WebClient` 本身很薄，真正决定行为的是它下面的 `HttpClient`。三个配置点值得逐条对齐。

![WebClient 的超时、连接池与 DNS 分别在哪一层](assets/netty-19-timeouts-pool.svg)

### 连接池

默认池是 Boot 的 `ReactorResourceFactory` 建的，名字 `webflux`。默认参数（reactor-netty 1.2.18 实测常量）：最大连接数 **32**、`pendingAcquireTimeout` **45s**、`maxIdleTime` **-1**（不因空闲回收）、`maxLifeTime` **-1**（不因寿命回收）、租借策略 **fifo**。

32 这个数字经常被忽略。对一个要扇出到十几个下游的服务来说，单个下游 32 条连接很容易成为瓶颈，而表现不是报错，是**排队**——延迟曲线整体右移，日志里什么都没有。压测时把 `metrics` 打开看 `reactor.netty.connection.provider.pending.connections`，比看 QPS 直观。

```java
ConnectionProvider provider = ConnectionProvider.builder("downstream-a")
        .maxConnections(200)
        .pendingAcquireTimeout(Duration.ofSeconds(2))   // 别用默认 45s
        .maxIdleTime(Duration.ofSeconds(30))
        .maxLifeTime(Duration.ofMinutes(10))
        .evictInBackground(Duration.ofSeconds(30))
        .metrics(true)                                   // 池指标，压测必开
        .build();

HttpClient httpClient = HttpClient.create(provider)
        .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 1000)
        .responseTimeout(Duration.ofSeconds(5))
        .doOnConnected(conn -> conn
                .addHandlerLast(new WriteTimeoutHandler(5)));
```

### 三个超时，三种语义

| 想限制的 | 配在哪 | 超了抛什么 |
| --- | --- | --- |
| TCP 建连 | `ChannelOption.CONNECT_TIMEOUT_MILLIS` | `ConnectTimeoutException`，包在 `WebClientRequestException` 里 |
| 拿到响应（读方向的空闲） | `HttpClient.responseTimeout(Duration)` | `io.netty.handler.timeout.ReadTimeoutException` |
| 写请求体 | `doOnConnected(conn -> conn.addHandlerLast(new WriteTimeoutHandler(...)))` | `WriteTimeoutException` |
| 整个调用（含排队、重试、解析） | 算子层 `Mono.timeout(Duration)` | `TimeoutException`，且**连接会被废弃** |

WebClient 会把它们统一包成 `WebClientRequestException`（连接/超时）或 `WebClientResponseException`（4xx/5xx），所以 `catch` 到根因得看 `getCause()`。

第二条要特别说清楚：`responseTimeout` 装的是 pipeline 里的 `reactor.left.responseTimeoutHandler`，管的是**每次网络读之间的最大间隔**，不是"请求发出到响应结束的总时长"。一个 60s 的慢接口只要每 5s 吐一个字节，`responseTimeout(5s)` 就不会触发。要卡总时长，只能在算子层 `timeout()`，代价是连接不能复用。

还要注意：客户端默认**没有** `responseTimeout`（不设就是不限），只设了连接超时。这是"下游卡住、线程挂在那里"的常见来源，比配错更常见的是压根没配。

### `PoolAcquireTimeoutException`

连接池拿不到连接时抛这个。它在 jar 里的全名是 `reactor.netty.internal.shaded.reactor.pool.PoolAcquireTimeoutException`，`extends java.util.concurrent.TimeoutException`——shaded 包名意味着你不该 `import` 它，但可以 catch 父类 `TimeoutException` 来区分"排队超时"和"下游超时"。它出现在日志里通常伴随两种前提：池子太小，或者下游整体变慢导致连接不归还。先看池指标，再动 `maxConnections`。

### DNS

默认解析器是 Netty 的 `DefaultNameResolver`，内部就是 `InetAddress.getByName`，**阻塞**，而且跑在发起连接的那根 EventLoop 上。域名解析一旦抖动（比如容器里的 DNS 超时重试），整个 EventLoop 上的所有连接一起卡。两个解法：

```java
// 1) 用 reactor-netty 的解析器配置（1.1+），把解析挪到独立 EventLoop
HttpClient.create().resolver(spec -> spec
        .queryTimeout(Duration.ofSeconds(2))
        .cacheMaxTimeToLive(Duration.ofMinutes(5))
        .runOn(LoopResources.create("dns", 1, true)));

// 2) 或者直接给 Netty 的异步解析器
HttpClient.create().resolver(new DnsAddressResolverGroup(
        new DnsNameResolverBuilder().channelType(NioDatagramChannel.class)
                .queryTimeoutMillis(2000)));
```

`netty-resolver-dns` 在 classpath 上才能用第二种。K8s 里给核心依赖配 `cacheMaxTimeToLive` 收益很直接：省掉每次建连的解析往返，也避开 DNS 抖动。

## 七、定制：`NettyServerCustomizer` 是首选入口

想改 pipeline、改 option、开 wiretap，都在这里。Boot 的扩展点是 `NettyServerCustomizer`（实测签名就是 `Function<HttpServer, HttpServer>`）：

```java
@Bean
NettyServerCustomizer nettyCustomizer() {
    return httpServer -> httpServer
            .wiretap("reactor.netty.http.server", LogLevel.INFO)
            .accessLog(true)
            .metrics(true, uri -> uri.replaceAll("/\\d+", "/{id}"));   // 压 URI 基数
}

@Bean
WebServerFactoryCustomizer<NettyReactiveWebServerFactory> factoryCustomizer(
        NettyServerCustomizer customizer) {
    return factory -> {
        factory.addServerCustomizers(customizer);
        factory.setLifecycleTimeout(Duration.ofSeconds(30));   // 优雅停机的等待上限
    };
}
```

几个判断：

- **`wiretap` 只在排障时开。** 它把每个字节和每个请求头都按行写进日志，量级是"每个请求几十行"，生产开一天能把磁盘写满，也会明显掉吞吐。把它挂在自己的 profile 开关后面（而不是写死在代码里）更划算：排障时打开、平时关着。
- **`metrics(true, ...)` 的第二个参数是 URI tag 的归一化函数。** 不做归一化，`/order/123456` 会变成一条独立的时间线，Micrometer 的 tag 基数直接爆炸。这个坑比忘开 metrics 更常见。
- **`accessLog` 和网关/入口的访问日志重复。** 有 SLB 或 gateway 的情况下，服务自己的 access log 一般只用来对账，没必要全量。
- **`lifecycleTimeout`** 决定 `SIGTERM` 之后等多久。WebFlux 停机时现有请求会被处理完，但要有个上限，否则滚动发布会卡住。

## 八、选型：什么情况下不该用 WebFlux

先给结论，再说理由。

| 你的情况 | 建议 |
| --- | --- |
| CRUD 为主，持久层是 JDBC/JPA（阻塞） | Spring MVC。想提并发就 Java 21 虚拟线程，别上 WebFlux |
| 大量下游 HTTP 调用、需要精细控制超时和背压 | WebFlux + `WebClient`，收益明显 |
| SSE / WebSocket / 长连接推送 | WebFlux 或裸 Netty，MVC 做这个很别扭 |
| 自定义二进制协议、要精确控制水位线和 pipeline | 裸 Netty，或者"Netty + 少量 Spring" |
| 要做 API 网关 | Spring Cloud Gateway（它本身就是 WebFlux + Reactor Netty `HttpClient`） |
| 团队不熟响应式，且没有明确的并发瓶颈 | MVC。响应式的调试成本是真金白银 |

顺带说一句 Spring Cloud Gateway：它是这套栈的产品化——路由匹配是 `RoutePredicateHandlerMapping`（另一个 `HandlerMapping`），路由级过滤走 `GatewayFilter`（和 `WebFilter` 是两套链，别搞混），真正的转发在 `NettyRoutingFilter` 里用 `HttpClient` 发出去。所以它的调优参数就是上一节那三件套换个前缀：`spring.cloud.gateway.httpclient.connect-timeout`、`response-timeout`、`pool.max-connections` / `pool.max-idle-time` / `pool.pending-acquire-timeout`。网关层最容易踩的坑是把 `response-timeout` 配得比后端还短——后端正常的长尾会被网关统一转成 504，而你在后端日志里什么都看不到。

关于虚拟线程，需要说清楚它解决的是什么：Java 21 + Boot 3.2+ 的 `spring.threads.virtual.enabled=true` 让 Tomcat 每个请求跑在一个虚拟线程上，阻塞的 JDBC 调用不再占住平台线程。对 MVC 来说这是"几乎免费的并发提升"，对 WebFlux 的主线程模型**没有影响**——`reactor-http-nio` 还是那几根平台线程。Reactor 3.6+ 提供的 `-Dreactor.schedulers.defaultBoundedElasticOnVirtualThreads=true` 只是把 `boundedElastic` 换成虚拟线程载体，属于局部优化，不是"WebFlux 也用上虚拟线程了"。

所以真实的取舍是：**WebFlux 用背压和流式处理换来了可预测的内存与延迟；虚拟线程用线程模型换来了写阻塞代码的自由。** 两者不是替代关系。我的判断是，新项目如果没有"流式/长连接/高扇出"这三个特征之一，MVC + 虚拟线程的总体成本更低；反过来，一旦你需要"下游慢的时候我能控制读多少"，那套能力只在响应式栈里有。

至于"什么时候下沉到裸 Netty"：当你要在 pipeline 里插自己的 handler（自定义协议、私有加密、精确的 `AUTO_READ` 控制），或者需要用 `ChannelGroup` 管理几十万长连接时，Spring 的抽象会挡路。WebFlux 的抽象成本不高，但它的表达能力上限就是 HTTP 语义——超出这个范围，绕过去比沉下去更贵。

## 九、留一份核对清单

这四层的问题，按下面的顺序查，基本不会走错层：

1. **看线程名。** 栈里是 `reactor-http-nio-*` 就是 EventLoop 上阻塞了；是 `boundedElastic-*` 就是阻塞任务的池子满了；是 `parallel-*` 说明某处漏了 `publishOn` 的显式调度。
2. **看 pipeline。** `doOnChannelInit` 打一次名字，确认 `readTimeoutHandler`、`SslHandler`、自定义 handler 在不在、顺序对不对。
3. **看池指标。** `pending.connections` 一直大于 0 = 池子不够或下游慢；`acquired` 上不去 = 请求根本没发出去。
4. **看堆外。** `usedDirectMemory` 与连接数脱钩 = 泄漏；同涨同落 = 慢消费者。两者处理方式完全相反。
5. **看背压。** 有 `onBackpressureBuffer()` 无参调用就先怀疑它；有 `DataBufferUtils.join(flux)` 无上限调用就检查 `max-in-memory-size` 有没有被绕过。

写到这里，这个 Netty 系列的第一阶段就算收口了：从 BIO 到 Reactor、从 epoll 到 EventLoop、从 pipeline 到 ByteBuf、从编解码到水位线，最后落到"这些机制在 Spring 的壳子里变成了什么名字"。机制没变，只是责任被重新分配了一层——知道每层替你做主了什么，才知道出问题时该找谁。

---

_Netty 系列专题｜基于 Spring Boot 3.x / Reactor Netty 1.1~1.2 / Netty 4.1.x_
