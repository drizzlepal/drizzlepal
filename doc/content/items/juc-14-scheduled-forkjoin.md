# 定时与分治：调度器停摆的两种方式

> 标签：JUC、定时任务、ForkJoin

定时任务和分治任务看起来没什么关系，但它们的失败形态很像：都不报错，都让你以为还在正常工作。定时任务在第三次执行时抛了个异常，然后这个任务就再也没跑过，日志里一个字都没有；`parallelStream` 在某段代码里处理阻塞调用，把公共池占满，另一个跟它无关的接口开始变慢。

这篇讲两条线：`ScheduledThreadPoolExecutor` 怎么决定下一次触发时间、任务抛异常之后发生了什么；`ForkJoinPool` 的双端队列和工作窃取怎么运作、公共池为什么不能随便用。所有输出都是本机跑的（JDK 8u462 / 17.0.16 / 21.0.9，16 核）。

## 一、ScheduledThreadPoolExecutor 与普通池的三处差别

它继承 `ThreadPoolExecutor`，但有三处改动让参数的含义全变了：

| | 普通池 | Scheduled |
| --- | --- | --- |
| 队列 | 你传什么用什么 | 固定 `DelayedWorkQueue`，无界 |
| 任务 | `Runnable` / `Callable` | 包装成 `ScheduledFutureTask`，带 `time` / `period` / `heapIndex` |
| `maximumPoolSize` | 队列满时扩容 | **没有意义**，队列不会满 |

最后一条实测：`core=1`、`setMaximumPoolSize(4)`，同时排 4 个 100ms 后执行的延时任务：

```
跑 s
poolSize=1（max 设 4 也没用，DelayedWorkQueue 无界）
跑 s
跑 s
跑 s
```

线程数一直是 1。原因很直接：`DelayedWorkQueue` 没有容量上限，`offer` 永远成功，于是 `execute` 的第 2 道门永远通过，第 3 道门（看 `max`）根本走不到。所以配定时任务池只需要一个数——`corePoolSize`，它等于"最多同时有几个定时任务在跑"。`newScheduledThreadPool(n)` 里的 n 就是这个意思。

顺带说清它为什么不直接用 `DelayQueue`（那个类在 JDK 5 就有了，接口看着正好）。`DelayQueue` 把等待逻辑放在 `take()` 里，每次 `offer` 都要唤醒并重新竞争，`ScheduledThreadPoolExecutor` 需要的是"同一时刻只有一个线程在算下一次唤醒时间"，所以它自己写了一个堆：`ScheduledFutureTask` 带 `heapIndex` 字段，元素移动时同步更新下标，取消一个任务才能做到 `O(log n)` 地摘除；`DelayQueue` 的 `remove(Object)` 是线性扫描。队列里几千个任务的时候，这个差别会体现在"配置变更卡住两秒"上。

## 二、DelayedWorkQueue：堆、leader 和重新入堆

![DelayedWorkQueue 的结构](assets/juc-14-delayed-queue.svg)

队列是个按 `time` 排序的二叉堆，取任务就是取堆顶。等待的逻辑值得看清楚，因为它决定了"池子空着的时候线程在干什么"：

- 堆顶任务的 `time` 换算成 `delay`。
- 抢到 leader 身份的线程用 `awaitNanos(delay)` 带超时地等；其他线程 `await()` 无超时地等。
- leader 到点取走堆顶、重新 `siftDown`，然后 `signal` 一个 follower 去当新的 leader。

这是 leader-follower 的变体，目的只有一个：**同一时刻只有一个线程在做定时等待**，其余线程挂在条件队列上不占 CPU 也不做无谓的唤醒。如果所有线程都 `awaitNanos(同一个 delay)`，到点时会有 N 个线程同时醒来抢同一把锁，纯属浪费。

代价是同一个池里的任务会互相影响。`corePoolSize=1` 时，一个 700ms 的长任务会让同池里 200ms 周期的短任务从 `+100ms` 推到 `+710ms`：

```
[长任务] 开始 +4ms
[短任务] 开始 +710ms
[短任务] 开始 +711ms      ← 错过的触发点连在一起补
[短任务] 开始 +1412ms ×3
[长任务] 开始 +1412ms
```

所以"把不同的定时任务塞进一个池"是有代价的：池子小、任务重的时候，短周期任务会被长任务推着走。要么按任务性质分池（快任务一个池、慢任务一个池），要么把重活扔给业务线程池，定时器只负责"到点了提交一次"。

周期任务不是"再 schedule 一次"，是同一个 `ScheduledFutureTask` 对象改 `time` 之后重新进堆：

```java
// ScheduledFutureTask.run 里（简化）
public void run() {
    if (!canRunInCurrentRunState(periodic)) cancel(false);
    else if (!isPeriodic()) super.run();                        // 一次性：跑完就结束
    else if (super.runAndReset()) {                             // 周期：跑完还能再跑
        setNextRunTime();                                       // 算下一次的 time
        reExecutePeriodic(outerTask);                           // 重新入堆
    }
}
```

`runAndReset()` 返回 false 只有两种情况：这次执行抛了异常，或者执行期间被取消了。这时候不会再 `setNextRunTime`，任务从此消失。这就是下一节要讲的事。

## 三、fixedRate 与 fixedDelay：差别只有一行

两个方法的区别在 `setNextRunTime()` 里：

```java
if (period > 0) time += period;                      // fixedRate：上一次的「计划时间」+ period
else            time = triggerTime(-period);         // fixedDelay：现在 + delay
```

`fixedRate` 基于**计划时间**，`fixedDelay` 基于**结束时间**。一个 300ms 的任务，周期/间隔都设 100ms：

```
== fixedRate ==
  23ms 开始 → 337ms 结束
 338ms 开始 → 639ms 结束
 639ms 开始 → 939ms 结束
== fixedDelay ==
   2ms 开始 → 302ms 结束
 403ms 开始 → 704ms 结束
 804ms 开始 → 1105ms 结束
```

`fixedRate` 是背靠背：结束的下一毫秒就开始下一轮。`fixedDelay` 是每轮之间真的空 100ms。**`fixedRate` 不等于"每秒跑 10 次"，它等于"按 100ms 的节拍排队，跑不完就顺延"**。

顺延这件事有个容易忽略的后果：错过的触发点会被补跑，而且是连着的。把池子堵住 500ms 看看（同一个单线程池里塞一个 500ms 的阻塞任务）：

```
run #1 @+8ms     run #2 @+106ms    run #3 @+206ms
---- 塞一个 500ms 的阻塞任务 ----
run #4 @+759ms   run #5 @+759ms    run #6 @+759ms
run #7 @+760ms   run #8 @+760ms
run #9 @+806ms   run #10 @+906ms   ...
总执行次数=15，理想值≈14
```

阻塞期间错过了 5 个触发点（+306、406、506、606、706），恢复后 #4 到 #8 在同一毫秒里连续跑完，然后重新按 100ms 走。总次数没丢。所以 `fixedRate` 在"被长时间阻塞"之后会出现一个突刺，紧接着恢复节拍——如果你的任务里有"发一批数据"这种副作用，这个突刺就是重复发送的来源。

选型上：需要固定节拍（整点采样、按时间窗口聚合）用 `fixedRate`；需要"两次之间至少隔 N 秒"（比如调用有配额的第三方接口）用 `fixedDelay`。前者保证次数，后者保证间隔，两个都保证不了时长。

还有一个容易忽略的细节：`ScheduledFutureTask` 的 `time` 字段存的是 `System.nanoTime()` 的量级，`triggerTime()` 里换算的也是 `nanoTime() + delay`。所以改系统时钟（NTP 校时、手工 `date -s`）不会让已排好的任务提前或延后触发——它按的是单调时钟。反过来说，如果你的业务需要"每天凌晨 3 点"，这个能力它不提供：`nanoTime` 跟墙上时间没有固定关系，跨重启也不保留，这类需求只能靠 cron 表达式加一个定时检查（框架做的事），或者在任务里自己比较 `LocalDateTime`。

## 四、任务抛异常：调度静默停止

这是定时任务里最危险的一种行为。一个 200ms 周期的任务，第三次执行时抛异常：

```
   4ms run #1
 203ms run #2
 403ms run #3
1.2s 后累计执行次数 = 3
future.isDone()=true isCancelled()=false
future.get() 抛出 ExecutionException: java.lang.IllegalStateException: 模拟业务异常
线程池状态 isShutdown=false poolSize=1
```

三个细节：

1. **后续调度彻底停止**。到 1.2 秒为止本该再跑 3 次（+603、+803、+1003），一次都没有。
2. **池子毫发无伤**。`isShutdown=false`，`poolSize=1`，其他定时任务照常跑。所以从监控上看"线程池正常"，只有这个任务悄悄没了。
3. **没有日志**。异常被存进了 `ScheduledFuture` 的结果位，默认的 `UncaughtExceptionHandler` 不会被调用（线程是正常结束的，不是异常退出）。你不 `get()` 就永远看不到它。

同一个任务，只要把任务体包一层就正常了：

```
run #1  run #2  run #3 抛了但被捕获，调度继续  run #4  run #5  run #6
1s 后累计执行次数 = 6 future.isDone()=false
```

所以定时任务的写法应该是固定的：

```java
scheduler.scheduleAtFixedRate(() -> {
    try {
        doWork();
        lastSuccessAt.set(System.currentTimeMillis());   // 心跳：调度器活着、任务也活着
    } catch (Throwable t) {                              // Throwable 不是 Exception：Error 也会杀调度
        log.error("定时任务失败", t);
    }
}, 0, 200, TimeUnit.MILLISECONDS);
```

两点补充：`catch` 要抓 `Throwable`——某个依赖的 `NoClassDefFoundError` 这类 `Error` 同样会让 `runAndReset` 返回 false，只 catch `Exception` 会漏掉；心跳比 `future.isDone()` 好用，因为"任务卡住不返回"和"任务停了"是两种故障，前者 `isDone` 是 false，只有心跳时间戳能看出来。

一次性 `schedule()` 也一样，异常只在 `get()` 里出现，池子继续工作。区别是一次性任务本来就该结束，所以它不会给你"停止"的错觉。

## 五、取消之后，任务还留在堆里

`ScheduledFuture.cancel()` 只是把任务标记成已取消，**不会从堆里摘掉**：

```
取消前 queue=2
取消后 queue=2（默认 removeOnCancel=false）
开策略后再排一个 queue=3
取消后 queue=2
```

默认 `removeOnCancelPolicy=false` 是为了兼容老行为。这个设计在"偶尔取消几个任务"时无所谓，但如果是"配置变更就取消旧任务、建新任务"这种模式，堆里会积累大量已取消的 `ScheduledFutureTask`：内存涨、每次 `siftDown` 都要带着它们、`getQueue().size()` 也不可信。定时任务池的线程数少、队列又无界，这类泄漏能持续很久。

```java
scheduler.setRemoveOnCancelPolicy(true);   // 高频取消的场景应该打开
```

注意它是池级别的设置，不是任务级别的，建池时就该定。

## 六、shutdown 之后，谁还活着

关池的语义在 `ScheduledThreadPoolExecutor` 上比普通池多两个开关，默认值决定了一次"优雅关闭"到底做了什么。实测：排一个 300ms 后执行的一次性任务，再排一个 100ms 周期的任务，150ms 时 `shutdown()`：

```
shutdown() 后：一次性延时任务执行=1，周期任务执行=1（shutdown 前已经跑过 1 次）
池已终止=true
```

也就是说：**队列里已经排好的延时任务照常执行**（`executeExistingDelayedTasksAfterShutdownPolicy` 默认 true），而**周期任务立刻停止**（`continueExistingPeriodicTasksAfterShutdownPolicy` 默认 false）。把后者打开：

```
打开 continueExistingPeriodicTasks 后：周期任务执行=6，池已终止=false
```

周期任务继续跑，池子也就永远不会终止——`awaitTermination` 会一直等下去，直到你 `shutdownNow()`。这两个开关的组合直接影响"发布时能不能干净退出"：如果服务里有一个每秒跑一次的任务，而你在关闭钩子里只调 `shutdown()`，那它会在第一次检查之后停下，正在跑的那次跑完就结束，这是对的；反过来如果你为了"跑完最后一批"打开了 continue 开关，就得自己安排一个 `shutdownNow()` 兜底。

## 七、ForkJoinPool：双端队列和工作窃取

![工作窃取](assets/juc-14-work-stealing.svg)

`ForkJoinPool` 和普通池最大的区别是**每个 worker 有自己的双端队列**，而不是共享一个阻塞队列。`fork()` 把子任务压到自己队列的头部，`join()` 先看自己队列里有没有，没有就去别的 worker 的队尾偷。

压头、偷尾，这个不对称是有讲究的：自己取走头部（LIFO），拿到的是刚刚 fork 出来的子任务，数据大概率还在 CPU 缓存里；别人从尾部偷（FIFO），拿到的是最老的、最不可能被原主人马上需要的任务，冲突最小。

`RecursiveTask` 的写法固定：

```java
static final class SumTask extends RecursiveTask<Long> {
    final int[] a; final int lo, hi; final int threshold;

    @Override protected Long compute() {
        if (hi - lo <= threshold) {
            long s = 0;
            for (int i = lo; i < hi; i++) s += a[i];
            return s;
        }
        int mid = (lo + hi) >>> 1;
        SumTask l = new SumTask(a, lo, mid, threshold);
        SumTask r = new SumTask(a, mid, hi, threshold);
        l.fork();                // 压进自己的队列
        long rv = r.compute();   // 右半就地算，不产生调度
        long lv = l.join();      // 左半没算完就帮着算，实在没活才阻塞
        return lv + rv;
    }
}
```

一行 `l.fork()` 加一行 `r.compute()` 而不是两次 `fork()` 再两次 `join()`，是这类代码的标准形状：少一次调度、少一次可能的阻塞。实测 400 万个元素的求和，`parallelism=4` 的池子里结果正确。

`threshold` 是唯一需要调的参数，它决定"切到多小就不再切"。太小，调度开销盖过计算收益；太大，并行度上不去。判据是单次计算的耗时和一次窃取调度的开销之比——没有通用数字，只能压测。经验上让它切到"每个子任务几微秒到几十微秒"比较稳。

异常处理上它比 `Future` 直接：

```
class=java.lang.IllegalStateException message=java.lang.IllegalStateException: compute 里炸了 cause=java.lang.IllegalStateException
```

`invoke()` 直接把异常抛给调用方，不包 `ExecutionException`，但 `message` 被拼成了原始异常的 `toString()`，`getCause()` 也指向它。写日志时打 `getCause()`，别只打 `getMessage()`，否则会看到两遍类名。

最后说清楚它不适合什么。`ForkJoinPool` 的 worker 数量是固定的（`parallelism`），一个 worker 阻塞在 IO 上，整个池的有效并行度就少一个——它没有普通线程池那种"忙就扩容"的机制。池里确实提供了一个补丁：`ForkJoinPool.managedBlock(ManagedBlocker)`，它告诉池子"我要阻塞了"，池子会在阻塞期间临时补一个线程，阻塞结束再退掉。代价是每用一次就多一次线程创建，而且必须把阻塞调用包进 `ManagedBlocker` 的两个方法里（`block()` 和 `isReleasable()`），代码立刻变丑。所以结论还是那句：**分治用 ForkJoin，阻塞用普通池**，别在 `compute()` 里调 RPC。

## 八、parallelStream 和公共池

`parallelStream()` 用的是 `ForkJoinPool.commonPool()`，而公共池的并行度是**核数减一**：

```
核数=16 公共池 parallelism=15
```

减掉的那个核留给调用线程——提交任务的线程也会参与计算。这一点很容易被忽略：一个 16 核机器上，`IntStream.range(0,16).parallel()` 能一次性跑完 16 个任务，不是因为并行度是 16，是因为 15 个 worker 加一个调用者。

阻塞型任务在公共池里就是排队。每个任务睡 300ms：

| 任务数 | 实测墙钟 |
| --- | --- |
| 8 | 315ms |
| 32 | 604ms |
| 64 | 1201ms |

32 个要两波（604ms ≈ 2×300），64 个要四波。同样 16 个任务放到 `parallelism=4` 的独立池里，1206ms——四波，和预期一致。

公共池的问题是它是**进程级共享**的。你的服务里任何一处 `parallelStream()`、任何一处 `CompletableFuture` 的默认 `Async`，用的都是这一个池。一段代码在里面阻塞，影响的不只是它自己，是所有用公共池的地方。库代码里写 `parallelStream()` 尤其危险：调用方完全不知道自己的池被谁占了。

要隔离只有一条路——自己建池，在里面跑：

```java
ForkJoinPool isolated = new ForkJoinPool(16);
List<Integer> result = isolated.submit(() ->
        IntStream.range(0, 64).parallel().map(i -> blockingCall(i)).boxed()
                 .collect(Collectors.toList())).get();
isolated.shutdown();
```

`submit` 里跑的那段 `parallelStream` 会用 `isolated` 而不是公共池（当前线程在某个 ForkJoinPool 里时，`parallel()` 沿用这个池）。

另外两个坑跟并行度无关：一是并行流里抛异常，异常类型会原样抛出来（实测 `IllegalStateException`，`getCause()` 也指向它），但"哪一个元素导致的"信息丢了；二是 `findFirst()`、`limit()` 这类依赖顺序的操作在并行下要么退化、要么语义变化，`forEach` 的顺序也不保证。流式代码写成"不依赖顺序"的样子，才能安全地加 `parallel()`。

## 九、什么时候用哪个

| 场景 | 用什么 | 理由 |
| --- | --- | --- |
| 周期性任务（对账、清理） | `ScheduledThreadPoolExecutor` | 任务体必须全包 `try/catch`，配心跳 |
| 需要 cron 语义（每天 3 点） | 调度框架（Quartz / Spring `@Scheduled` + 分布式锁） | 单机 `Scheduled` 不处理"多实例只跑一次" |
| 纯 CPU 的分治计算 | `ForkJoinPool` / 并行流 | 有窃取，负载不均时比固定池好 |
| 阻塞型并发（IO、RPC） | 固定线程池 + `CompletableFuture` | 公共池会被阻塞任务吃光 |
| 需要"最多等 N 秒" | `CompletableFuture` + 超时 | 第 15 篇 |

`java.util.Timer` 不在这张表里：它一个线程跑所有任务，一个任务抛异常整个 Timer 死掉，而且基于绝对时间，改系统时钟会影响触发。JDK 5 之后没有理由再用它。

还有一条不属于 API 的约束：单机的 `ScheduledThreadPoolExecutor` 不知道有几个副本。服务部署三份，同一个对账任务就在三台机器上各跑一遍；加上重试和滚动发布，实际执行次数还会更多。要"只跑一次"，得在任务里自己抢锁（Redis / 数据库行锁 / 选主），或者交给 Quartz 的集群模式。这件事和线程池参数无关，但它是"定时任务重复执行"最常见的根因——排查时先看副本数，再看调度器。

回到开头那两种失败：定时任务的停摆靠"任务体包住异常 + 心跳"防，公共池的争抢靠"自己建池"防。两者都不是配置问题，是代码结构问题——所以不能指望调参数解决。

---

_JUC 系列 14｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
