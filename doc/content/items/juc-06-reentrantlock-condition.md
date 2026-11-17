# ReentrantLock 与 Condition：公平的代价、可重入的账本

> 标签：JUC、ReentrantLock、Condition

`ReentrantLock` 常被当成"更高级的 synchronized"，于是有人全项目替换，也有人坚持只用关键字。两种都不太对：它多出来的能力是有具体用途的，多出来的责任也是真的——`unlock` 漏一次，整条链路就卡死，而且卡死的地方看起来毫无关联。

这篇按"要不要用 → 两种实现 → 可重入 → 中断与超时 → Condition → 常见错误"走。所有输出都是在这台机器上跑出来的（8u462、17.0.16、21.0.9），源码结论对着 `javap` 和 `src.zip` 核过。

## 一、先决定要不要用它

`synchronized` 的能力边界很清楚：拿不到就等，等到天荒地老；不能超时，不能中断，不能"试一下就走"；一个对象只有一条等待队列，没法按条件分开唤醒。

`ReentrantLock` 补的正是这四件事：`tryLock()`、`tryLock(timeout)`、`lockInterruptibly()`、`newCondition()`。如果你的场景一条都不需要，`synchronized` 更省事——它不用 `finally`，也不会因为少写一行 `unlock` 把线程永久挂住。

现在还有一个更硬的理由：**虚拟线程**。JDK 21 上，虚拟线程在 `synchronized` 块里阻塞会 pin 住载体线程，我用 `-Djdk.tracePinnedThreads=full` 抓到了现场：

```text
VirtualThread[#28,vt-monitor]/runnable@ForkJoinPool-1-worker-1 reason:MONITOR
    java.base/java.lang.VirtualThread$VThreadContinuation.onPinned(VirtualThread.java:199)
    java.base/java.lang.VirtualThread.parkNanos(VirtualThread.java:635)
    T10$1.run(T10.java:13) <== monitors:1
```

同一份程序里，另一个虚拟线程用 `ReentrantLock` 做同样的事（持锁后 `sleep`），没有任何 pin 报告。原因很直接：`ReentrantLock` 阻塞在 `LockSupport.park` 上，虚拟线程可以被卸载；`synchronized` 的 monitor 记在载体线程的栈帧里，卸载不了。更新的 JDK（JEP 491）已经在移除这个限制，但只要你跑在 21 上，这就是选 `ReentrantLock` 的实在理由，而不是"性能更好"。

## 二、结构：一个 state，两个 Sync

`ReentrantLock` 自己几乎没有逻辑，全在内部类：

```java
public class ReentrantLock implements Lock, java.io.Serializable {
    abstract static class Sync extends AbstractQueuedSynchronizer { ... }
    static final class NonfairSync extends Sync { ... }
    static final class FairSync extends Sync { ... }
    private final Sync sync;      // 构造时按 fair 参数二选一
}
```

`state` 在这里的语义是**重入次数**，持有者在 `AbstractOwnableSynchronizer.exclusiveOwnerThread` 里（AQS 的父类，就一个字段加读写方法）。

![ReentrantLock 的结构与两条 tryAcquire 路径](assets/juc-06-lock-paths.svg)

非公平版的 `lock()` 先抢一次，抢不到才走 AQS 的排队：

```java
final void lock() {
    if (compareAndSetState(0, 1))          // JDK 8：先直接 CAS
        setExclusiveOwnerThread(Thread.currentThread());
    else
        acquire(1);
}
```

`acquire(1)` 会调到 `tryAcquire`，非公平版的实现是 `nonfairTryAcquire`：

```java
final boolean nonfairTryAcquire(int acquires) {
    final Thread current = Thread.currentThread();
    int c = getState();
    if (c == 0) {
        if (compareAndSetState(0, acquires)) {     // 又是直接 CAS，不看队列
            setExclusiveOwnerThread(current);
            return true;
        }
    } else if (current == getExclusiveOwnerThread()) {
        int nextc = c + acquires;                  // 重入
        if (nextc < 0) throw new Error("Maximum lock count exceeded");
        setState(nextc);
        return true;
    }
    return false;
}
```

公平版只差第一步：

```java
protected final boolean tryAcquire(int acquires) {
    final Thread current = Thread.currentThread();
    int c = getState();
    if (c == 0) {
        if (!hasQueuedPredecessors() && compareAndSetState(0, acquires)) {
            setExclusiveOwnerThread(current);
            return true;
        }
    } else if (current == getExclusiveOwnerThread()) {
        int nextc = c + acquires;
        if (nextc < 0) throw new Error("Maximum lock count exceeded");
        setState(nextc);
        return true;
    }
    return false;
}
```

`hasQueuedPredecessors()` 在"队列非空且队首不是当前线程"时返回 true。就这一个判断，决定了"锁空出来的瞬间，是排队最久的那个先进，还是刚好跑到这行代码的那个先进"。

它贵在哪也值得说清：这个方法要读 `head`、读 `h.next`、再读队首节点的 `thread`，三个 `volatile` 读，而且每次 `lock()` 尝试都会走一遍——包括那些注定失败的尝试。非公平版在同样的位置只做一次 CAS。所以公平锁的开销不是"多了一个 if"，是"每次抢锁都多三次跨核可见性读取"。

顺带记一个版本差异：JDK 17/21 的源码把首次尝试抽成了 `initialTryLock()`，`lock()` 变成 `if (!initialTryLock()) acquire(1);`，公平版在 `initialTryLock` 里查的是 `hasQueuedThreads()`。语义一致，方法名不同（05 篇第十节）。

## 三、公平的代价

非公平的代价是**可能饿死**：队首线程被唤醒、还没抢到 CPU，一个新来的线程直接把锁 CAS 走了，队首回去继续 park。连续几次之后，队首的等待时间就没上限了。公平锁把这条路堵掉，代价是每次 `lock()` 多一次队列读取，以及"每次都要唤醒再排队"的上下文切换。

实测里有个反直觉的结果：六个线程按固定间隔依次入队，公平锁和非公平锁拿到锁的顺序**都是** `0 1 2 3 4 5`。

```text
非公平锁的获取顺序 = 0 1 2 3 4 5
公平锁的获取顺序 = 0 1 2 3 4 5
```

原因是这个场景里没有"新来的竞争者"：锁释放时队列已经排好，被唤醒的队首 CAS 必然成功，非公平和公平走的是同一条路。我另外试过让一个新线程卡在 `lock()` 上、在主线程 `unlock()` 前 5ms 启动，50 轮里一次也没抓到插队窗口——这个窗口本来就很窄，抓不到不代表不存在，只说明**"非公平"不等于"一定乱序"**，它只是不保证。

真正能确定的行为差异在 `tryLock()` 上，而且有点反直觉：

- `tryLock()` 调的是 `sync.tryLock()`（JDK 8 里是 `nonfairTryAcquire(1)`），**公平锁也一样**。它在锁空出来的瞬间可以插队，这是设计上允许的：你明确说了"试一下，不排队"。
- `tryLock(timeout, unit)` 走 `tryAcquireNanos` → `tryAcquire`，**会**按公平性排队。实测在公平锁上：主线程持锁、三个线程排队（`getQueueLength=3`），第四个线程调 `tryLock(500ms)` 后队列长度变成 4，直到主线程 `unlock()` 它才成功。

所以"我用了公平锁，所以没有人能插队"是错的。要严格 FIFO，只能用 `lock()`，并且不能有 `tryLock()`。

取舍上我的看法是：默认用非公平，只有在"排队时长本身是 SLA"（比如按请求计费的后台任务，不能让某个大任务无限延后）时才开公平。公平锁的吞吐损失在高竞争下是实打实的，但更难量化的是它带来的方差下降——这个我没法给你一个数字，只能说它把"最坏等待时间"从无界变成了可估。

## 四、可重入：账本要对得上

可重入不是锦上添花，是刚需：父方法持锁调用子方法，子方法也要锁；回调、递归、模板方法都会碰到。`ReentrantLock` 用 `state` 记账：

```text
第 1 次 lock holdCount=1
第 2 次 lock holdCount=2 isHeldByCurrentThread=true
unlock 1 次 holdCount=1 isLocked=true
非持有者 unlock -> IllegalMonitorStateException
```

`unlock()` 调 `tryRelease`，`state - 1`，减到 0 才真正释放并唤醒后继。所以**加了几次就要解几次**，少解一次锁永远不释放，多解一次抛 `IllegalMonitorStateException`。

`isHeldByCurrentThread()` 和 `getHoldCount()` 是排查这类问题最直接的工具：线程 dump 里看到一个线程卡在自己的锁上，`getHoldCount()` 是 1 而不是 0，基本就是某条路径上漏了 `unlock`。

## 五、三种加锁方式，三种中断语义

| 方法 | 排队吗 | 能被打断吗 | 典型用途 |
| --- | --- | --- | --- |
| `lock()` | 排 | 不响应（拿到锁后补标志） | 绝大多数场景 |
| `lockInterruptibly()` | 排 | 响应，抛 `InterruptedException` | 可取消的后台任务 |
| `tryLock()` | 不排 | 不阻塞，没有中断问题 | 定时任务防重入、避免死锁 |
| `tryLock(t, unit)` | 排 | 响应 | 有超时预算的调用 |

实测（JDK 17）：

```text
打断前 队列长度=1
lockInterruptibly 结果=InterruptedException catch 里 isInterrupted=false 打断后队列长度=0
tryLock(300ms) 结果=false 实际等了约 300ms
```

两行输出说明两件事。第一，`lockInterruptibly` 被打断时，AQS 的 `doAcquireInterruptibly` 会在 `finally` 里 `cancelAcquire(node)`，然后异常才抛给调用方，所以队列长度归零——节点没有留在链表里当垃圾。第二，`tryLock(300ms)` 不是"立刻返回 false"，它真的用 `LockSupport.parkNanos` 等了 300ms，等不到才返回。

`catch` 里 `isInterrupted=false` 是 `InterruptedException` 的通用语义：抛出时清标志。要继续跑就自己 `Thread.currentThread().interrupt()` 补回去（04 篇）。

`lock()` 那条"不响应"也要说清：它不是"忽略中断"，而是"先把锁拿到，再把中断还给你"。实测：

```text
被打断后仍在排队：WAITING 队列长度=1
拿到锁之后 isInterrupted=true
```

线程在队列里被 `interrupt()` 之后状态还是 `WAITING`，队列长度也没变——它没有被摘出去。等主线程 `unlock()`，它拿到锁，`isInterrupted()` 是 true。这个"补标志"的动作就是 `acquire` 最后那句 `selfInterrupt()`：`parkAndCheckInterrupt` 把标志清掉记下来，`acquireQueued` 返回 true，`acquire` 再补回去。所以用 `lock()` 时，中断要自己在临界区里检查，别指望它抛异常。

## 六、Condition：一把锁上的多条队列

`Condition` 解决的问题是"等的东西不是同一件事"。用 `synchronized` + `wait/notifyAll` 时，一个对象只有一条等待队列，生产者等"有空位"、消费者等"有数据"，都挤在一条队列里，`notifyAll` 只能全叫醒，让大多数人失望地回去睡。

`lock.newCondition()` 每次给一条独立队列，`await` 只挂到自己那条，`signal` 只从自己那条搬一个。

实测几件事，都能对上源码：

```text
awaiter 状态=WAITING 此刻锁被持有吗=false
await 之后别的线程能拿到锁：isLocked=true holdCount=1
signal 之后 awaiter 状态=WAITING 它还在等这把锁 hasQueuedThreads=true
awaiter 醒来后 holdCount 恢复成 2：true
await 被中断 -> InterruptedException，catch 中 isInterrupted=false
不持锁 signal -> IllegalMonitorStateException
只 signal ca 之后被唤醒的 = 'A'（A 已醒，B 仍在等）
再 signal cb 之后 = 'AB'
```

逐条对应：

- 第一行：`await` 会 `fullyRelease`，把**全部重入计数**一次放掉（测试里 awaiter 故意 `lock()` 了两次），所以锁真的空了，`isLocked` 是 false。
- 第二行：另一根线程随即拿到了锁（`holdCount=1`），说明 `await` 放开的不是"一层"，是全部。
- 第三行：`signal` 之后被唤醒的线程状态还是 `WAITING`，`hasQueuedThreads()` 是 true——它被搬进了同步队列，正在排队抢锁，还没从 `await` 返回。
- 第四行：醒来后 `holdCount` 恢复成 2，`acquireQueued(node, savedState)` 把保存的 `state` 还回去了。
- 最后两行：`ca` 和 `cb` 是两条独立队列，`signal` 只搬自己那条。

有界缓冲区的完整写法（`put` / `take` 放在同一个类里，`q` 和两个 `Condition` 是字段）：

```java
private final ReentrantLock lock = new ReentrantLock();
private final Condition notFull = lock.newCondition();
private final Condition notEmpty = lock.newCondition();
private final ArrayDeque<Integer> q = new ArrayDeque<>();
private final int cap = 3;

void put(int item) throws InterruptedException {
    lock.lock();
    try {
        while (q.size() == cap) notFull.await();
        q.addLast(item);
        notEmpty.signal();
    } finally {
        lock.unlock();
    }
}

int take() throws InterruptedException {
    lock.lock();
    try {
        while (q.isEmpty()) notEmpty.await();
        int item = q.pollFirst();
        notFull.signal();
        return item;
    } finally {
        lock.unlock();
    }
}
```

跑 20 个元素、容量 3 的结果：

```text
消费者求和=190（期望 190）缓冲区峰值=3
```

和 `synchronized` 版本的 `while` 循环一样，`while` 不能换成 `if`。三个理由，每一个都独立成立：

1. `signal` 只是"搬家"，不保证条件成立。被唤醒的线程从 `await` 返回时，缓冲区可能已经被别的线程抢空了。
2. 用同一个 `Condition` 等不同条件时（比如生产者和消费者共用一个），`signal` 可能叫醒的是"条件不满足"的那一方。
3. `await` 允许虚假唤醒（JVM 层面），虽然实践中很少见，但规范允许。

`signal` 和 `signalAll` 的选择：一条 `Condition` 上如果有多个线程在等同一种条件，`signal` 只搬队首那个，够用；如果多个条件混在一条队列里（比如上面第 2 条的情况），就只能 `signalAll`，代价是"惊群"——全叫醒，大部分再睡回去。

`Condition` 还有几个不常用但值得知道的接口：`awaitUninterruptibly()` 忽略中断（醒来后再补标志），适合"这一步必须等完"的收尾逻辑；`awaitNanos(n)` 返回剩余时间，可以放进循环里做总预算；`hasWaiters()` / `getWaitQueueLength()` 是 `protected` 的，只有 `ConditionObject` 的子类能调——想拿它做监控（"有多少线程卡在 notEmpty 上"）得自己包一层，或者干脆用 `getQueueLength()` 加线程栈判断。

![一把锁两条队列的有界缓冲区](assets/juc-06-bounded-buffer.svg)

## 七、几个反复出现的错

**1. 忘了 `unlock`。** 只在成功路径上解锁，异常路径就漏了。必须 `try/finally`。

**2. `finally` 的位置写错。** 这个比第 1 条更隐蔽：

```java
try {
    lock.lockInterruptibly();     // 这里可能抛 InterruptedException
    doWork();
} finally {
    lock.unlock();                // 没拿到锁也解锁
}
```

如果 `lockInterruptibly()` 抛了 `InterruptedException`，`finally` 里的 `unlock()` 会抛 `IllegalMonitorStateException`，把原本的异常换掉——日志里看到的是"当前线程不是持有者"，而真正的原因（被中断）消失了。实测输出：

```text
catch 到 InterruptedException
finally 里 unlock 抛 IllegalMonitorStateException（盖掉了原异常）
```

正确写法是把 `lock()` 放在 `try` 之前：

```java
lock.lock();
try {
    doWork();
} finally {
    lock.unlock();
}
```

**3. 锁对象选错。** 两个最常见的：

```text
两个 "lock" 字面量是同一个对象=true
Integer.valueOf(100) == Integer.valueOf(100) -> true
Integer.valueOf(1000) == Integer.valueOf(1000) -> false
```

字符串字面量在常量池里是同一个对象，`Integer` 在 -128~127 有缓存。用 `synchronized ("lock")` 或 `synchronized (Integer.valueOf(100))`，等于和全进程所有用同一个字面量的代码共用一把锁——包括你没写过的依赖。这类锁的争用会以"莫名其妙变慢"的形式出现，dump 里能看到一堆线程在等一个字符串。

用 `private static final Object LOCK = new Object();`，并且别把它暴露成 `public`。

**4. 锁的是字段，字段被重新赋值。** `synchronized (this.lock)` 锁的是"当时那个对象"。如果 `this.lock` 中途被换成新对象，后来的线程锁的是新对象，和之前的线程互不相干：

```text
锁新对象没被旧锁挡住，等了 0ms
```

`ReentrantLock` 用 `final` 字段就没这个问题（`private final ReentrantLock lock = new ReentrantLock();`），因为锁对象永远不变。

**5. 在锁里做 IO 或远程调用。** 锁的粒度是"临界区"，一次 200ms 的 RPC 会把所有等锁的线程一起拖住。这类代码应该先算好数据、再进锁更新状态。

**6. 锁顺序不一致。** 线程 A 先锁 `x` 再锁 `y`，线程 B 先 `y` 再 `x`，高并发下必然死锁。`tryLock(timeout)` 是唯一能自己走出来的办法：拿不到第二把就放弃并释放第一把。

**7. `Condition` 和锁不匹配。** `Condition` 只能配创建它的那把锁。拿 `lockA.newCondition()` 在 `lockB` 保护下 `await`，抛 `IllegalMonitorStateException`——因为它检查的是创建它的那个 AQS 的 `isHeldExclusively()`。

**8. `tryLock()` 成功后忘了 `unlock`。**

```java
if (lock.tryLock()) {
    try { doWork(); } finally { lock.unlock(); }    // 这个 finally 不能省
}
```

**9. 以为它更快。** 现代 JDK 上两者的吞吐在同一量级，`synchronized` 还有偏向锁/锁消除（JDK 8/17）这类优化。选 `ReentrantLock` 的理由是**功能**（超时、中断、多条件队列、公平），不是速度。反过来，在 JDK 21 的虚拟线程里，`synchronized` 的 pin 问题反而是个实在的性能理由，这属于"版本相关"的取舍，不是永恒结论。

**10. 同一份数据用两种锁保护。** 一半代码 `synchronized (this)`，另一半 `lock.lock()`，两把锁互不相干，等于没有互斥。这种错误在重构中途最常见——老方法没改完，新方法已经上线。改的时候要按"这份状态由谁保护"整体替换，不能逐个方法改。

## 八、收束

`ReentrantLock` 的复杂度不在锁本身，在"账要记清"：重入几次就解几次，`lock` 在 `try` 之外，锁对象用 `final` 且不暴露，`Condition` 只用自己那把锁的，`await` 一律配 `while`。

公平与非公平只差一行 `hasQueuedPredecessors`，代价是每次加锁多一次队列读取，收益是把最坏等待时间从无界变成可估。默认不开，需要时再开。

下一篇换 `ReadWriteLock`：读写分离怎么在一个 `int` 里塞两种计数，锁降级为什么只能降不能升。

---

_JUC 系列 06｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
