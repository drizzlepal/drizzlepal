# 虚拟线程：一次 park 之后，线程还剩下什么

> 标签：JUC、虚拟线程、结构化并发

先把这条本机输出贴出来，它是这一篇的起点：

```text
in virtual thread: VirtualThread[#28,worker-1]/runnable@ForkJoinPool-1-worker-1
isVirtual=true
after sleep, still on: worker-1
```

（JDK 21.0.9，`Thread.ofVirtual().name("worker-1").start(...)` 里打印 `Thread.currentThread()`。）

同一份代码换到本机的 JDK 17.0.16 编译，报错是：

```text
VT1.java:5: error: cannot find symbol
        Thread v = Thread.ofVirtual().name("worker-1").start(() -> {
                         ^
  symbol:   method ofVirtual()
```

`Thread.ofVirtual()` 在 JDK 19/20 是预览（JEP 425 / JEP 436），JDK 21 转正（JEP 444）。JDK 17 上没有这个东西，不是配置问题，也不是没开开关。

那条输出里有两段值得拆开：`VirtualThread[#28,worker-1]` 是 Java 层的线程身份，`@ForkJoinPool-1-worker-1` 是它此刻借用的**载体线程**。斜杠之后的部分只在挂载期间存在——我在另一个实验里从外部采样一条正在 `sleep` 的虚拟线程，打印出来是 `VirtualThread[#32,vt-sample]/timed_waiting`，`@` 后面什么都没有。它已经卸载了。

## 一、Continuation：挂起时栈去了哪里

虚拟线程的实现主体是一个 `Continuation`——一段可以在中途让出、之后从原处接着跑的栈。让出点由 JDK 自己插：`Thread.sleep`、`LockSupport.park`、`Socket` 读、`BlockingQueue.take` 这些会阻塞的地方，最终都走到 `Continuation.yield`。

`yield` 干的事很物理：把当前栈帧从载体线程的原生栈上搬下来，序列化成堆上的栈块，载体线程随即返回调度循环去跑别的虚拟线程。`unpark` 时再挑一条空闲载体 `mount`，把栈块搬回原生栈，从 yield 的下一行继续。

这个"搬"是有成本的。一次上下文切换在平台线程上是保存寄存器加换栈指针，在虚拟线程上还要多一次栈的复制（JDK 内部用 stack chunk 组织，拷贝量跟当前栈深度相关）。所以它不是免费的午餐：**挂起越频繁、栈越深，搬的次数和搬的量都越大**。一条虚拟线程在一个请求里 park 两百次（每次 Redis 一次、DB 一次），切换开销就会开始出现在火焰图里。我的判断是绝大多数 Web 请求远到不了这个量级，但如果你的代码在密集小 IO 上循环，虚拟线程不会比平台线程池更快——它只是更省线程。

![虚拟线程：Continuation 在载体线程上挂载与卸载](assets/juc-16-virtual-thread.svg)

两件容易看错的事：

**载体是稀缺的，虚拟线程不是。** 默认调度器是一个专用的 `ForkJoinPool`，并行度等于 CPU 核数（本机 16）。`Thread` 的 javadoc 里写明了两个调节参数：`jdk.virtualThreadScheduler.parallelism` 改并行度，`jdk.virtualThreadScheduler.maxPoolSize` 是载体数上限（默认 256）。我起过 2000 条虚拟线程做采样，`toString` 拿到 2000 个不同的虚拟线程名，载体始终只有 `worker-1` … `worker-16`。所谓"百万虚拟线程"指的是同时 park 住的线程数，不是同时执行的线程数。

**挂载关系会变。** 同一条虚拟线程 `sleep` 前后可能落在不同载体上。任何把"线程名 → 载体"当稳定映射的推断都是错的，包括按载体名做线程亲和性、或者拿载体名当限流 key 的技巧。

## 二、载体的账：一次实测

pinning 不只是"少了一条载体"这种定性说法，它的代价可以直接量出来。同一台机器、同一个 JVM，240 个虚拟线程各自持一把**自己独占**的监视器然后 `sleep(300)`，与各自持一把 `ReentrantLock` 再 `sleep(300)`，对比：

```text
n=240 载体数=16 墙钟=4527ms          ← synchronized 持锁 sleep
n=240 载体数=13 墙钟=318ms           ← ReentrantLock 持锁 sleep
```

第一行几乎就是算出来的：240 ÷ 16 × 300ms ≈ 4500ms。每个虚拟线程都钉在载体上不动，16 条载体排队服务 240 个"阻塞"，串行化成了 15 轮。第二行是正常行为：park 时卸载，240 个等待重叠在一起，墙钟只有 300ms 出头，载体甚至只用到 13 条（其余在空闲）。

这里还有一个值得记的观察：pinning 场景下载体**没有**扩容，仍然是 16。`maxPoolSize=256` 是上限，不是"钉住就自动补人"的承诺。我在 200 个、240 个两轮测试里都没看到载体数超过并行度，所以别指望靠这个上限兜住 pinning——它兜不住。

同一个实验结果换个角度看：**pin 住的不只是虚拟线程，还有它后面排队的所有虚拟线程**。这就是为什么"JDK 21 上有个 synchronized 包着 HTTP 调用"能让整个服务的 P99 突然变难看，而单看线程栈什么都发现不了。

定位 pin 点的开关是 `-Djdk.tracePinnedThreads=full`，JDK 21 上它会在第一次 pin 时打印整条栈：

```text
VirtualThread[#28,vt-sync]/runnable@ForkJoinPool-1-worker-1 reason:MONITOR
    java.base/java.lang.VirtualThread$VThreadContinuation.onPinned(VirtualThread.java:199)
    java.base/java.lang.Thread.sleep(Thread.java:507)
    Pin.sleep(Pin.java:27)
    Pin.lambda$main$0(Pin.java:11) <== monitors:1
```

![pinning：什么情况下虚拟线程会把载体钉住](assets/juc-16-pinning.svg)

`reason:MONITOR` 说清是被监视器钉住的，`monitors:1` 是持有层数，最后两行是自己的代码——这就够了，不用再猜。同样的程序在 JDK 25.0.4 上加同一个参数跑，这条输出**一条都没有**，因为 JEP 491（JDK 24）把监视器改成了可挂起。生产环境别长期开这个参数（每次 pin 都打栈，日志会很吵），压测时开一轮就够。

## 三、它替代的不是线程池，是回调

这一点容易被误解。虚拟线程上线后最常听到的说法是"线程池可以开大了"，其实它动的是写法的成本结构。

thread-per-request 模型下，一条线程服务一个请求，代码是直线的，代价是线程贵（默认 1MB 栈、内核调度、上下文切换微秒级）。所以大家把线程池开小，然后用异步来省线程——Reactor、CompletableFuture 链、回调。异步把线程数压下去了，代价转移到了代码上：

```java
// 回调式：每一步一层嵌套，错误处理散在各层，超时要每层单独设
client.getUser(id, user ->
    client.getOrders(user, orders ->
        client.getCoupons(orders, coupons ->
            render(user, orders, coupons))));

// 同步写法：跑在虚拟线程里，它就是一段普通代码，异常和超时按顺序读
User user = client.getUser(id);
List<Order> orders = client.getOrders(user);
List<Coupon> coupons = client.getCoupons(orders);
render(user, orders, coupons);
```

虚拟线程把"线程贵"这个前提拆掉了，于是第二段写法重新变得可行：阻塞的调用在虚拟线程里只花一次栈拷贝，不占 OS 线程。**它替代的是回调的复杂度，不是线程池本身**——平台线程池还在，只是退到了载体那一层，你不用再手工调它。

反过来，Reactor 有一件事虚拟线程给不了：**背压**。`Flux` 的 `request(n)` 是"下游告诉上游我只能吃这么多"，而虚拟线程里的阻塞调用只会等，不会回头告诉上游慢一点。虚拟线程下做背压只能靠有界队列 + 拒绝，或者信号量，都是手工活。所以"数据流式处理、需要端到端背压"的场景，Reactor 仍然是更合适的工具；"请求-响应、每步都在等下游"的场景，虚拟线程的写法更省人。

## 四、哪些场景它帮不上忙

虚拟线程解决的是"线程在等 IO 时不要占着 OS 线程"。这个前提不成立的场景，它只是"更贵的普通线程"。

- **CPU 密集任务**。没有 yield 点，一个虚拟线程算 200ms 就独占载体 200ms，和平台线程一样。载体数还是 CPU 核数，吞吐不会变，反而多一层调度。CPU 密集该用固定大小的平台线程池。
- **持有连接池的调用**。虚拟线程把"线程数"这个上限拆掉了，数据库连接数没变。以前 200 条 Tomcat 线程挡住 200 个请求，现在 5000 条虚拟线程可以同时冲进来，全堵在 `HikariDataSource.getConnection()` 上。线程不再是瓶颈，连接池是；不设信号量的话，超时会从"线程池满"变成"等连接超时"，排查路径完全不同。
- **`synchronized` 里的阻塞**，上一节量过了。
- **每个请求一份大的 `ThreadLocal`**。虚拟线程是新建的，不是复用的，"线程池复用导致串号"的问题消失了；但"每个线程一份副本"的开销变成"每个虚拟线程一份"。开 10 万条虚拟线程、每条塞一个 10KB 的上下文，就是一个 GB 的堆。`Thread.Builder.OfVirtual` 有 `inheritInheritableThreadLocals(false)`，挡得住父线程继承那份，挡不住自己在 `set` 里放的那份。
- **依赖线程数做隔离的设计**。按线程数分片、按线程名路由、按线程数算许可的代码，在虚拟线程下全部失去意义——线程数不再是一个你能控制的量。

## 五、ThreadLocal 与 ScopedValue

`ThreadLocal` 的值挂在 `Thread` 对象的 `ThreadLocalMap` 上，虚拟线程也是 `Thread` 子类，也有这个 map。区别在生命周期：平台线程池里的线程活到进程结束，虚拟线程活一个请求。

所以 `finally` 里的 `remove()` 还得写，只是理由变了：以前主要防"下一个请求读到脏值"，现在多一层"让这批对象能早点被回收"。至于 `InheritableThreadLocal`，在虚拟线程上要格外小心——虚拟线程创建频率高，每一层 `new Thread` 都可能复制一份父线程的 map，而 JDK 21 给的开关只有 `inheritInheritableThreadLocals(false)`。

`ScopedValue`（JDK 21 预览 JEP 446，JDK 25 正式 JEP 506）是为此设计的替代品：值绑定在一段代码的词法作用域上，作用域结束自动失效，没有 `set/remove` 配对问题。本机实测（21 要 `--enable-preview`，25 直接编译过）：

```text
bound outside = false
bound inside  = true, value=u-42
child sees  = false
after run     = false
unbound get   = java.util.NoSuchElementException
```

`child sees = false` 这一行值得停一下：用 `Thread.ofVirtual().start()` 起的子线程**看不到**父线程的绑定。因为它不是结构化作用域里的子任务，只是一个碰巧在作用域内被创建的线程。换成 `StructuredTaskScope` fork 出来的子任务，同一个实验的结果是：

```text
subtask sees = u-42
```

继承是作用域给的，不是线程创建动作给的。这个区别决定了迁移路径：`ThreadLocal` 里的请求上下文（比如本仓 `TokenContext` 那种 `get()/put()/clear()` 三件套）想搬到 `ScopedValue`，前提是读取点都在同一个调用栈里，或者都在 scope 的 fork 里。扔进线程池异步执行的那种"上下文传递"，`ScopedValue` 帮不上，还是得靠任务包装手工搬——这一点第 18 篇讲线程池时会给出具体写法。

## 六、StructuredTaskScope：两个版本，两套 API

结构化并发的意思很朴素：子任务的生命周期不能超出创建它的代码块。代码块结束时，fork 出来的任务要么已经完成，要么已经被取消。这样"超时返回了但后台还在跑"这类泄漏在语言层面被堵住。

但它的 API 在 JDK 21 和 JDK 25 之间变过一次，跨版本复制代码直接编译不过。

JDK 21（JEP 453 预览）：

```java
try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
    Subtask<String> hotel  = scope.fork(() -> { Thread.sleep(300); return "hotel-ok"; });
    Subtask<String> flight = scope.fork(() -> {
        Thread.sleep(200);
        throw new IllegalStateException("flight sold out");
    });
    scope.join();
    scope.throwIfFailed();
    System.out.println(new Quote(hotel.get(), flight.get()));
}
```

输出：

```text
failed: java.util.concurrent.ExecutionException / java.lang.IllegalStateException: flight sold out
elapsed=256ms
```

两个细节：`fork` 的返回值声明成 `Future<String>` 会编译失败，21 上它返回 `Subtask<U>`（`javap` 能看到 `Subtask` 是 `Supplier` 的子接口）；`throwIfFailed()` 抛的是包了一层的 `ExecutionException`，原始异常在 cause 里。

JDK 25（JEP 505，**仍然是预览**）：

```java
try (var scope = StructuredTaskScope.open(Joiner.<String>awaitAllSuccessfulOrThrow())) {
    Subtask<String> a = scope.fork(() -> { Thread.sleep(100); return "A"; });
    Subtask<String> b = scope.fork(() -> "B");
    scope.join();
    System.out.println(a.get() + b.get());       // AB
}
```

不加 `--enable-preview` 时，编译器明确报 `StructuredTaskScope is a preview API and is disabled by default`——我特意试了一次。25 里 `StructuredTaskScope` 成了接口，`ShutdownOnFailure` / `ShutdownOnSuccess` 两个子类被删掉，换成 `open(Joiner)` 加一个 `join()` 返回合并结果；失败异常也从 `ExecutionException` 换成 `StructuredTaskScope.FailedException`。`javap` 对比很直白：21 的类还有 `joinUntil`、`throwIfFailed`、`handleComplete`；25 的接口只剩 `open` / `fork` / `join` / `isCancelled` / `close`。

还有一个 21 上的硬约束：**fork 了就必须 join，否则 close 抛异常**。我试过只 fork 不 join：

```text
close without join -> java.lang.IllegalStateException: Owner did not join after forking subtasks
```

这条约束的存在是有道理的——不 join 就 close 等于"我不知道子任务结果，但我要关掉它们"，那 fork 的意义就没了。带超时的版本用 `joinUntil(Instant)`，超时抛 `TimeoutException`，此时 scope 会被 shutdown、子任务被中断，异常路径和正常路径都会走到关闭，不需要手工清理。

我的建议是现在别把它当生产依赖。预览 API 每次 JDK 升级都可能改签名，而它解决的问题（超时后取消子任务、失败快速短路）用 `CompletableFuture` 加显式 `cancel` 也能做，只是啰嗦，第 18 篇会给一个 30 行的版本。等它转正再迁移，成本比每年跟一次 API 变更低。

## 七、落到 Tomcat、Spring Boot 和连接池

Spring Boot 3.2 起，JDK 21 上加一行配置：

```yaml
spring.threads.virtual.enabled: true
```

Tomcat / Jetty 的请求处理换成每个请求一条虚拟线程；`applicationTaskExecutor`（`@Async` 用的那个）、`taskScheduler`、Kafka / RabbitMQ 的监听容器也一起换。相关口径来自 Spring Boot 3.2 的发布说明，不是我的推测。

收益边界很清楚：IO 等待多的接口受益——原来是 200 条 Tomcat 线程硬顶，慢查询一多就排队；现在请求各等各的，线程数不再是并发上限。

代价是**所有"按线程数估算资源"的配置全部失效**：

- `server.tomcat.threads.max` 不再决定并发，它决定的是载体之外的容器内部行为；
- Actuator 里 executor 的 `active` 计数会掉到接近 0，因为线程几乎不阻塞在容器里了——看这个指标做扩容判断会失灵，该看的是请求延迟和队列深度；
- 日志里的 `%thread` 会输出 `VirtualThread[#1234]/runnable`，接 ELK 时按线程名做聚合的分析全废；异步 appender 的队列长度变成新的写入侧瓶颈；
- 按线程名/线程数做的限流、分片、缓存，全部要重写。

风险点按概率排：连接池没设上限（第一）、`synchronized` 里做 IO（JDK 21 上第二，JDK 24 之后降到很低）、驱动里的 native 调用（第三）、`ThreadLocal` 装大对象（第四）。

怎么验证切换生效了，也有个土办法：压测时抓一份线程转储（`jcmd <pid> Thread.dump_to_file -format=text`），如果请求处理线程全是 `ForkJoinPool-1-worker-N` 加上成百上千条 `VirtualThread[#...]`，说明开关生效了；如果还是一堆 `http-nio-8080-exec-N`，那是配置没加载或者打包成了 WAR 部署到外部 Tomcat——后者不吃这个属性，Spring Boot 官方文档里也写了这个限制。

连接池这条要单独说。虚拟线程不是"让数据库变快"，它只是让等待变便宜，数据库能承受的并发分毫未变。该有的是一道显式的闸门：

```java
// 数据库并发 32：虚拟线程随便开，进这 32 个位置之前一律等
private static final Semaphore DB_GATE = new Semaphore(32);

public <T> T query(Callable<T> sql) throws Exception {
    DB_GATE.acquire();
    try {
        return sql.call();
    } finally {
        DB_GATE.release();
    }
}
```

这套东西真正的意义是：把限流点从"线程池大小"这种隐式位置，挪到一个能写进配置、能被监控、能被压测验证的地方。不做这一步，切虚拟线程只是把队列从 Tomcat 内部挪到了连接池内部，症状从"线程池满"变成"获取连接超时"，总量一点没变。

切换前我会过一遍这张清单，按顺序，能答上来才动手：

| 检查项 | 为什么 | 怎么确认 |
| --- | --- | --- |
| 下游并发上限写在哪 | 线程数不再是闸门 | 连接池大小、信号量、限流配置逐个列出来 |
| 热路径有没有 `synchronized` 包 IO | JDK 21 会 pin | `-Djdk.tracePinnedThreads=full` 压一轮 |
| 有没有 native 阻塞调用 | JNI 仍会 pin | 驱动版本、加密库、`FileChannel` 老路径 |
| `ThreadLocal` 里放了什么 | 每条虚拟线程一份 | 全局搜 `ThreadLocal` 与 MDC 用法 |
| 监控指标还准不准 | `active` 计数会掉到 0 | 换成延迟 + 队列深度 |
| 日志聚合按什么分组 | `%thread` 内容变了 | 看 ELK 的聚合字段 |

六项里前两项答不上来，我建议先别切。它们不解决，切完只是把问题挪到更难观测的地方。

## 八、我的判断

虚拟线程值得上，但不是"打开开关"那种值得。真正吃到好处的是 IO 密集、并且已经能说清下游并发上限的服务；如果瓶颈在数据库或某个 RPC，虚拟线程只会让压测数字更好看，线上该超时还是超时，只是超时的位置换了一处。

这一篇的输出都来自本机 21.0.9 / 25.0.4，没有跨版本推测。超出实测范围的只有两处，我都标了：JNI pinning 在 JDK 25 的表现（没有构造 native 阻塞的例子，只能按 JEP 491 的适用范围说"它没被修"）；载体扩容（只在 200 / 240 两个量级上观察过，没看到增长，不排除更大压力下有别的行为）。

下一篇离开语言特性，回到每天都在写的模式：谁生产谁消费、队列该多长、限流选哪个算法、缓存怎么防击穿。这些模式本身不新，难的是参数和失效路径。

---

_JUC 系列 16｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
