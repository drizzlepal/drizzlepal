# 队列、隔离与限流：九个每天都在用的并发模式

> 标签：JUC、并发模式、限流

这些模式没有一个是新东西，教科书上都有名字。真正让人加班的是参数和失效路径：队列该多长、拒绝策略选哪个、限流器为什么在整点放过了两倍流量、缓存为什么在热点 key 过期的那一秒把数据库打穿。

这一篇按"问题 → 结构 → 参数 → 失效"的顺序过九个模式，代码都是能在 JDK 8 上跑的最小版本。实测输出我会标出来，没跑过的只讲机制。

## 一、生产者-消费者：两个条件，一个 while

结构很简单：一个有界队列，生产者 `put`，消费者 `take`，队列满/空时阻塞。

```java
public void put(E e) throws InterruptedException {
    lock.lockInterruptibly();
    try {
        while (count == items.length) {   // 必须 while，不能 if
            notFull.await();
        }
        enqueue(e);
    } finally {
        lock.unlock();
    }
}
```

三个细节决定了它能不能用：

**`while` 不是风格问题。** `await()` 返回不代表条件成立：可能是被 `signalAll` 顺带唤醒的，可能是虚假唤醒，也可能是另一个消费者先抢走了那条数据。用 `if` 的版本在低并发测试里几乎不出错，压测时会出现"队列已满却执行了入队"，然后数组越界。

**两个 Condition 比一个快。** 一个 Condition 上同时挂生产者和消费者时，每次 `signalAll` 会把对向的线程也唤醒一遍，白跑一轮上下文切换。`notEmpty` / `notFull` 分开，`put` 只 `signal` 消费者，`take` 只 `signal` 生产者。

**关闭要靠毒丸，不能靠 interrupt。** 消费者 `take()` 阻塞时被打断会抛 `InterruptedException`，队列里剩下的元素没人处理。常规做法是投一个哨兵对象（毒丸），消费者读到它就退出循环，处理完手上这条再退。

顺带说清一件事：有界队列在这里同时干了三件事——解耦生产与消费的速率、给突发提供缓冲、以及在满的时候提供一个明确的"拒绝点"。第三件最容易被忽略。没有拒绝点的队列会把过载转成延迟，而延迟在生产端是不可见的，等到可见的时候已经是超时雪崩。所以队列一定要有界，且满了要有动作。

## 二、线程池 + 队列削峰：队列长度是一笔预算

队列不是"缓冲一下"，它是拿延迟换平滑。这笔账可以用 Little 定律算：

```text
队列里的平均任务数 L = 到达率 λ × 平均停留时间 W
```

QPS 200、允许用户等 2 秒，队列就该在 400 左右；如果消费速率只有 100/s，那么队列会稳定增长——这时候削峰只是把崩溃时间往后推，不解决任何问题。**队列长度 = 消费速率 × 你能接受的排队时长**，两个因子都得是实测值，不是拍的。

![削峰填谷：队列把压力转换成等待时间](assets/juc-17-buffer.svg)

拒绝策略的选择比队列长度更容易出错：

| 策略 | 行为 | 什么时候用 | 代价 |
| --- | --- | --- | --- |
| `AbortPolicy` | 抛 `RejectedExecutionException` | 默认，调用方能感知 | 调用方必须处理，否则任务静默丢失 |
| `CallerRunsPolicy` | 在提交线程里跑 | 想给上游反向背压 | 提交线程可能是 Tomcat 线程，会被这个任务拖住 |
| `DiscardPolicy` | 静默丢弃 | 几乎不该用 | 丢了多少没人知道 |
| `DiscardOldestPolicy` | 丢队头再入队 | 只要最新值的场景（如行情快照） | 老任务被无声丢弃 |

`CallerRunsPolicy` 常被当成"优雅降级"，但它的实际效果是**把压力反弹给调用方**：Tomcat 线程跑一个 200ms 的任务，这段时间它不能接新请求，等于并发度自己降了一档。这可能是你想要的效果（保护下游），也可能是压垮上游的最后一根稻草。选它之前先想清楚"提交线程是谁"。

队列类型也参与这笔账，四种常见实现的差别不在 API，在锁和内存：

| 实现 | 锁结构 | 容量 | 适用 |
| --- | --- | --- | --- |
| `ArrayBlockingQueue` | 一把锁，读写互斥 | 必须指定 | 有界、追求可预测的延迟 |
| `LinkedBlockingQueue` | 两把锁（putLock / takeLock） | 默认 `Integer.MAX_VALUE` | 吞吐优先，**默认值就是无界，必须显式设容量** |
| `SynchronousQueue` | 无存储，直接移交 | 0 | `newCachedThreadPool` 那种"来一个开一个" |
| `PriorityBlockingQueue` | 一把锁 + 堆 | 无界 | 有优先级，注意它永远不会阻塞 put |

`LinkedBlockingQueue` 那个默认容量是线上事故的常客：`new ThreadPoolExecutor(8, 8, ..., new LinkedBlockingQueue<>())` 看着人畜无害，实际队列上限是 21 亿，`maximumPoolSize` 永远用不上，拒绝策略永远不触发，任务全在队列里等到超时。

还有一个结构性建议：**快慢任务分池**。一个池里混着 5ms 的查询和 3s 的报表，慢任务占满线程后快任务在队列里排队，尾延迟直接由慢任务决定。分池的代价是线程总数变多、内存变多，但换来的是故障隔离——报表把池打满，查询还活着。

## 三、不可变对象：把可见性问题删掉

共享可变状态才有可见性问题。对象一旦不可变，随便怎么共享都不用同步。

```java
public final class RetryPolicy {
    private final int maxAttempts;
    private final long baseBackoffMs;
    private final Set<String> retryableCodes;   // 构造时拷贝成不可变集合

    public RetryPolicy(int maxAttempts, long baseBackoffMs, Set<String> codes) {
        this.maxAttempts = maxAttempts;
        this.baseBackoffMs = baseBackoffMs;
        this.retryableCodes = Collections.unmodifiableSet(new HashSet<String>(codes));
    }
    // 只有 getter，没有 setter；字段全 final
}
```

JMM 给 `final` 字段开了后门：构造完成后，其它线程只要看到这个对象的引用，`final` 字段的值一定是构造里写进去的那个（前提是 `this` 没有在构造期间逃逸）。所以不可变对象**不需要** `volatile`、不需要加锁。注意这只保证"看到引用就能看到正确字段值"，引用本身的发布还是要正常做——把它塞进一个非 volatile 的静态字段里，读线程可能一直看到 null。

代价是变更要复制。配置热更新就是典型：不是改字段，是整份替换。

```java
private static final AtomicReference<RetryPolicy> CURRENT = new AtomicReference<>(defaultPolicy);

public static void reload(RetryPolicy next) { CURRENT.set(next); }   // 一次引用写，读侧无锁
public static RetryPolicy current() { return CURRENT.get(); }
```

这也解释了 record（JDK 16 转正）为什么适合做 DTO 和配置载体：字段 final、没有 setter，语义上就排除了半初始化状态。

## 四、ThreadLocal 隔离：把共享变成不共享

有些状态本质上是"每个请求一份"，那就别共享。`ThreadLocal` 把这份状态挂在线程上，同一个线程内任意深度都能拿到，跨线程天然隔离。

```java
private static final ThreadLocal<SimpleDateFormat> FMT =
        new ThreadLocal<SimpleDateFormat>() {
            @Override
            protected SimpleDateFormat initialValue() {
                return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            }
        };
```

（`SimpleDateFormat` 是线程不安全的，`DateTimeFormatter` 是不可变的、本来就不需要 ThreadLocal——这段代码是为了说明机制，新代码别这么写。）

三个坑：

1. **池化线程必须清。** 线程复用意味着上一个人的值还在，下一个请求会读到。清理点要放在 `finally`，不是正常返回路径。
2. **`InheritableThreadLocal` 在池化下失效。** 它在线程**创建时**复制父线程的值，而池里的线程是启动时创建的，跟提交任务的线程没关系。异步链路上要传上下文，只能靠任务包装手工搬，或者用 `TransmittableThreadLocal` 那类增强实现。
3. **虚拟线程下语义变了。** 线程不再复用，"串号"风险消失，但"每个线程一份副本"变成"每条虚拟线程一份"，数量级完全不同。这一条在第 16 篇展开过。

## 五、COW：读多写少的极端取舍

`CopyOnWriteArrayList` 的做法是：所有读操作不加锁，直接读当前数组；写操作复制一份新数组，改完把引用指过去。

```java
private final List<Listener> listeners = new CopyOnWriteArrayList<>();

public void fire(Event e) {
    for (Listener l : listeners) {   // 迭代的是快照，遍历期间新增/删除不影响本轮
        l.onEvent(e);
    }
}
```

它买到的是两件事：读无锁、迭代器不会抛 `ConcurrentModificationException`。代价写在 `add` 里——每次写都复制整个数组，O(n) 时间和 O(n) 内存。这个代价的量级可以直接估："每秒复制的引用数 = 写入次数 × 元素个数"。10 万个元素的列表每秒写 10 次，就是每秒复制 100 万个引用，外加大量的短命数组，压力全落在 GC 上而不是 CPU 上。

所以它只适合"监听器列表、白名单、路由表"这类**读极多、写极少、元素个数不大**的场景。用它做缓存或者队列是典型的误用：`CopyOnWriteArrayList` 当队列，每次 `add` 复制一次，容量一大就是灾难。

## 六、两阶段终止：先礼貌，再强制

`Thread.stop()` 早废弃了，因为它会在任意位置抛异常，把对象留在不一致状态。正确的终止是两阶段：先请求停止，等它自己退；超时再动手。

```java
public class Worker implements Runnable {
    private volatile boolean running = true;
    private final BlockingQueue<Task> queue;

    public void shutdown() { running = false; }        // 第一阶段：改标志

    @Override
    public void run() {
        while (running) {
            try {
                Task t = queue.poll(200, TimeUnit.MILLISECONDS);   // 用带超时的 poll
                if (t != null) {
                    handle(t);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();    // 恢复中断位，让外层能看见
                break;                                 // 第二阶段：被打断就退
            }
        }
        cleanup();
    }
}
```

几个必须写对的地方：

- **`running` 要 `volatile`**，否则工作线程可能永远看不到 `false`。
- **阻塞要用带超时的 `poll`**，不是 `take()`。用 `take()` 的话，`running` 改成 false 之后线程还卡在队列上，没有新任务进来就永远不退出；`poll(200ms)` 保证最多 200ms 后重新检查一次标志。
- **`InterruptedException` 不能吞。** 要么往上抛，要么 `Thread.currentThread().interrupt()` 恢复标志位再退出。吞掉它等于把中断信号丢了，上游的 `awaitTermination` 永远等不到。
- **`interrupt()` 不会停止线程**，它只是设置标志位并唤醒 `park`/`sleep`/`wait`。一个在死循环里算数的线程，`interrupt` 对它没有任何作用。

两阶段的"第二阶段"在工程上通常落在 `ExecutorService` 的关闭流程里：

```java
pool.shutdown();                                   // 不再接新任务，已提交的继续跑
if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
    pool.shutdownNow();                            // 发中断，把在途任务打断
    if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
        log.warn("仍有任务未退出，进程退出前可能有资源未释放");
    }
}
```

`shutdown()` 与 `shutdownNow()` 的区别不只是"温不温和"：前者让队列里的任务跑完，后者把队列里的任务**取出来丢弃**并返回给你。丢弃这件事必须有人负责——要么记日志，要么落盘重投，否则就是静默丢单。

## 七、Future：超时是必须的，异常是包着的

`Future.get()` 有两个必踩的点：

```java
Future<Result> f = pool.submit(task);
try {
    Result r = f.get(500, TimeUnit.MILLISECONDS);
} catch (TimeoutException e) {
    f.cancel(true);                    // 不 cancel 的话，任务还在跑，线程还被占着
} catch (ExecutionException e) {
    Throwable cause = e.getCause();    // 真正的异常在这里，不是 e 本身
}
```

**超时不等于取消。** `get(timeout)` 抛 `TimeoutException` 之后，任务继续在池里跑。不显式 `cancel(true)`，就等于放弃了这个结果但继续付线程成本。而 `cancel(true)` 也只是"发个中断"，任务不响应中断照样停不下来。

**异常是包着的。** 任务里抛的 `RuntimeException` 会被包成 `ExecutionException`，直接 `catch (RuntimeException)` 捕不到。日志里只打 `e.getMessage()` 会得到 `java.lang.IllegalStateException` 这种毫无信息量的字符串，必须打 cause。

批量提交时 `invokeAll` 有个容易忽略的语义：

```java
List<Future<Result>> fs = pool.invokeAll(tasks, 2, TimeUnit.SECONDS);
for (Future<Result> f : fs) {
    if (f.isCancelled()) {          // 超时的那批是 cancelled，不是 failed
        continue;
    }
    results.add(f.get());           // 这里不会再阻塞：返回时任务都已结束或已取消
}
```

`invokeAll` 带超时的版本会等**所有**任务结束或超时，超时的那些被 `cancel(true)`，返回的 Future 处于 cancelled 状态。`isCancelled()` 和 `isDone()` 都得判——只看 `isDone()` 会把取消当成完成，然后 `get()` 抛 `CancellationException`。

`Future` 最根本的限制是不能组合：两个任务要并行、然后合并结果，用 `Future` 只能阻塞两次，第二次的等待时间白花。这就是 `CompletableFuture` 存在的理由，第 18 篇会给一个把 `all/any/超时兜底` 收成三个方法的实现。

## 八、Master-Worker：分片、合并、尾延迟

一批数据要并行处理时，结构是：主线程分片 → 若干 worker 处理 → 合并结果。

```java
ExecutorCompletionService<Part> cs = new ExecutorCompletionService<>(pool);
for (List<Row> shard : shards) {
    cs.submit(() -> process(shard));
}
List<Part> parts = new ArrayList<>(shards.size());
for (int i = 0; i < shards.size(); i++) {
    parts.add(cs.take().get());        // 谁先完成先取，不用按提交顺序等
}
```

`CompletionService` 的价值在最后一行：`invokeAll` 返回的 list 是按提交顺序取的，第一个分片慢，后面全等着；`take()` 是完成顺序，慢分片不会拖住结果收集。

三个参数要想清楚：

- **分片大小**。太小，任务调度开销盖过计算；太大，负载不均，一个分片拖尾。经验值是每片 1~10ms 的工作量，具体要压测。
- **失败粒度**。一个分片失败，是整批重试还是只重试这一片？后者要求分片可重放，也就要求处理逻辑幂等。
- **尾延迟**。N 个分片并行，总耗时由最慢的那片决定。如果某片特别慢（热点 key、大文件），可以给它单独拆小，或者"提前返回"——拿到 90% 的结果就先返回，剩下的异步补。

## 九、限流：四个算法与它们的失效点

限流器看起来是四选一，实际是"你要不要允许突发"这一个问题。滑动窗口有两种常见实现（日志、计数），所以下面列了五行。

| 算法 | 允许突发 | 内存 | 失效点 |
| --- | --- | --- | --- |
| 固定窗口计数器 | 是（窗口边界） | O(1) | 临界点能放过 2 倍流量 |
| 滑动窗口日志 | 否 | O(limit) | 高 QPS 下每个请求存一个时间戳 |
| 滑动窗口计数 | 部分 | O(1) | 精度取决于子窗口划分 |
| 令牌桶 | 是（桶容量） | O(1) | 需要按 key 存状态，key 多要清理 |
| 漏桶 | 否（恒定流出） | O(1)（队列） | 突发被排队，延迟上升 |

固定窗口的双倍问题值得算一遍：限制 100 次/分钟，窗口是 `[00:00, 01:00)`。客户端在 `00:59` 打 100 次，在 `01:00` 再打 100 次，两个窗口各自合法，但 2 秒内实际通过了 200 次。这就是"整点被刷穿"的来源。

令牌桶的实现要点是**惰性补充**：不起定时器，取令牌时按经过时间算应补多少。

```java
synchronized boolean tryAcquire() {
    long now = System.nanoTime();
    double add = (now - lastNanos) / 1_000_000_000.0 * ratePerSec;
    if (add > 0) {
        tokens = Math.min(capacity, tokens + add);   // 不能超过桶容量
        lastNanos = now;
    }
    if (tokens >= 1.0) {
        tokens -= 1.0;
        return true;
    }
    return false;
}
```

本机实测（`capacity=5, rate=10/s`）：

```text
令牌桶 capacity=5 rate=10/s：瞬时 8 次通过 5 次
等待 300ms 后（应补 ~3 个）：通过 3 次
滑动窗口 limit=5/1s：瞬时 8 次通过 5 次
```

`capacity` 决定突发上限，`rate` 决定长期均值。只配一个数的限流器一定会在某一侧失守：只限 QPS 不限突发，一次重试风暴就能打穿；只限突发不限 QPS，慢速渗透照样拖垮下游。

![令牌桶：惰性补充、CAS 扣减、两种拒绝](assets/juc-17-token-bucket.svg)

单机限流用上面这段就够，多线程下把 `synchronized` 换成 CAS 重试（或者干脆接受锁的开销，限流点通常不是热点）。集群限流要落到 Redis + Lua：脚本里原子地读、补、扣、写回。这里有个容易忽略的细节——**时间要用 Redis 的 `TIME`，不能用客户端时间**，否则多台机器的时钟偏差会让限流器各算各的。

## 十、本地缓存：并发安全之外，还有击穿

`ConcurrentHashMap` 保证了容器本身的并发安全，但缓存逻辑还有三个洞。

**第一个洞：`computeIfAbsent` 里做长耗时。** mapping function 在 bin 的锁内执行，里面查一次数据库 200ms，这个 bin 上的其它 key 全部阻塞。JDK 8 上如果函数里又去改同一个 map，会死循环；JDK 9 之后多数情况抛 `IllegalStateException: Recursive update`，但"慢函数占着锁"这一点没变。

**第二个洞：热点 key 过期瞬间的击穿。** TTL 到期，N 个并发请求同时发现 miss，同时去查数据库。解法是 single-flight：只让一个请求去加载，其余等它的结果。

```java
static final ConcurrentHashMap<String, FutureTask<String>> INFLIGHT = new ConcurrentHashMap<>();

static String get(String key) throws Exception {
    FutureTask<String> task = INFLIGHT.get(key);
    if (task == null) {
        FutureTask<String> mine = new FutureTask<>(() -> loadFromDb(key));
        task = INFLIGHT.putIfAbsent(key, mine);     // 抢占失败就用别人的
        if (task == null) {
            task = mine;
            try {
                mine.run();
            } finally {
                INFLIGHT.remove(key, mine);         // 只在还是自己时移除
            }
        }
    }
    return task.get();
}
```

本机实测：8 个线程同时请求同一个 key，真实加载次数 **1** 次。`remove(key, mine)` 这个带值比较的重载很关键——如果加载期间 key 被别的线程替换过，无脑 `remove(key)` 会把别人的在途任务删掉。

**第三个洞：穿透与雪崩。** 查不存在的 key，缓存永远不命中，每次请求都打到数据库——这是穿透，解法是缓存空值（带短 TTL）或者布隆过滤器前置。大量 key 同时过期是雪崩，解法是 TTL 加随机抖动，别让它们在同一秒到期。

容量与淘汰也得管。`ConcurrentHashMap` 没有淘汰，缓存条目只增不减，等于把内存泄漏写进了设计。要 LRU 就用 `LinkedHashMap` 的 `accessOrder=true` 加 `removeEldestEntry`，但它的 `get` 会改链表，必须整体加锁；要高命中率就用 Caffeine（W-TinyLFU），它把"频率"和"新近度"分开算，代价是多一层依赖。本地缓存的上限永远是"这台机器有多少堆能给"，不是"业务想缓存多少"。

至于"缓存和数据库怎么保持一致"，那是另一个话题：常见做法是先更新库、再删缓存，删失败就重试；不要更新缓存，因为两个写操作的顺序在多并发下没法保证。

## 收尾

这九个模式里，真正难的不是结构，是三个数字：队列长度、线程数、限流阈值。它们都必须从"下游能承受多少"倒推，而不是从"我们有多少机器"正推。

下一篇把这些零件拼成四个能跑的东西：带命名和指标的自定义线程池、基于 AQS 的可重入锁与共享锁、简易阻塞队列、异步编排小框架。代码在 JDK 8 上编译通过，运行输出会一起贴出来。

---

_JUC 系列 17｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
