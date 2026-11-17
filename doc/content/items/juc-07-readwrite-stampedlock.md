# 读写锁与 StampedLock：一个状态位里能装下多少语义

> 标签：JUC、读写锁、StampedLock

缓存条目这种东西，读的人多、改的人少。第一版代码用 `synchronized` 保护整个 Map，压测时读线程全在排队，于是换成 `ReentrantReadWriteLock`：读读不互斥，理论上吞吐该上一个台阶。换完之后读是快了，但有那么一段时间写线程的延迟变得很难看，`getQueueLength()` 常年不为零。

折腾这一圈之后我记住了一件事：**一个锁能表达什么，取决于它把状态存在哪里**。`ReentrantReadWriteLock` 用一个 32 位 int 同时记"几个读者"和"写锁重入了几次"；`StampedLock` 把版本号也塞进同一个 long，于是"读"这个动作可以连状态都不改。这两次设计取舍，决定了后面所有用法和限制。这篇按这条线走一遍，中间那些奇怪的报错，基本都能从这里推出来。

## 一、一个 int 拆成两半

`ReentrantReadWriteLock.Sync` 继承 AQS，而 AQS 只有一个 `volatile int state` 可用。它的拆法是固定的 16 / 16：

```java
static final int SHARED_SHIFT   = 16;
static final int SHARED_UNIT    = (1 << SHARED_SHIFT);   // 0x10000
static final int MAX_COUNT      = (1 << SHARED_SHIFT) - 1; // 65535
static final int EXCLUSIVE_MASK = (1 << SHARED_SHIFT) - 1;

static int sharedCount(int c)    { return c >>> SHARED_SHIFT; }  // 高 16 位：读者总数
static int exclusiveCount(int c) { return c & EXCLUSIVE_MASK; }  // 低 16 位：写锁重入数
```

注意 `exclusiveCount` 数的是**重入次数**，不是写者个数——写锁同时只能有一个持有者，所以低 16 位放重入计数不浪费。

读锁就是把 `state` 加一个 `SHARED_UNIT`，这也是"读读不互斥"在实现上的样子：大家不是不争，而是争同一个原子变量，抢到的加 0x10000 就走。写锁要的则是 `state` 的低 16 位为 0（没有写者）且自己是第一个拿到的人。

`tryAcquireShared` 的头几行值得单独看：

```java
if (exclusiveCount(c) != 0 && getExclusiveOwnerThread() != current)
    return -1;                       // 有写锁，而且不是我 → 排队
int r = sharedCount(c);
if (!readerShouldBlock() && r < MAX_COUNT && compareAndSetState(c, c + SHARED_UNIT)) {
    // 记 firstReader / cachedHoldCounter，然后返回 1
}
```

那个 `getExclusiveOwnerThread() != current` 的例外不是随手写的：**写锁持有者自己可以再拿读锁**。降级能成立，靠的就是这一行——不然"先拿读锁再放写锁"当场就死锁了。

代价也在 16 位里：读者上限 65535，写锁重入上限也是 65535，超了抛 `Error("Maximum lock count exceeded")`。单线程反复 `readLock()` 刷到那个数不至于，但"读锁里套读锁"再乘上递归，是个能踩到的死法。另外 `getReadHoldCount()` 只统计**当前线程**自己的读锁次数（存在 `ThreadLocalHoldCounter` 里），我在 JDK 8 / 17 / 21 上验过，同一线程两次 `readLock()` 后返回 2，另一个线程来问就是 0。别把它当全局读者数用，全局那个是 `getReadLockCount()`。

![两种锁的状态位：一个 int 与一个 long 各装了什么](assets/juc-07-rwlock-bits.svg)

## 二、写线程会不会饿死，是个条件句

公平与非公平的差别就落在两个钩子上：

- `writerShouldBlock()`：公平版看 `hasQueuedPredecessors()`（队列里有人就先让人），非公平版直接 `return false`——来了就抢。
- `readerShouldBlock()`：公平版同上，非公平版是 `apparentlyFirstQueuedIsExclusive()`。

我用 `javap -c` 看过 JDK 21 的 `NonfairSync`，`readerShouldBlock` 确实只有一条 `apparentlyFirstQueuedIsExclusive`。也就是说非公平模式下，**如果排在队首的是一个独占（写）等待者，新来的读者会让路**。这一条让"非公平必然饿死写线程"变成了条件句。

我按最坏的写法试了一次：4 个线程不停地 `readLock` / `unlockRead` 压着，主线程去 `tryLock(2s)` 抢写锁。JDK 8 上 0ms 拿到，JDK 21 上也是 0ms；换成 `StampedLock` 的 `tryWriteLock` 轮询，9~26ms 拿到。没有复现出饥饿。所以我不打算把"非公平=写饥饿"当结论卖——真正会出问题的是更刁的时序：读者到达率持续很高，而写请求背后还排着别的共享等待者，队首不是它，读者就一直有理插队。这种形状我没在本机稳定造出来，只能说机制上留了这个口子。

公平模式买的是顺序，付的是每次读写都要摸一下队列。而且公平锁不保证重入的公平——已经持有锁的线程再进来，不会因为队列里有别人就让位。

还有一个不太直观的点：**读读不互斥，但读读要争同一个原子变量**。`state` 只有一个，所有读者都在对它做 `compareAndSetState(c, c + SHARED_UNIT)`。逻辑上没有互斥，物理上每读一次就要写一次共享缓存行。读线程多到几十个时，这条缓存行的所有权会在核间来回搬，`state` 的 CAS 失败率上去，读者开始自旋重试——这时"读读不互斥"的收益就被吃掉了。这也是为什么读极多、临界区极短的场景会去看 `StampedLock` 的乐观读：它连这一次写都不做。判断自己的场景有没有踩到，别猜，用 JMH 把线程数从 1 拉到 2× 核数看吞吐曲线的拐点，或者用 `-e lock` 的火焰图看 `state` 上的争用。

## 三、降级可以，升级不行

降级的写法是有讲究的，顺序不能反：

```java
Lock w = rw.writeLock(), r = rw.readLock();
w.lock();
try {
    cache.put(key, value);   // 改数据
    r.lock();                // ① 先拿读锁，此时写锁还在自己手里
} finally {
    w.unlock();              // ② 再放写锁
}
try {
    return cache.get(key);   // ③ 仍持有读锁，读到的一定是自己写的那份
} finally {
    r.unlock();
}
```

如果反过来，先 `w.unlock()` 再 `r.lock()`，中间就有窗口：别的写者可以进来改掉你刚写的数据，你随后读到的是别人的版本，而代码逻辑还以为"我刚写过，读到的一定是它"。**降级买的是可见性的连续性，不是性能**。锁还握着的时候没人能插进来，这个性质比少一次加锁重要得多。

升级则完全没门。这不是"没实现"，是"不该实现"：

```java
r.lock();
try {
    boolean ok = rw.writeLock().tryLock();   // 实测：false，不抛异常
} finally { r.unlock(); }
```

`tryLock()` 返回 `false`；换成 `lock()` 就直接挂住。原因在状态位里看得清楚：写锁要求低 16 位为 0，也就是**所有读者都退出**。而想升级的线程自己就是个读者，它在等"读者数为 0"，条件里包含它自己。两个读者同时想升级，就是教科书式的环路等待：A 等 B 放读锁，B 等 A 放读锁。JDK 也没法原子地做"把我这份读者计数换成写锁，并确认没有别的读者"——别的读者可能在任何时刻进来。

![降级可以，升级不行：方向决定谁会等你](assets/juc-07-downgrade.svg)

正确的"读完再改"是这样：

```java
for (;;) {
    long v = version.get();              // 或读锁里读出快照版本
    Object snapshot = readUnderReadLock();  // 读锁内取数据，随即释放
    Object updated = compute(snapshot);
    w.lock();
    try {
        if (version.get() != v) continue;   // 期间被人改过，重来
        write(updated);
        version.incrementAndGet();
        return;
    } finally { w.unlock(); }
}
```

这是 CAS 式重试，不是升级：读锁早就放了，写锁是正常竞争的，失败就重来。写多的时候会空转，所以它只适合冲突少的场景。

## 四、读锁没有 Condition，这不是遗漏

```java
rw.readLock().newCondition();   // UnsupportedOperationException
rw.writeLock().newCondition();  // 正常，await 时还会校验是否持有写锁
```

JDK 8 / 17 / 21 上都是 `UnsupportedOperationException`。原因是 `ConditionObject` 只支持独占模式：`await` 的语义是"释放我持有的锁，挂起，醒来后重新拿回锁"，而共享模式下有多少个读者、各自持了几次，`signal` 之后没法保证"拿回读锁"这件事对每个等待者都成立——更别说 `signal` 只该唤醒一个。写锁就简单了：持有者是唯一的，`isHeldExclusively` 一判就行。

实测在没持有写锁时调 `await(timeout)`，抛的是 `IllegalMonitorStateException`，可见这条校验确实在。

影响是设计层面的：读写锁只负责互斥，不负责"等某个条件变真"。要等条件，用 `BlockingQueue`、`CountDownLatch` 或者干脆退回 `ReentrantLock + Condition`。硬要在读锁里等，只能轮询。

## 五、StampedLock：把版本号也塞进 state

`StampedLock` 只有一个 `long state`，但它要表达三件事：

```java
LG_READERS = 7;
WBIT   = 1L << LG_READERS;  // 0x80，写标记
RBITS  = WBIT - 1;          // 0x7f
RFULL  = RBITS - 1;         // 126，读者上限
SBITS  = ~RBITS;            // -128，掩掉读者位后剩下的部分
ORIGIN = WBIT << 1;         // 0x100，构造时的初始 state
```

低 7 位是读者数（到 126 就转由 `readerOverflow` 字段计数，所以 state 里那 7 位在高并发下不再准），bit 7 是写标记，再往上是版本号。

我拿反射读了一下 `state`，连续 `writeLock()` / `unlockWrite()`：

```text
初始               state = 256
writeLock  → 384   （256 + 0x80，写标记置位）
unlockWrite         state = 512  （384 + 0x80，进位，写标记自动清掉）
writeLock  → 640
unlockWrite         state = 768
readLock   → 769   （只 +1，读者数 = state & 0x7f = 1）
```

**每释放一次写锁，版本位加 0x80**；读锁只让 state 加 1。拿锁时返回的 `stamp` 就是那一刻 state 的快照，解锁时必须原样还回去——它不是 id，是"你说你拿的是哪一版"。

`validate` 就一行有效的比较：

```java
public boolean validate(long stamp) {
    U.loadFence();                                // 顺带当读屏障用
    return (stamp & SBITS) == (state & SBITS);    // 只比版本位与写标记
}
```

掩码是 `SBITS`，也就是**读者数的变化不算失效**。我验过：取一个乐观 stamp，然后两次 `readLock()` / `unlockRead()`，`validate` 仍然 `true`；中间只要有一次完整的写锁进出，立刻变 `false`。

这一条同时说明了乐观读的能力边界：它只能保证"从取 stamp 到你 validate 的这段时间里，没有写者完成过"，不能保证"字段没被别人用别的方式改过"。绕过 StampedLock 直接改字段，`validate` 什么都不知道。

## 六、乐观读的正确姿势

```java
class Point {
    private double x, y;
    private final StampedLock sl = new StampedLock();

    void move(double dx, double dy) {
        long s = sl.writeLock();
        try { x += dx; y += dy; } finally { sl.unlockWrite(s); }
    }

    double distanceFromOrigin() {
        long s = sl.tryOptimisticRead();   // 只读一次 state，不改
        double cx = x, cy = y;             // 必须先把字段拷到局部变量
        if (!sl.validate(s)) {
            s = sl.readLock();             // 校验失败，退化成悲观读重来
            try { cx = x; cy = y; } finally { sl.unlockRead(s); }
        }
        return Math.sqrt(cx * cx + cy * cy);
    }
}
```

顺序不能错：**先拷、后 validate**。如果 validate 之后再回去读 `x`，那段读取就不在校验窗口里，等于没校验。`x` 和 `y` 是两个独立字段，为什么能保证来自同一个版本？因为只要这中间发生过一次完整的写，版本位一定变了，validate 就会失败；validate 通过意味着这两次读都落在同一个"没有写者完成"的窗口里。

三种模式的差别可以这么记：

| 模式 | 对 state 做什么 | 阻塞写锁 | 阻塞其他读者 | 失败时 |
| --- | --- | --- | --- | --- |
| `tryOptimisticRead` | 只读，不改 | 不阻塞 | 不阻塞 | 拿到的 stamp 可能立刻作废 |
| `readLock` | 读者数 +1 | 阻塞 | 不阻塞 | 一直等到写锁放开 |
| `writeLock` | 写标记 + 版本 | 阻塞其他写者 | 阻塞 | 队列里等 |

## 七、StampedLock 的四条硬限制

1. **不可重入**。写锁里再 `tryWriteLock()` 返回 0（实测，不抛异常）；用 `writeLock()` 就是自己把自己挂死。它连"谁持有"都不记——没有 `getHoldCount`、没有 `isHeldByCurrentThread`，因为你拿到的只是一个 long。
2. **不支持 Condition**。整个类没有 `newCondition`。需要"等条件"的话，StampedLock 帮不了你。
3. **读锁被中断也不退出**。我试过让一个线程在 `readLock()` 上等，然后 `interrupt()`：它没有抛 `InterruptedException`，等到写锁放开后照常返回，中断标志还留着。它压根没声明这个异常。要可中断的等待得用 `readLockInterruptibly`。
4. **stamp 不能跨线程传**。谁拿的谁还，`unlockWrite(otherStamp)` 抛 `IllegalMonitorStateException`；`0` 永远是非法 stamp。

`asReadWriteLock()` 看着像兼容层，实际只是把两个方法包成 `Lock` 视图：里面的 `readLock()` 是**悲观读**，而且视图的 `readLock().newCondition()` 照样抛 `UnsupportedOperationException`（实测）。别指望它把 StampedLock 变成读写锁。

## 八、怎么选，以及性能该怎么量

选择顺序我一般按这个走：

| 情况 | 选什么 | 原因 |
| --- | --- | --- |
| 读写都频繁，需要重入、需要 Condition | `ReentrantReadWriteLock` | 支持降级、写锁有 Condition、读锁可中断 |
| 读远多于写，临界区短，能容忍重试 | `StampedLock` 乐观读 | 读路径只读一次 state，不产生写争用 |
| 只是一小段互斥，没有"读"的语义 | `synchronized` / `ReentrantLock` | 读写锁的记账成本比省下的互斥还贵 |
| 临界区里有 IO 或 RPC | 都不是 | 先把 IO 挪出锁，换锁救不了 |

性能这块我只讲口径，不给倍数——这类数字换个临界区长度、换个核数就翻盘，写死了是害人。

用 JMH 才算数，别的都是猜。几个必须交代的点：

- **模式**：`@BenchmarkMode(Mode.Throughput)` 看吞吐，`AverageTime` 看单次耗时。想看长尾就别用 `AverageTime`，用 `Mode.SampleTime` 加直方图，`AverageTime` 会把 P99 埋进均值里。
- **别被优化掉**：读出来的结果要 `Blackhole.consume()`，`x += 1` 这种如果不消费，JIT 可能直接把整段删了。临界区里也别写常量折叠得掉的东西。
- **状态**：`@State(Scope.Benchmark)` 放共享对象，`@State(Scope.Thread)` 放每线程的计数器。状态放错，测的是锁竞争没错，但争的东西不是你以为的那个。
- **读写比和线程数要列为参数**：至少 99:1、90:10 两档，线程数 1 / 核数 / 2×核数三档。读写比一变，结论就变，这是这类基准最容易漏掉的变量。
- **fork 与预热**：`@Fork(3)` 起步，`@Warmup(iterations = 5)`。锁竞争相关的代码对 JIT 特别敏感（偏向锁、锁消除、内联都在前几轮变），单 fork 单轮的数字别信。
- **固定环境**：容器里用 `taskset` 绑核，关掉同机其他负载；报告里写清 CPU 型号、核数、JDK 版本和 JVM 参数。

有了这套口径，你会看到的方向大致是：乐观读省掉的是"写一次原子变量 + 可能的队列操作"，所以它只在读次数足够多、写足够少、重试代价足够低时才划算；写比例上去以后，validate 反复失败，等于每次读都做两遍，反而更慢。这个趋势可以用测量确认，具体拐点在你的负载里，不在别人文章里。

## 九、版本差异

`ReentrantReadWriteLock` 和 `StampedLock` 的公开 API 从 JDK 8 到 21 没有变化，上面那些断言我在这三个版本上都跑过，结果一致。差异在这些地方：

- 常量名：JDK 8 的 `StampedLock` 源码里写标记叫 `WB`，17 / 21 的 `javap -constants` 出来是 `WBIT`，值都是 `0x80`。看源码对不上号时先想到这个。
- `StampedLock.validate` 内部的屏障：JDK 8 和 21 都是 `Unsafe.loadFence()`（9 之后 `Unsafe` 搬到了 `jdk.internal.misc`，方法名没变），语义一样——这一步是可见性保证的一部分，不只是比较。
- 虚拟线程：JDK 21 里 `synchronized` 会 pin 住载体线程（JEP 444），`ReentrantLock` 和 `StampedLock` 不会，它们挂起的是虚拟线程本身。所以在虚拟线程密集的服务里，读写锁比 `synchronized` 更"友好"。这条到 JDK 24（JEP 491）对 `synchronized` 才不再成立。

写完这篇我自己的判断是：这两个类不该按"谁快"排，而该按"你要表达什么"选。读写锁表达"有两类持有者，其中一类可以共存"；StampedLock 表达"在某一段时间里没人改过"。后者更弱，所以更便宜，也更容易用错。

---

_JUC 系列 07｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
