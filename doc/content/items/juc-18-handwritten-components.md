# 四个轮子：线程池、AQS 锁、阻塞队列与异步编排

> 标签：JUC、AQS、线程池

读源码和自己写一遍是两件事。读 `ThreadPoolExecutor` 时我能说出"ctl 高 3 位是状态、低 29 位是线程数"，写完一个带指标的池子之后才明白，真正会写错的地方是**拒绝策略在构造期拿不到自己的字段**、**`submit` 包了 `execute` 之后异常计数就废了**这种细节。

这一篇是四个组件的实现记录：带命名/指标/上下文搬运的线程池、基于 AQS 的可重入锁与共享锁、简易有界阻塞队列、异步编排小框架。代码在 8u462 上编译通过（`javac -encoding UTF-8`），输出是实跑结果，不是设计文档里的示意值。

写之前先划一条线：这四个东西在生产里都不该自己写——JDK 的 `ThreadPoolExecutor`、`ReentrantLock`、`ArrayBlockingQueue`、`CompletableFuture` 都比我写的稳。手写的价值在于把"哪一行会出错"从知识变成直觉，顺带在需要定制的时候知道该往哪儿下手：加指标、换队列、改拒绝策略、把上下文搬过线程边界。

![四个组件与它们脚下依赖的东西](assets/juc-18-components.svg)

## 零、先别用 Executors 的三个工厂

`Executors` 的三个常用工厂方法都有同一个毛病：把"容量"这个决策藏起来了。

```java
Executors.newFixedThreadPool(8);      // 队列是 LinkedBlockingQueue，默认容量 Integer.MAX_VALUE
Executors.newSingleThreadExecutor();  // 同上，一条线程 + 无界队列
Executors.newCachedThreadPool();      // 队列是 SynchronousQueue，线程数上限 Integer.MAX_VALUE
```

前两个的问题是无界队列：任务堆积时 `maximumPoolSize` 用不上、拒绝策略永不触发，最后的表现是内存涨到 OOM 或者延迟涨到超时——两者都比"当场拒绝"难查。第三个的问题是无界线程：来多少任务开多少线程，峰值直接把机器打满。

`newScheduledThreadPool` 和 `newWorkStealingPool` 也有各自的边界（前者队列是 `DelayedWorkQueue`，后者并行度固定），但至少不会在容量上骗你。所以自己 new 一个 `ThreadPoolExecutor` 并显式写清 core/max/queue/拒绝策略，不是"造轮子"，是把决策摆到明面上。下面这个池子就是在这个基础上加三样东西：命名、指标、上下文搬运。

## 一、线程池：命名、指标、任务包装

### 命名

`jstack` 里看到 `pool-3-thread-7` 的时候，你只知道它是第 7 条线程，不知道它是谁的。命名是成本最低的可观测性投入：

```java
static final class NamedFactory implements ThreadFactory {
    private final String prefix;
    private final AtomicInteger seq = new AtomicInteger();
    private final ThreadGroup group = Thread.currentThread().getThreadGroup();

    NamedFactory(String prefix) { this.prefix = prefix; }

    @Override
    public Thread newThread(Runnable r) {
        Thread t = new Thread(group, r, prefix + "-" + seq.incrementAndGet());
        t.setDaemon(false);
        return t;
    }
}
```

`ThreadGroup` 显式传当前线程的组，是为了让 `jstack` 的分组和创建方一致；不传会挂到 system group 下，线程转储里排在最底部。

### 任务包装

指标不能只统计"跑了多少个"，要能回答三个问题：排了多久、跑了多久、拒了多少。排队时长只有提交方知道，所以必须在 `execute` 里打时间戳：

```java
@Override
public void execute(final Runnable task) {
    submitted.increment();
    final String traceId = TraceContext.get();          // 提交线程的上下文
    final long submitAt = System.nanoTime();
    super.execute(new Runnable() {
        @Override
        public void run() {
            long start = System.nanoTime();
            queueWaitNanos.add(start - submitAt);       // 排队时长 = 开始跑 - 提交
            if (traceId != null) {
                TraceContext.set(traceId);              // 装回执行线程
            }
            try {
                task.run();
                completed.increment();
            } catch (Throwable t) {
                failed.increment();
                throw t;
            } finally {
                execNanos.add(System.nanoTime() - start);
                TraceContext.clear();                   // 线程复用，必须收尾
            }
        }
    });
}
```

这段代码里有两个必须知道的副作用。

**第一，`submit` 也会走 `execute`。** `AbstractExecutorService.submit` 内部把任务包成 `FutureTask` 再调 `execute`，所以你包的那一层外面还有一层。结果是：任务抛异常时，`FutureTask.run` 自己捕获并记在 `outcome` 里，不会往外抛，我的 `failed` 计数器**永远为 0**。实测：

```text
caller sees: ExecutionException cause=java.lang.IllegalStateException: boom
[sub] pool=1 active=0 queue=0 submitted=1 completed=1 failed=0 rejected=0 avgWait=1.07ms avgExec=0.11ms
```

任务确实抛了异常，调用方也拿到了 `ExecutionException`，但池子的 `failed=0 completed=1`。要修的话得判断任务是不是 `FutureTask` 并单独 `get()` 一次，或者干脆在包装层不吞异常、由业务侧统一上报。

**第二，拒绝计数不能在构造期初始化。** 拒绝策略是在 `super(...)` 里传进去的，那时候 `this` 还没构造完，访问 `rejected` 字段拿到的是 null。所以只能先传一个占位 handler，构造完再 `setRejectedExecutionHandler` 换成能访问字段的那个。这不是优雅的写法，是 Java 构造顺序逼出来的。

还有一件这个池子没做、但上线前必须做的事：关闭。`shutdown()` 之后队列里的任务还会跑完，`shutdownNow()` 会把它们取出来丢掉。Spring 容器关闭时会对 `ExecutorService` 类型的 bean 调推断出来的 `shutdown()`，但它不等在途任务结束——`awaitTermination` 的等待要自己加，否则进程退出时正在写库的那批任务会被硬砍。这个逻辑我在第 17 篇的"两阶段终止"里写过完整版本。

### 实跑

池子 `core=2 max=4 queue=8`，提交 6 个带 traceId 的任务：

```text
task 0 on order-1 trace=trace-abc
task 1 on order-2 trace=trace-abc
...
trace 传播成功次数=6
[order] pool=2 active=0 queue=0 submitted=6 completed=6 failed=0 rejected=0 avgWait=20.92ms avgExec=20.41ms
队列打满后拒绝次数=10
[order] pool=4 active=4 queue=2 submitted=30 completed=15 failed=0 rejected=10 avgWait=9.02ms avgExec=8.25ms
```

6 个任务、2 条核心线程、每个 20ms，`avgWait` 落在 20ms 左右——第 3 个任务开始排队，平均下来差不多一个执行周期。第二段是故意把队列打满（4 个任务卡在 latch 上），再灌 20 个，拒了 10 个，池子扩到 4 条线程、队列还剩 2 个位置。这些数字都是这一轮的实际输出，换台机器会变。

`snapshot()` 里的几个值要按"近似"来读：`getActiveCount()` 是遍历 worker 估算的，`getQueue().size()` 在并发下也不是精确快照。做容量决策时看趋势（队列是不是一直在涨）比看瞬时值可靠。真要接监控，`submitted` / `completed` / `rejected` 这三个 `LongAdder` 才是能直接用的——单调递增、无锁、误差可接受。

## 二、AQS 独占锁：state 只是一个数

AQS 不管"锁"的语义，它只管排队和唤醒。语义全在 `tryAcquire` / `tryRelease` 里，而这两个方法要回答的问题是：**`state` 这个 int 代表什么。**

可重入锁的答案是"重入次数"。那么"谁持有"就必须另外存：

```java
private static final class Sync extends AbstractQueuedSynchronizer {
    private volatile Thread owner;

    @Override
    protected boolean tryAcquire(int acquires) {
        Thread current = Thread.currentThread();
        int c = getState();
        if (c == 0) {
            if (compareAndSetState(0, acquires)) {
                owner = current;          // 先拿到 state，再写 owner
                return true;
            }
            return false;
        }
        if (owner == current) {           // 重入：只加计数
            setState(c + acquires);
            return true;
        }
        return false;
    }

    @Override
    protected boolean tryRelease(int releases) {
        if (owner != Thread.currentThread()) {
            throw new IllegalMonitorStateException("owner 不是当前线程");
        }
        int c = getState() - releases;
        if (c == 0) {
            owner = null;                 // 先清 owner，再放 state
        }
        setState(c);
        return c == 0;
    }
}
```

顺序不是随便排的。`tryAcquire` 里如果先写 `owner` 再 CAS，CAS 失败时 `owner` 已经指向了自己，别的线程会误判"锁被自己持有"。`tryRelease` 里如果先 `setState(0)` 再清 `owner`，中间那个窗口里别的线程可能 CAS 成功拿到锁，然后看到 `owner` 还是旧值——它会在 `owner == current` 判断里失败，接着被 `IllegalMonitorStateException` 打中。

为什么 AQS 的等待队列不用 CAS 自旋？因为自旋适合"锁只被持有极短时间"的场景，而 AQS 要支撑的是可能等几百毫秒的锁。它的队列是 CLH 的变体：每个节点自旋检查**前驱**的状态（而不是抢同一个标志位），抢不到就 `park`。这样唤醒时只需要 `unpark` 后继一个节点，不用广播，也不会出现"惊群"。理解这一点之后，`tryAcquire` 里那个 `for(;;)` 的 CAS 循环就不再奇怪了——它只负责抢 state，排队的事交给 AQS。

另外两个坑是编译期就能撞上的：

- **`getState()` 是 `protected final`。** 外层类读不到，我在 `ShareLock` 里第一次写 `sync.getState()` 直接编译失败，只能在子类里留一个 `int available()` 出口。
- **AQS 默认非公平。** `acquire` 会先 `tryAcquire` 再入队，插队是允许的。要公平就得在 `tryAcquire` 里先判断 `hasQueuedPredecessors()`，代价是吞吐下降。

![AQS 的一次 acquire：state、队列、唤醒](assets/juc-18-aqs.svg)

实测（8 条线程各 200 次 `lock/unlock`，中间统计同时在临界区的线程数）：

```text
8 线程 × 200 次，同一时刻最大进入数=1
重入 2 次 holdCount=2 isLocked=true
释放后 holdCount=0 isLocked=false
```

`最大进入数=1` 说明互斥成立；重入计数也对得上。

`Condition` 的接线也只有一行，但语义值得单独说：`newCondition()` 返回的 `ConditionObject` 内部维护一条条件队列，`await()` 会把当前节点从 AQS 的同步队列挪到条件队列并完全释放锁，`signal()` 再把它挪回同步队列等锁。所以 `await` 返回时锁一定是重新持有的——这一点和 `Object.wait` 不同（`wait` 返回后也要重新抢监视器，但语义上没这么明确）。我在 `MutexLock` 里直接暴露了 `sync.newCondition()`，队列组件才有机会用它。这类测试跑一遍不算证明，但能挡住"忘了在 `tryRelease` 里判断 `c == 0`"这种低级错误——那种错误在单线程测试里完全看不出来。

## 三、AQS 共享锁：state 是剩余许可

共享模式最容易写错的是 `state` 的含义。我的写法是"剩余许可数"，而不是"已持有数"，这样 `tryAcquireShared` 的返回值语义能直接对上：

```java
@Override
protected int tryAcquireShared(int acquires) {
    for (;;) {
        int available = getState();
        int remaining = available - acquires;
        if (remaining < 0) {
            return remaining;                  // 负数：失败，进队列
        }
        if (compareAndSetState(available, remaining)) {
            return remaining;                  // 0：成功，但别叫醒后继
        }
    }
}

@Override
protected boolean tryReleaseShared(int releases) {
    for (;;) {
        int current = getState();
        int next = current + releases;
        if (next < current) {
            throw new Error("许可计数溢出");
        }
        if (compareAndSetState(current, next)) {
            return true;                       // 唤醒后继共享节点，继续传播
        }
    }
}
```

返回值的三档语义是 AQS 的约定：负数失败、0 成功但后续不会再成功、正数成功且可能还有余量。返回 0 时 AQS 不会把唤醒传播下去，返回正数会。搞混了不会立刻出错，只会在高并发下出现"有许可但没人被唤醒"的挂起。

实测（12 个任务抢 3 个许可）：

```text
12 个任务，峰值并发=3，结束后可用许可=3
```

这个结构和 `Semaphore` 几乎一样，差别在功能面：`Semaphore` 有公平模式（`new Semaphore(n, true)`）、有 `drainPermits()`、有 `availablePermits()` 这类诊断方法，我这里都没实现。它的实用场景是"下游并发闸门"——数据库连接、某个慢 RPC 的并发上限。第 16 篇讲虚拟线程时提到的 `DB_GATE` 就是它：线程数可以随便涨，进这道门之前一律排队，把限流点从"线程池大小"挪到一个能写进配置的地方。

`release` 里的溢出检查看起来多余——`int` 加到溢出要 21 亿次许可，实际碰不到。但共享锁被误用成"每处理一个请求 release 两次"时，它会从"许可越用越多"变成"许可变负数、所有线程永久阻塞"，两者都很难查。抛 `Error` 至少能让它在第一次就越界暴露。

## 四、阻塞队列：环形数组 + 两个 Condition

队列要管的只有两个状态：满了、空了。剩下的复杂度都在"怎么等"和"怎么叫醒"上。

```java
public void put(E e) throws InterruptedException {
    lock.lockInterruptibly();
    try {
        while (count == items.length) {
            notFull.await();
        }
        items[tail] = e;
        if (++tail == items.length) {
            tail = 0;
        }
        count++;
        notEmpty.signal();
    } finally {
        lock.unlock();
    }
}

public E take() throws InterruptedException {
    lock.lockInterruptibly();
    try {
        while (count == 0) {
            notEmpty.await();
        }
        E e = (E) items[head];
        items[head] = null;            // 断开引用，否则队列一直握着已消费对象
        if (++head == items.length) {
            head = 0;
        }
        count--;
        notFull.signal();
        return e;
    } finally {
        lock.unlock();
    }
}
```

不用 `synchronized` + `wait/notify` 的原因和锁那一节一样：`wait` 不可中断、没有超时重载、`notifyAll` 会唤醒所有等待者。`Condition` 把"等哪个条件"显式化了，`notEmpty` 和 `notFull` 各自一条队列，`signal` 的语义就是"这个条件可能成立了"，比"随便叫醒一个"清楚得多。

为什么用 `ReentrantLock` 而不是 `synchronized`？三个理由：`lockInterruptibly()` 能让等待中的线程响应中断（`synchronized` 的等待不可中断）；`tryLock(timeout)` 能给出超时语义；`Condition` 能分开唤醒。JDK 的 `ArrayBlockingQueue` 用的是 `ReentrantLock` + 两个 `Condition`，和这里结构一样。

`items[head] = null` 这一行不是洁癖。环形数组的槽位会被复用，不清引用的话，一个已经被消费的大对象会一直挂在数组里，直到这个槽位被下一次 `put` 覆盖——如果队列长期不满，它就永远不释放。

带超时的版本（节选，入队部分与上面相同）有个容易写错的返回值：

```java
public boolean offer(E e, long timeout, TimeUnit unit) throws InterruptedException {
    long nanos = unit.toNanos(timeout);
    lock.lockInterruptibly();
    try {
        while (count == items.length) {
            if (nanos <= 0L) {
                return false;
            }
            nanos = notFull.awaitNanos(nanos);   // 返回的是剩余预算，不是等待时长
        }
        // ... 入队
        return true;
    } finally {
        lock.unlock();
    }
}
```

`awaitNanos` 返回"剩余预算"，必须赋回 `nanos`。写成 `nanos -= awaitNanos(nanos)` 会让超时时间翻倍——这是我在别的代码里真见过的 bug。

实测（容量 2，生产者放 5 个、消费者每 10ms 取一个）：

```text
put m0 size=1
put m1 size=2
take m0 size=1
put m2 size=2
take m1 size=1
...
take m4 size=0
offer 到满队列超时返回=false
```

`put m1` 之后队列满，`put m2` 阻塞到消费者取走 `m0` 才继续——顺序和容量都对得上。最后一行是 `offer(2, 50ms)` 打到已满的队列，50ms 后返回 `false`。

一把锁还是两把锁，是队列设计里的一个分水岭。JDK 的 `ArrayBlockingQueue` 用一把锁（读写互斥，实现简单、行为可预测），`LinkedBlockingQueue` 用两把（`putLock` / `takeLock`），代价是 `count` 要用 `AtomicInteger`、两边的 `signal` 要跨锁调用，正确性更难写。我的这个版本只有一把锁，够用，但吞吐上限就在那里。

## 五、异步编排：all / any / 超时兜底

`CompletableFuture` 的原语够用，但每次都要手写一遍 `allOf` + 遍历取结果，不如收成三个方法。

```java
public static <T> CompletableFuture<List<T>> all(ExecutorService pool, List<Callable<T>> calls) {
    List<CompletableFuture<T>> futures = new ArrayList<>(calls.size());
    for (Callable<T> call : calls) {
        futures.add(CompletableFuture.supplyAsync(new CallableSupplier<T>(call), pool));
    }
    return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
            .thenApply(ignored -> {
                List<T> results = new ArrayList<>(futures.size());
                for (CompletableFuture<T> f : futures) {
                    results.add(f.join());        // 此时都已完成，join 不阻塞
                }
                return results;
            });
}
```

`allOf` 的坑是它返回 `CompletableFuture<Void>`，拿不到结果列表，必须自己按提交顺序收集。另一个容易混的是异常类型：`join()` 抛 `CompletionException`（未受检），`get()` 抛 `ExecutionException`（受检），同一个失败在两条路径上是两个异常类型，catch 的时候别只写一个。还有一个坑是**失败不会取消兄弟任务**：一个失败，`allOf` 立刻异常完成，其余任务继续在池里跑。要取消得自己 `cancel(true)`。

`any` 的难点是"全部失败才算失败"：

```java
public static <T> CompletableFuture<T> any(ExecutorService pool, List<Callable<T>> calls) {
    CompletableFuture<T>[] futures = new CompletableFuture[calls.size()];
    CompletableFuture<T> result = new CompletableFuture<>();
    for (int i = 0; i < calls.size(); i++) {
        futures[i] = CompletableFuture.supplyAsync(new CallableSupplier<T>(calls.get(i)), pool);
        final CompletableFuture<T> f = futures[i];
        f.whenComplete((v, err) -> {
            if (err == null) {
                result.complete(v);
            } else {
                boolean allDone = true;
                for (CompletableFuture<T> other : futures) {
                    if (other != null && !other.isDone()) {
                        allDone = false;
                        break;
                    }
                }
                if (allDone) {
                    result.completeExceptionally(err);
                }
            }
        });
    }
    return result;
}
```

这里有个并发细节：`futures[i]` 在循环里被赋值，而回调可能在赋值完成前就触发（任务极快时）。数组元素此时是 null，`other != null` 的判断就是为它准备的。代价是极端情况下可能漏判"全部完成"，所以生产版本应该用 `AtomicInteger` 计数剩余任务数，而不是遍历数组。

超时兜底：

```java
public static <T> CompletableFuture<T> withFallback(CompletableFuture<T> future,
                                                    long timeoutMs,
                                                    Function<Throwable, T> fallback) {
    return future.applyToEither(delayed(timeoutMs, fallback), Function.identity())
                 .exceptionally(fallback);
}
```

JDK 9 之后有更省事的内置版本：`future.orTimeout(150, MILLISECONDS)`（超时抛 `TimeoutException`）、`future.completeOnTimeout(fallback, 150, MILLISECONDS)`（超时给默认值）。这两个方法内部用的是 `Delayer`，比上面那个每条调用起一条 `fallback-timer` 线程的写法省得多——我保持 JDK 8 兼容才这么写。**如果基线是 9+，直接用内置的。**

`applyToEither` 谁先完成用谁，超时的那条路返回兜底值。注意它**不取消原任务**——原任务会继续跑完，结果被丢弃。这是"降级不取消"的语义，适合读场景；如果是写场景，超时后原任务还在写，会制造更难查的问题。

实测：

```text
all=[hotel, flight] 耗时=125ms
any=fast
超时兜底=fallback
[io] pool=0 active=0 queue=0 submitted=5 completed=5 failed=0 rejected=0 avgWait=0.42ms avgExec=306.30ms
```

`all` 的两个任务分别 120ms 和 80ms，并行后 125ms，说明真的并行了（串行会是 200ms 以上）。最后一行 `avgExec=306.30ms` 值得看一眼：5 个任务里有一个是 800ms 的、已经被兜底放弃的那个，它还在池里跑完了，把平均执行时间拉高。**兜底不等于省资源**，只是调用方不等了。

顺带一个容易忽略的点：`CompletableFuture.supplyAsync` 不传 executor 时用 `ForkJoinPool.commonPool()`，并行度是 CPU-1，全 JVM 共享。往里扔阻塞任务（JDBC、HTTP）会把 commonPool 占满，连 `parallelStream` 一起拖死。上面每个方法都强制传 `pool`，就是为了不给自己留这个坑。

## 六、没做完的部分

四个组件都能跑，但离"能放进框架"还有距离，我清楚差在哪：

- **公平模式没实现。** `MutexLock` 只有非公平版本，加公平要处理 `hasQueuedPredecessors` 和 `tryAcquire` 的插队判断。
- **没有 `Condition` 的超时与中断语义测试。** `newCondition()` 直接返回了 `ConditionObject`，`await` 被中断时是否正确重入锁，我没有专门验证。
- **指标没有导出。** `snapshot()` 返回一个字符串，真要接监控得换成 Micrometer 的 `Gauge`/`Timer`，并且注意 `LongAdder.sum()` 在并发下不是精确快照。
- **`any` 的失败判定不是原子的。** 前面说的 `AtomicInteger` 版本我还没改，多任务同时失败时可能重复 `completeExceptionally`（`CompletableFuture` 会忽略第二次，所以不出错，但逻辑上是脏的）。
- **没有虚拟线程执行器。** JDK 21 上 `Executors.newVirtualThreadPerTaskExecutor()` 一行就够了，不需要自己写；但这个池子的指标口径（`pool`/`queue`）在虚拟线程下没有意义，得另设计。

还有一条经验：这四个组件里，真正值得自己写的只有第一个（线程池的指标与上下文包装）和第四个（编排的语法糖）。锁和队列直接抄 JDK 的，除非你有明确的、能说清的理由——比如需要在 `tryAcquire` 里做优先级判断，或者需要按 key 分段的锁（`ConcurrentHashMap` 的段锁思路）。为了"减少依赖"自己写锁，是最不划算的一种自研。

写完这一遍最大的收获不是这四个类，而是对"哪一行会出错"有了直觉：`state` 和 `owner` 的写序、`awaitNanos` 的返回值、`submit` 与 `execute` 的包含关系、`allOf` 不取消兄弟任务。这些点在读源码时都是一句话，写的时候每一条都能让程序在压测里挂掉。

---

_JUC 系列 18｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
