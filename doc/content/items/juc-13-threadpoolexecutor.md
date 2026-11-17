# ThreadPoolExecutor：七个参数、四道门和一条回收路径

> 标签：JUC、线程池、容量估算

一个很常见的配置长这样：`core=4, max=32`，队列用的是 `LinkedBlockingQueue`。跑起来会看到一个奇怪的现象——32 个线程只出现 4 个，队列一路涨到两万多，最后 OOM。看日志的人通常判断"池子没扩容"，真实原因是队列没满，`maximumPoolSize` 从头到尾没被问到过。

这个行为写在 `execute()` 的十几行里，但只看 API 文档看不出来。这篇按代码路径讲：任务进来之后经过哪几道判断、一个 `int` 怎么同时装下状态和线程数、线程空闲之后靠什么退出、线程数到底该怎么估。代码都在本机跑过（JDK 8u462 / 17.0.16 / 21.0.9），结论跨这三个版本一致，有差异的地方单独标出来。

## 一、七个参数分别在什么时候被读到

七个参数不是同一层的东西。有的每次提交都读，有的只在特定分支读，有的根本不参与决策：

| 参数 | 什么时候被读 | 读它的人 |
| --- | --- | --- |
| `corePoolSize` | 每次 `execute()` 第一道判断 | `execute` |
| `workQueue` | 第二道判断，`offer` 成功就结束 | `execute` |
| `maximumPoolSize` | 只有 `offer` 失败才读 | `execute` |
| `keepAliveTime` | 线程空闲取任务时 | `getTask` 里的 `poll` |
| `threadFactory` | 每建一个线程 | `addWorker` |
| `handler` | 四道判断全失败 | `reject` |
| `unit` | 换算 `keepAliveTime` | `getTask` |

记住这个顺序就够了：**队列是第 2 道门，`max` 是队列满之后的备胎**。所以"调大 `max` 没用"这句话，八成是因为队列没有界。

## 二、四道门

![execute 的四道门](assets/juc-13-submit-path.svg)

`core=2, max=4, queue=2` 的池子，提交 8 个会阻塞的任务，每次提交后读一次状态：

```
提交 #1 后: pool=2 active=1 queue=0 rejected=0
提交 #2 后: pool=2 active=2 queue=0 rejected=0
提交 #3 后: pool=2 active=2 queue=1 rejected=0
提交 #4 后: pool=2 active=2 queue=2 rejected=0
提交 #5 后: pool=3 active=3 queue=2 rejected=0     ← 队列满了，才开始建非核心线程
提交 #6 后: pool=4 active=4 queue=2 rejected=0
提交 #7 后: pool=4 active=4 queue=2 rejected=1
提交 #8 后: pool=4 active=4 queue=2 rejected=2
```

第 3、4 个任务进队列，第 5、6 个才建线程。这是很多人第一次看到会觉得"反直觉"的地方：**池子宁可排队也不先扩线程**。设计意图是省线程——创建线程要分配栈（默认 1MB 保留）、要跟内核打交道，能复用就不新建。代价是：如果你的队列很长，扩容永远轮不上。

同一个池子换成 `LinkedBlockingQueue`，`max` 立刻变成装饰：

```
8 个任务: poolSize=2 queue=6（max=8 完全没参与）
```

`newFixedThreadPool(n)` 就是 `core=max=n` 加无界队列，所以它连"装饰"都算不上，`max` 等于 `core`，队列永远不满。

队列的选择决定了整条路径的形状，四种常用队列不是随便挑的：

| 队列 | 容量 | 对提交路径的影响 |
| --- | --- | --- |
| `ArrayBlockingQueue(n)` | 固定 | 满了就走第 3 道门，`max` 真正生效 |
| `LinkedBlockingQueue()` | `Integer.MAX_VALUE` | 永远入队成功，`max` 与 `keepAlive` 失效 |
| `LinkedBlockingQueue(n)` | 固定 | 与 `ArrayBlockingQueue` 等价，只是锁分两把 |
| `SynchronousQueue()` | 0 | 不存任务，`offer` 只有在有线程正等着接活时才成功 |
| `PriorityBlockingQueue()` | 无界 | 按优先级出队，无界，且**不保证同优先级 FIFO** |

`SynchronousQueue` 是最容易被误读的一个。它容量为 0，`offer` 等于"把任务直接递给正在等活的线程"，没有线程等就立刻失败。所以 `newCachedThreadPool`（`max=Integer.MAX_VALUE`）里每个提交几乎都会落到第 3 道门去建线程——这就是它"来多少建多少"的机制来源。反过来说，把 `SynchronousQueue` 配一个有限的 `max`，你会得到一个"任务要么立刻被接走、要么立刻被拒绝"的池子，延迟可控但没有缓冲，适合"拒绝比排队更好"的场景。

## 三、ctl：一个 int 装两样东西

`ThreadPoolExecutor` 没有用两个字段存"运行状态"和"线程数"，而是打包进一个 `AtomicInteger`：

```java
private static final int COUNT_BITS = Integer.SIZE - 3;          // 29
private static final int CAPACITY   = (1 << COUNT_BITS) - 1;     // 536870911

private static int runStateOf(int c)     { return c & ~CAPACITY; }        // 高 3 位
private static int workerCountOf(int c)  { return c & CAPACITY; }         // 低 29 位
private static int ctlOf(int rs, int wc) { return rs | wc; }
```

用反射把 `ctl` 读出来看（JDK 17 上要加 `--add-opens java.base/java.util.concurrent=ALL-UNNAMED`，JDK 8 不用）：

```
刚创建        ctl=0xE0000000  runState=RUNNING(-1)  workerCount=0
prestart 后   ctl=0xE0000003  runState=RUNNING(-1)  workerCount=3
3 个任务在跑   ctl=0xE0000003  runState=RUNNING(-1)  workerCount=3
shutdown()    ctl=0x00000003  runState=SHUTDOWN(0)  workerCount=3
terminated    ctl=0x60000000  runState=TERMINATED(3) workerCount=0
```

`0xE0000000` 的高 3 位是 `111`，按有符号读就是 `RUNNING`（值 -1）；低 29 位 `3` 是线程数。`shutdown()` 之后高 3 位清零，低位的 3 个线程还在跑——这就是"状态是 SHUTDOWN、线程数还是 3"的形态。

为什么不拆成两个字段：`execute` 的核心操作是"读 ctl → 判断能不能加线程 → CAS 加一"，一次 CAS 同时保证状态和计数不被别的线程插进来。拆开就要两把锁，或者引入两个变量之间的一致性问题（状态已转 SHUTDOWN，线程数还按 RUNNING 加了一）。代价也很实在：线程数上限是 `2^29-1` 而不是 `Integer.MAX_VALUE`，并且状态位只有 3 位，想加第六个状态就得改二进制格式。

五个状态的迁移顺序是 `RUNNING → SHUTDOWN → STOP → TIDYING → TERMINATED`，`shutdownNow()` 从 RUNNING 直接跳 STOP，跳过的 SHUTDOWN 表示"队列里的任务不要了"。

## 四、Worker 与 getTask：线程什么时候走

![Worker 的一生](assets/juc-13-worker-lifecycle.svg)

`Worker` 继承 `AbstractQueuedSynchronizer`，是一把**不可重入**的独占锁。不可重入不是为了防递归，是为了让"空闲判定"成立：`interruptIdleWorkers` 用 `tryLock()` 判断一个 worker 现在有没有在跑任务，锁能拿到就说明它正挂在队列上等活，可以安全中断；拿不到就跳过。如果锁可重入，`state` 变成计数，就说不清"到底是空闲还是在任务里嵌套了一层"。

`runWorker` 的主循环只有一句判断：

```java
while (task != null || (task = getTask()) != null) {
    w.lock();
    try {
        beforeExecute(wt, task);
        try {
            task.run();
            afterExecute(task, null);
        } catch (Throwable ex) {
            afterExecute(task, ex);     // 抛异常也要给钩子一次机会
            throw ex;                   // 抛出去 → completedAbruptly = true
        }
    } finally {
        task = null;
        w.unlock();
    }
}
```

线程去留全在 `getTask()` 里。它先算一个 `timed`，再据此决定怎么阻塞，出口有四个：取到任务、队列空且状态已到 STOP、`poll` 超时、被中断。

```java
boolean timed = allowCoreThreadTimeOut || wc > corePoolSize;
Runnable r = timed ? workQueue.poll(keepAliveTime, NANOSECONDS)   // 超时返回 null
                   : workQueue.take();                            // 一直等
if (r != null) return r;
if (timed && ...) { /* 减 workerCount，返回 null → 线程退出 */ }
```

两个实测，把这段代码的两种形态都看到了：

```
== allowCoreThreadTimeOut(true)，keepAlive=600ms ==
预热后 pool=2
空闲 300ms  pool=2
空闲 1200ms pool=0  (核心线程也已退出)
新任务跑在 k-3 / k-4          ← 线程名继续递增，说明是新建的

== 默认配置，core=max=1，keepAlive=100ms ==
默认池空闲 800ms 后 pool=1 (keepAlive=100ms 也不退出)
```

第二段是关键：`keepAliveTime` 对核心线程默认无效，因为核心线程走的是 `take()` 而不是 `poll()`。想让核心线程也回收，必须显式 `allowCoreThreadTimeOut(true)`。这在"白天高峰、夜里没人"的服务里很有用，但要注意它会和"池子预热"互相抵消——预热出来的线程照样会被回收。

`processWorkerExit` 里还有一件事：如果线程是**异常退出**（`completedAbruptly`），会补一个新线程。所以任务抛异常不会让池子少线程，只会让这次任务静默失败——异常被 `runWorker` 捕获后抛给 `UncaughtExceptionHandler`，如果你没设，就只打印到 stderr。这是"任务丢了但没人知道"的常见来源。

`execute` 和 `submit` 在这一点上完全不同，实测：

```
== execute：异常交给 UncaughtExceptionHandler ==
  [uncaught] e -> java.lang.IllegalStateException: execute 里的异常

== submit：异常被 FutureTask 吞进结果里 ==
  stderr 上没有栈，只有 get 时才看得到：
  get() -> ExecutionException, cause=java.lang.IllegalStateException: submit 里的异常
  池还活着，poolSize=1
```

`submit` 把任务包进 `FutureTask`，`run` 里的异常被存进结果位，线程本身是正常结束的，所以没有任何日志。如果提交了却没人 `get()`，这个失败就彻底消失了——这比拒绝策略丢任务更难查，因为连拒绝计数都没有。

关闭语义顺带验一下：

```
shutdown()     [排队任务被执行] ×2        池已终止=true
shutdownNow()  返回未执行任务数=2         池已终止=true
```

`shutdown()` 把状态转成 SHUTDOWN，队列里的任务照跑；它是 `void`，没有返回值，想知道"排队的活干完了没有"只能 `awaitTermination`。`shutdownNow()` 转 STOP 并 `interrupt` 所有 worker，队列里没开始的以 `List<Runnable>` 返回。生产里想"不丢已接收的请求"，用前者加一个 `awaitTermination` 超时；后者适合"立刻放掉"的场景。

## 五、四种拒绝策略

`core=max=1, queue=1`，先占住线程、再塞满队列，然后提交第三个任务：

| 策略 | 现象 | 谁承担代价 |
| --- | --- | --- |
| `AbortPolicy`（默认） | 抛 `RejectedExecutionException`，队列里还是原来那个 | 调用方必须处理，不处理就丢任务 |
| `CallerRunsPolicy` | 在**提交任务的线程**里跑（实测打印 `main`） | 调用方被拖慢，形成天然背压 |
| `DiscardPolicy` | 静默丢弃，什么都不发生 | 谁都不知道 |
| `DiscardOldestPolicy` | 丢**队头**（最早排队的），新任务入队 | 老任务莫名消失 |

`DiscardOldestPolicy` 丢的是谁，实测最直观：提交 A（占线程）、B、C（队列满），再提交 D，结果执行的是 A、C、D，B 没了。

`CallerRunsPolicy` 是我在"不能丢任务、又能接受变慢"的场景里唯一会选的默认策略，但它有个前提：调用方线程不能是池子自己的线程，否则等于在自己身上套娃。Web 请求线程跑它没问题，Netty 的 EventLoop 跑它就有风险——第 03 篇说过，那根线程上还挂着几百个连接。

还有一个反模式值得单独点出来：在调用处 `catch (RejectedExecutionException e) { log.warn(...) }` 然后继续。这等于把默认的快速失败改成了静默丢弃，而且丢在了业务代码里，监控看不到。要么让它抛出去，要么换成一个会记数的 handler，不要用日志代替处理。

生产里更常见的是自定义：记指标 + 有选择地降级。

```java
RejectedExecutionHandler counted = (r, pool) -> {
    rejectCounter.increment();                       // 先记数，别让它悄悄发生
    if (!pool.isShutdown()) {
        throw new RejectedExecutionException("pool saturated, queue=" + pool.getQueue().size());
    }
};
```

## 六、线程数怎么估：公式、试算、以及实测为什么会打脸

先说公式怎么来的，别背结论。

设单个任务占用 CPU 的时间是 `C`，等待（IO、锁、下游响应）是 `W`。一根线程在一个任务周期里真正用 CPU 的比例是 `C / (C + W)`。要把 `n` 个核喂满，需要的并发任务数是：

```
N = n × (C + W) / C = n × (1 + W/C)
```

这是 Little's Law 的一个特例（并发数 = 吞吐 × 驻留时间），成立条件是：任务同质、稳态、等待期间不占 CPU、下游扛得住这么多并发。任何一条不成立，公式给的就只是**上界**，不是答案。

试算一次。本机 16 核，构造一个"计算 2ms + 等待 8ms"的任务，公式给出：

```
N = 16 × (1 + 8/2) = 80
```

然后按 1、2、4、8、16、32、64 个线程各跑 64 个任务（预热过一轮，线程预先建好，建线程的时间不算进去）：

| 线程数 | 实测墙钟 | 理论 64×10/N |
| --- | --- | --- |
| 1 | 652ms | 640ms |
| 2 | 325ms | 320ms |
| 4 | 163ms | 160ms |
| 8 | 82ms | 80ms |
| 16 | 43ms | 40ms |
| 32 | 25ms | 20ms |
| 64 | 21ms | 10ms |

到 64 个线程时，64 个任务同时在场，墙钟 21ms 已经贴着这台机器当时的实际下限——理论值 10ms，而机器上还有别的负载在抢 CPU。公式说的 80 在这组实验里根本用不上：任务总数只有 64。**公式给的是"要多少并发才喂满 CPU"，而真正的并发上限由任务总量、内存（每线程栈）和下游容量决定。**

纯 CPU 任务的对照更清楚：

| 线程数 | 1 | 4 | 8 | 16 | 32 |
| --- | --- | --- | --- | --- | --- |
| 墙钟 | 130ms | 32ms | 16ms | 10ms | 12ms |

超过核数之后不再变快，16 → 32 还退了一点（上下文切换和缓存失效）。这条曲线是"CPU 密集任务不要超过核数"的全部依据，不需要额外解释。

还有两个必须写在报告里的前提：这台机器当时 `loadavg` 是 5.14，不是空载；WSL 的 vCPU 也不是独占物理核。所以上面的绝对值只能看趋势，换台机器数字会变，方法不变。

**验证方法**（比公式重要）：

1. 先量 `C` 和 `W`。加一段埋点，在任务里记 `System.nanoTime()`，把 CPU 段和等待段分开统计，取 P50，不要取平均。
2. 按公式算一个起点，然后做梯度压测：线程数取 `N/2`、`N`、`2N`，固定输入速率，看四个量——CPU 利用率、队列长度、P99、下游错误率。
3. 判据不是"哪个最快"，是"哪个在输入翻倍时还能撑住"。队列开始单调上涨，说明瓶颈已经不在线程数上，加线程只会把压力推给下游。
4. 把结论写成配置注释：这个数字是哪次压测、什么数据量、什么下游状态下定的。半年后有人要改，得知道原来在防什么。

顺便说一句"最佳线程数 = N×2+1"这类说法：它只在"等待时间和计算时间大致相等、且任务数足够多"时才接近公式，被当成通则传播之后就没有意义了。

线程数之外还有一个数要一起定：队列长度。它的依据不是"内存放得下多少"，而是"最多让调用方等多久"。用 Little's Law 反推：

```
队列长度 ≈ 吞吐(个/秒) × 可容忍排队时间(秒)
```

一个每秒处理 200 个任务、单任务 50ms、允许最长排队 2 秒的服务，队列大约 `200 × 2 = 400`。超过这个长度，任务即使排上了也早就过了调用方的超时，跑完也是白跑——先占内存、再占线程、最后返回一个没人要的结果。这个数写进配置注释，比写"队列 1000"有用得多。

## 七、为什么不用 Executors 的快捷方法

| 方法 | 实际配置 | 问题 |
| --- | --- | --- |
| `newFixedThreadPool(n)` | `core=max=n`，`LinkedBlockingQueue` | 队列无界，`max` 无效，积压到 OOM |
| `newSingleThreadExecutor()` | 同上，1 个线程 | 无界队列 + 单点，慢任务把后面全堵住 |
| `newCachedThreadPool()` | `core=0, max=Integer.MAX_VALUE`，`SynchronousQueue` | 来多少建多少 |
| `newScheduledThreadPool(n)` | `DelayedWorkQueue` | 无界，`max` 无效（第 14 篇） |

`newCachedThreadPool` 的"来多少建多少"不是修辞：

```
提交 100 个阻塞任务后 poolSize=100
```

100 个并发请求就是 100 个线程、100MB 栈空间（`-Xss` 默认 1MB，这里是保留量不是常驻内存），还没算上下文切换。它适合"任务短、突发、彼此独立"的场景，一旦任务里有阻塞调用，它就是个放大器。

显式构造要写七行，但每一行都是一个决定：

```java
ThreadPoolExecutor pool = new ThreadPoolExecutor(
        8, 16,                                   // core / max
        60, TimeUnit.SECONDS,                    // 非核心线程空闲回收
        new ArrayBlockingQueue<>(200),            // 有界：让 max 有意义，让拒绝可观测
        r -> new Thread(r, "export-" + SEQ.getAndIncrement()),   // 线程名要能搜到
        new ThreadPoolExecutor.CallerRunsPolicy());
```

线程名这件事看起来小，排查时价值最大：`jstack` 里一堆 `pool-3-thread-7` 和一堆 `export-3` 是完全不同的可读性。

## 八、监控与动态调参

能拿到的量不多，但够用：

| 量 | 方法 | 注意 |
| --- | --- | --- |
| 活跃线程数 | `getActiveCount()` | 遍历 workers 统计加锁数，是近似值 |
| 池内线程数 | `getPoolSize()` | 包含空闲线程 |
| 队列长度 | `getQueue().size()` | 有界队列才有意义 |
| 历史峰值 | `getLargestPoolSize()` | 判断"`max` 是否真的被用过" |
| 已完成任务数 | `getCompletedTaskCount()` | 差分算吞吐 |
| 拒绝次数 | 自定义 handler 计数 | 默认策略不计数，必须自己加 |

`getLargestPoolSize()` 特别值得看：如果它一直等于 `core`，说明 `max` 从来没生效，你的扩容配置是无效配置。

采集代码不需要额外依赖，Micrometer 的 `Gauge` 直接读：

```java
Gauge.builder("executor.active", pool, ThreadPoolExecutor::getActiveCount).register(registry);
Gauge.builder("executor.queued", pool, p -> p.getQueue().size()).register(registry);
Gauge.builder("executor.pool.size", pool, ThreadPoolExecutor::getPoolSize).register(registry);
Counter.builder("executor.rejected").register(registry);   // 在自定义 handler 里 +1
```

四个量要一起看，单独看任何一个都会误判：队列涨但活跃数已到 `max`，是容量不够；队列涨、活跃数只有 `core`，是队列太长把扩容挡住了；队列短、拒绝数在涨，是 `max` 太小或者下游太慢；活跃数满、队列短、拒绝多，说明拒绝策略正在替你兜底，这时候先看下游延迟，不是先加线程。

动态调参只有两个方法能动：`setCorePoolSize` 和 `setMaximumPoolSize`。调大立即生效（队列里有任务就会建线程），调小不会打断正在跑的任务，只影响下一次 `getTask` 的判断。队列容量改不了——`ArrayBlockingQueue` 的容量是 final 的，要换容量只能重建池子，而重建意味着要处理在途任务。所以队列容量应该在上线前定好，并且和拒绝策略一起想清楚。

`setKeepAliveTime` 也在，但它只对非核心线程（或开了 `allowCoreThreadTimeOut` 的池子）有意义，改完不会立刻回收已有线程。

收个尾：线程池的七个参数里，`workQueue` 决定了另外六个的行为边界。先定队列（有没有界、多长），再定拒绝策略（满了怎么办），最后才是 core/max 的数字。反过来做，就会出现开头那个场景——配了 32，实际跑 4。

---

_JUC 系列 13｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
