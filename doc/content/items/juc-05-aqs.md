# AQS：一个 int 状态位和一条排队链表

> 标签：JUC、AQS、锁实现

第一次读 `AbstractQueuedSynchronizer` 会觉得它没做什么：`acquire` 三行、`release` 五行，剩下全是 `for (;;)` 和 `compareAndSet`。真正难的是它每一个看起来多余的判断都在堵一个竞态——为什么入队后还要再试一次 `tryAcquire`，为什么唤醒要从 tail 往前找，为什么 park 之前必须先给前驱置一个状态位。

这篇按"状态位 → 队列 → 独占 → 共享 → 取消 → Condition → 自己写一把锁"的顺序走，最后单独说 JDK 17/21 里这套代码已经被重写过一遍，方法名全变了。所有结论都在 8u462、17.0.16、21.0.9 上跑过；源码结论是对着 `javap` 和 `src.zip` 核的。

## 一、它把"能不能进"和"进不去怎么办"分开

AQS 只做两件事：**管一个状态位**，**管一条排队线程的链表**。至于"什么算能进"，它留了几个钩子给子类：

| 钩子 | 独占/共享 | 谁来调 |
| --- | --- | --- |
| `tryAcquire(int)` | 独占 | `acquire` / `tryAcquireNanos` |
| `tryRelease(int)` | 独占 | `release` |
| `tryAcquireShared(int)` | 共享 | `acquireShared` |
| `tryReleaseShared(int)` | 共享 | `releaseShared` |
| `isHeldExclusively()` | 独占 | `ConditionObject` 里检查调用者是否持锁 |

`acquire` 是 `final` 的，子类改不了排队逻辑，只能改"判断"。这就是模板方法在这里的价值：`ReentrantLock`、`Semaphore`、`CountDownLatch`、`ReentrantReadWriteLock`、`ThreadPoolExecutor.Worker` 都复用了同一套排队代码，各自只写了十几行 `tryAcquire`。

顺带一句：别把 AQS 当公开 API 继承出去。JDK 自己全是"内部 `Sync` 类 + 外层包装"，`ReentrantLock` 的 `Sync` 就是 `private`/包级可见的，这样 `tryAcquire` 不会被外部实现，状态语义也不会被外人改。

## 二、state：语义由子类定，AQS 不管

```java
private volatile int state;
protected final int getState() { return state; }
protected final void setState(int newState) { state = newState; }
protected final boolean compareAndSetState(int expect, int update) { ... }
```

同一个 `int`，在不同子类里意思完全不同：

- `ReentrantLock`：重入次数，0 是空闲。
- `Semaphore`：剩余许可数。
- `CountDownLatch`：还没倒数的计数，0 表示放行。
- `ReentrantReadWriteLock`：高 16 位读锁计数，低 16 位写锁重入次数（07 篇）。
- `ThreadPoolExecutor.Worker`：0/1 表示这根工人线程是否被独占（用来做 `shutdown` 时的中断保护）。

32 位不够用时（比如需要 64 位计数）有 `AbstractQueuedLongSynchronizer`，算法一样，`state` 换成 `long`。所以"state 是锁计数"这种说法只在 `ReentrantLock` 里成立，读到别的子类要重新看语义。

`volatile` 保证可见性，`compareAndSetState` 保证"读-改-写"的原子性。注意 `setState` 是不带 CAS 的——它只允许在确定自己是唯一写者时用（比如已经持锁的线程改重入计数）。

## 三、队列：CLH 的变体，但已经不是 CLH 了

JDK 8 的 `Node`：

```java
static final class Node {
    static final Node SHARED = new Node();       // 共享模式的标记
    static final Node EXCLUSIVE = null;          // 独占模式的标记
    static final int CANCELLED =  1;             // 已取消
    static final int SIGNAL    = -1;             // 后继需要被唤醒
    static final int CONDITION = -2;             // 在 Condition 队列里
    static final int PROPAGATE = -3;             // 共享模式下继续传播
    volatile int waitStatus;
    volatile Node prev;
    volatile Node next;
    volatile Thread thread;
    Node nextWaiter;                             // 条件队列的链，或 SHARED 标记
}
```

原版 CLH 是"每个线程在自己的前驱节点上自旋"，优点是公平、无锁，缺点是**取消**几乎没法做：一个节点要退出，后面所有自旋的线程都得知道。AQS 改成显式双向链表 + "前驱置 SIGNAL 后 park"，换来两件事：节点可以被标记取消并跳过，以及能从 tail 反向扫描。

`head` 永远是哨兵，不存线程（`thread == null`）。`enq` 负责初始化：

```java
private Node enq(final Node node) {
    for (;;) {
        Node t = tail;
        if (t == null) {                       // 队列还没建
            if (compareAndSetHead(new Node()))
                tail = head;
        } else {
            node.prev = t;
            if (compareAndSetTail(t, node)) {
                t.next = node;
                return t;
            }
        }
    }
}
```

注意 `node.prev = t` 在 CAS 之前，`t.next = node` 在 CAS 之后。这个顺序决定了"从 tail 往前一定走得到，从 head 往后可能走不到"——后面 `unparkSuccessor` 反向扫描就是为了这个。

![AQS 的 state 与排队链表](assets/juc-05-aqs-queue.svg)

## 四、acquire：三行代码里的四个决定

```java
public final void acquire(int arg) {
    if (!tryAcquire(arg) &&
        acquireQueued(addWaiter(Node.EXCLUSIVE), arg))
        selfInterrupt();
}
```

**决定一：先试一次再排队。** 大多数情况下锁是空的，`tryAcquire` 一次 CAS 就结束，不进队列。这条快路径是 AQS 吞吐的来源，也是"非公平"的来源——后来者可以直接抢。

**决定二：入队用 CAS，失败才自旋。**

```java
private Node addWaiter(Node mode) {
    Node node = new Node(Thread.currentThread(), mode);
    Node pred = tail;
    if (pred != null) {
        node.prev = pred;
        if (compareAndSetTail(pred, node)) {
            pred.next = node;
            return node;
        }
    }
    enq(node);
    return node;
}
```

快速路径只尝试一次 CAS，失败就退到 `enq` 的 `for (;;)` 里重试。这和 `ConcurrentHashMap` 的"先试一次、失败再走慢路径"是同一个套路。

**决定三：排队期间反复重试 `tryAcquire`。**

```java
final boolean acquireQueued(final Node node, int arg) {
    boolean failed = true;
    try {
        boolean interrupted = false;
        for (;;) {
            final Node p = node.predecessor();
            if (p == head && tryAcquire(arg)) {      // 自己成了队首
                setHead(node);
                p.next = null;                        // help GC
                failed = false;
                return interrupted;
            }
            if (shouldParkAfterFailedAcquire(p, node) &&
                parkAndCheckInterrupt())
                interrupted = true;
        }
    } finally {
        if (failed) cancelAcquire(node);
    }
}
```

`p == head` 是"排队线程之间只有队首能抢"的条件，它保证了**队列内部**的先后；新来的线程仍可能在 `acquire` 的第一步 `tryAcquire` 里插队，那才是"非公平"的落点。`setHead(node)` 把自己变成新哨兵，同时把 `prev` 置空、`thread` 置空——老 head 就此断开。

**决定四：park 之前必须给前驱置 SIGNAL。**

```java
private static boolean shouldParkAfterFailedAcquire(Node pred, Node node) {
    int ws = pred.waitStatus;
    if (ws == Node.SIGNAL) return true;              // 前驱答应叫我了
    if (ws > 0) {                                    // 前驱取消了，往前跳
        do {
            node.prev = pred = pred.prev;
        } while (pred.waitStatus > 0);
        pred.next = node;
    } else {
        compareAndSetWaitStatus(pred, ws, Node.SIGNAL);   // 第一次进来：置位，返回 false
    }
    return false;
}
```

返回 `false` 意味着"别 park，再试一轮"。所以一个节点通常要转两圈才真正 park：第一圈置前驱 SIGNAL，第二圈看到 SIGNAL 才 park。这不是浪费——如果置位后立刻 park，而释放方在这两个动作之间已经把锁放掉并读了一次 `waitStatus`，那次唤醒就丢了。置位发生在 park 之前，释放方只要看到 SIGNAL 就一定会 `unpark`，即使你还没睡下去，`unpark` 也会留下许可（`LockSupport` 的语义），下一次 `park` 立即返回。

`parkAndCheckInterrupt()` 是 `LockSupport.park(this); return Thread.interrupted();`——它**清掉**中断标志，把结果交给 `acquireQueued` 累积到 `interrupted`，最后由 `acquire` 的 `selfInterrupt()` 补回去。这样"拿到锁"和"响应中断"两件事互不干扰：不打断获取，也不吞掉中断。

## 五、release：唤醒为什么要从 tail 往前找

```java
public final boolean release(int arg) {
    if (tryRelease(arg)) {
        Node h = head;
        if (h != null && h.waitStatus != 0)
            unparkSuccessor(h);
        return true;
    }
    return false;
}

private void unparkSuccessor(Node node) {
    int ws = node.waitStatus;
    if (ws < 0) compareAndSetWaitStatus(node, ws, 0);    // 清掉 SIGNAL
    Node s = node.next;
    if (s == null || s.waitStatus > 0) {                 // 后继为空或已取消
        s = null;
        for (Node t = tail; t != null && t != node; t = t.prev)
            if (t.waitStatus <= 0) s = t;                // 反向找第一个没取消的
    }
    if (s != null) LockSupport.unpark(s.thread);
}
```

反向扫描的理由在 `cancelAcquire` 的结尾（JDK 8 字节码，`148: aload_1 / 149: aload_1 / 150: putfield next`）：

```java
// ... 摘链的两个分支之后，无条件执行
node.next = node;        // 自链接：告诉并发的遍历者"从我往后不可信"
```

一个正在取消的节点会把 `next` 指向自己。这时从 head 往后遍历，遇到它就走不下去了；而 `prev` 链在入队时（CAS 之前）就已经接好，从 tail 往前一定能到 head。这是"单向链表不可靠时，用另一条方向兜底"的经典做法，`ConcurrentLinkedQueue` 的 `pred` 处理也是同一个思路。

还有一点：被唤醒的线程**不是直接拿到锁**，它回到 `acquireQueued` 的循环里再试一次 `tryAcquire`。中间这段时间锁可能已经被别人抢走了，所以它会重新 park。唤醒只是"通知"，不是"授予"。

## 六、共享模式：一次释放可能叫醒一串

`acquireShared` 的分支在 `tryAcquireShared` 的返回值上：`>= 0` 表示成功，负数是"还差几个"。

```java
private void setHeadAndPropagate(Node node, int propagate) {
    Node h = head;
    setHead(node);
    if (propagate > 0 || h == null || h.waitStatus < 0 ||
        (h = head) == null || h.waitStatus < 0) {
        Node s = node.next;
        if (s == null || s.isShared()) doReleaseShared();
    }
}
```

成功拿到共享状态之后，如果"还剩资源"（`propagate > 0`）或者队列处于 SIGNAL/PROPAGATE 状态，就继续叫下一个。`doReleaseShared` 在 head 上做三件事：`SIGNAL → 0` 并 unpark；`0 → PROPAGATE`；head 变了就重来。

`PROPAGATE` 这个状态专门用来堵一个窗口：`releaseShared` 连续两次调用，第一次把 head 的 SIGNAL 清了并唤醒，第二次看到 `waitStatus == 0` 就什么都没做——如果这时唤醒的线程还没跑到 `setHeadAndPropagate`，传播链就断了。把 0 改成 PROPAGATE，后续的 `acquireShared` 会看到"还有事情要传播"。

我写了一个最小共享同步器验证传播（`state` 0/1 的一次性闸门，四个线程 `acquireShared`，一次 `releaseShared`）：

```java
static class Latch extends AbstractQueuedSynchronizer {
    protected int tryAcquireShared(int ignore) { return getState() == 1 ? 1 : -1; }
    protected boolean tryReleaseShared(int ignore) { setState(1); return true; }
    void open() { releaseShared(1); }
}
```

```text
open 之前 getQueueLength=4 共享等待线程数=4
  waiter 0 通过闸门
  waiter 2 通过闸门
  waiter 1 通过闸门
  waiter 3 通过闸门
open 之后 getQueueLength=0
```

四个都通过了，打印先后不保证顺序（那是调度的事）。8、17、21 上都是这个结果。对比一下：独占锁的 `release` 只 `unpark` 一个，共享锁的 `releaseShared` 会沿链传播——`CountDownLatch` 和 `Semaphore` 靠的就是这一点。

## 七、取消：CANCELLED 节点怎么收拾

`cancelAcquire` 是 AQS 里最难读的一段，因为它要在不持锁的情况下改链表。步骤（JDK 8）：

1. `node.thread = null`，把线程引用断掉。
2. 顺着 `prev` 往前跳过所有已取消的前驱，接好 `node.prev`。
3. `node.waitStatus = CANCELLED`（`1`）。
4. 如果 `node == tail`：CAS 把 tail 退回到 `pred`，再把 `pred.next` 置空。
5. 否则如果 `pred != head` 且能把 `pred` 置成 SIGNAL：直接 `pred.next = node.next`，把自己从链上摘掉。
6. 剩下情况（前驱是 head，或者置 SIGNAL 失败）：`unparkSuccessor(node)`，让后继自己往前跳。

第 6 步的兜底很关键：前驱是 head 时不能直接改 `head.next`（head 可能正在被 `setHead` 换掉），只能叫醒后继让它自己走。

取消的节点不会被立刻摘干净，只标记状态，靠后续操作顺手清理：`shouldParkAfterFailedAcquire` 遇到 CANCELLED 前驱会往前跳并重接 `next`，`unparkSuccessor` 反向扫描时跳过它们。`getQueueLength()` 从 tail 沿 `prev` 数 `thread != null` 的节点——`cancelAcquire` 第一步就是把 `thread` 置空，所以取消的不算；但遍历时链表还在变，它终究是个估算值，别拿来做精确断言。

## 八、ConditionObject：第二条队列

`Condition` 不是"另一个锁"，它是**同一把锁上的另一条等待队列**。`ConditionObject` 内部用 `firstWaiter` / `lastWaiter` 串一条单链，链接字段复用 `Node.nextWaiter`，节点的 `waitStatus` 是 `CONDITION`。

`await` 的骨架（JDK 8）：

```java
public final void await() throws InterruptedException {
    if (Thread.interrupted()) throw new InterruptedException();
    Node node = addConditionWaiter();
    int savedState = fullyRelease(node);              // 一次放掉全部重入计数
    int interruptMode = 0;
    while (!isOnSyncQueue(node)) {
        LockSupport.park(this);
        if ((interruptMode = checkInterruptWhileWaiting(node)) != 0) break;
    }
    if (acquireQueued(node, savedState) && interruptMode != THROW_IE)
        interruptMode = REINTERRUPT;
    if (node.nextWaiter != null) unlinkCancelledWaiters();
    if (interruptMode != 0) reportInterruptAfterWait(interruptMode);
}
```

四件事值得单独说：

- **`fullyRelease` 放的是全部重入计数**，返回保存的 `state`。所以 `await` 期间锁是完全放开的，别的线程能进来——这是它和 `sleep` 的根本区别。醒来时 `acquireQueued(node, savedState)` 把 `savedState` 原样恢复。
- **`while (!isOnSyncQueue(node))` 的循环条件不是 `waitStatus`**，而是"这个节点有没有被搬到同步队列"。被 `signal` 搬走之后，循环退出，接着去抢锁。
- **中断有两种处理**：`checkInterruptWhileWaiting` 调 `transferAfterCancelledWait`，如果节点还在条件队列里，说明是"我在等的时候被打断"，CAS `CONDITION → 0` 并自己 `enq` 进同步队列，返回 `THROW_IE`（醒来后抛 `InterruptedException`）；如果节点已经在同步队列里，说明 `signal` 先到，返回 `REINTERRUPT`（醒来后补中断标志，不抛）。
- **`unlinkCancelledWaiters`** 清理条件队列里被取消的节点，只在 `nextWaiter != null` 时跑，避免每次都遍历。

`signal` 走 `doSignal` → `transferForSignal`：

```java
final boolean transferForSignal(Node node) {
    if (!compareAndSetWaitStatus(node, Node.CONDITION, 0)) return false;  // 已被取消
    Node p = enq(node);                       // 搬进同步队列，返回前驱
    int ws = p.waitStatus;
    if (ws > 0 || !compareAndSetWaitStatus(p, ws, Node.SIGNAL))
        LockSupport.unpark(node.thread);      // 前驱不可靠，自己叫醒它
    return true;
}
```

注意 `signal` 只是"搬家"，被搬过去的线程仍然要排一次队、重新 `tryAcquire`。所以"`signal` 之后条件一定成立"是错的——这也是所有 `Condition` 用法都必须写 `while` 的原因（06 篇）。

![await 与 signal 在两个队列之间的搬运](assets/juc-05-condition-transfer.svg)

## 九、自己写一把锁

把上面这些拼起来，一把非可重入互斥锁只要二十行核心代码：

```java
public class Mutex implements Lock, java.io.Serializable {
    private static class Sync extends AbstractQueuedSynchronizer {
        protected boolean isHeldExclusively() { return getState() == 1; }
        protected boolean tryAcquire(int acquires) {
            if (compareAndSetState(0, 1)) {
                setExclusiveOwnerThread(Thread.currentThread());
                return true;
            }
            return false;
        }
        protected boolean tryRelease(int releases) {
            if (getState() == 0) throw new IllegalMonitorStateException();
            setExclusiveOwnerThread(null);
            setState(0);
            return true;
        }
        Condition newCondition() { return new ConditionObject(); }
    }

    private final Sync sync = new Sync();
    public void lock()                { sync.acquire(1); }
    public boolean tryLock()          { return sync.tryAcquire(1); }
    public void unlock()              { sync.release(1); }
    public Condition newCondition()   { return sync.newCondition(); }
    public void lockInterruptibly() throws InterruptedException { sync.acquireInterruptibly(1); }
    public boolean tryLock(long t, TimeUnit u) throws InterruptedException {
        return sync.tryAcquireNanos(1, u.toNanos(t));
    }
}
```

`Lock` 接口要求的六个方法上面都在了；`isLocked`、`hasQueuedThreads` 这些不在接口里，照 `ReentrantLock` 的写法加就行。跑起来的结果（JDK 17，8 和 21 相同）：

```text
加锁后 counter=400000 期望=400000            // 8 线程 × 50000 次非原子自增
持锁期间 getQueueLength=3 hasQueuedThreads=true
全部释放后 getQueueLength=0
打断前 队列长度=1
lockInterruptibly 结果=InterruptedException catch 里 isInterrupted=false 打断后队列长度=0
tryLock(300ms) 结果=false 实际等了约 300ms
释放后 tryLock()=true
非可重入自锁：state=1 时再次 tryAcquire 返回 false 自身状态=WAITING
消费者求和=45                                // 用它自己的 Condition 做生产者-消费者
```

几行输出对应几个机制：

- `counter=400000` 说明 `acquire` / `release` 的互斥是完整的，`finally` 里的 `unlock` 也没有漏唤醒。
- `getQueueLength=3` 是三个真在排队的线程，`acquire` 一进来就 `addWaiter` 了。
- `lockInterruptibly` 被打断后队列长度归零，说明 `doAcquireInterruptibly` 在 `finally` 里调了 `cancelAcquire`，节点被标记并摘掉。
- `tryLock(300ms)` 返回 `false` 且真的等了 300ms，说明 `tryAcquireNanos` 不是"立刻返回"，它用的是 `LockSupport.parkNanos`。
- `自身状态=WAITING`：非可重入锁在 `state == 1` 时，同一线程再 `lock()` 也会入队 park——自己等自己。这正是 `ReentrantLock` 要在 `tryAcquire` 里判断 `getExclusiveOwnerThread() == currentThread()` 并 `state++` 的原因。

想要公平版，只在 `tryAcquire` 里加一个判断：

```java
protected boolean tryAcquire(int acquires) {
    if (getState() == 0 && !hasQueuedPredecessors() && compareAndSetState(0, 1)) {
        setExclusiveOwnerThread(Thread.currentThread());
        return true;
    }
    return false;
}
```

`hasQueuedPredecessors()` 在"队列非空且队首不是自己"时返回 true。加上它，五个线程按启动顺序排队，实测拿到锁的顺序就是 `0 1 2 3 4`（每次启动间隔 80ms，让入队顺序确定）。

## 十、JDK 17/21 里这套代码已经被重写了

这一点必须单独讲，因为网上绝大多数讲 AQS 的文章对着 JDK 8 的代码讲，而 17 以后源码里已经没有那些方法了。用 `javap` 对一下就知道：

```text
$ javap -p java.util.concurrent.locks.AbstractQueuedSynchronizer   # JDK 8u462
  private Node addWaiter(Node);
  final boolean acquireQueued(Node, int);
  private static boolean shouldParkAfterFailedAcquire(Node, Node);
  private void setHeadAndPropagate(Node, int);
  private void cancelAcquire(Node);
  final boolean transferForSignal(Node);

$ javap -p java.util.concurrent.locks.AbstractQueuedSynchronizer   # JDK 17.0.16 / 21.0.9
  final void enqueue(Node);
  final boolean isEnqueued(Node);
  private static void signalNext(Node);
  private static void signalNextIfShared(Node);
  final int acquire(Node, int, boolean, boolean, boolean, long);
  private int cancelAcquire(Node, boolean, boolean);
```

对应地：

- `Node` 变成抽象基类，字段是 `waiter` / `status`，三个子类 `ExclusiveNode`、`SharedNode`、`ConditionNode`；状态常量换成 `WAITING = 1`、`CANCELLED = 0x80000000`、`COND = 2`。取消态放在最高位（负数），于是 `status < 0` 就等价于"已取消"，1 和 2 这类小正数留给"等待中"和"在条件队列里"。
- 独占、共享、可中断、限时四条路径合并成一个 `acquire(node, arg, shared, interruptible, timed, time)`，`addWaiter` + `acquireQueued` 的活全在里面。
- 原来 `shouldParkAfterFailedAcquire` 里"跳过取消节点"的循环，换成独立的 `cleanQueue()`，从 tail 反向扫一遍，把取消节点摘掉并唤醒可能被重接的节点。
- 加了**自适应自旋**：被唤醒后不立刻 park，先自旋几轮，自旋窗口每 park 一次就翻倍。
- `ConditionObject` 里 `transferForSignal` / `transferAfterCancelledWait` / `isOnSyncQueue` 换成了 `enableWait` / `canReacquire` / `doSignal(ConditionNode, boolean)` 加 `enqueue(ConditionNode)`。

自旋那段的源码（JDK 17）是这样的：

```java
} else if (first && spins != 0) {
    --spins;                        // reduce unfairness on rewaits
    Thread.onSpinWait();
} else if (node.status == 0) {
    node.status = WAITING;
} else {
    spins = postSpins = (byte)((postSpins << 1) | 1);   // 每 park 一次，自旋窗口翻倍
    LockSupport.park(this);
```

`postSpins` 从 1 开始，每次 `park` 后左移加一，也就是 1、3、7、15…… 注释写得很直白：减少重新等待时的不公平。临界区很短时，被唤醒的线程自旋几轮就能拿到，省掉一次 park/unpark 的系统调用。

**行为没变，名字全变了。** 我在三个 JDK 上跑同一套自写锁、同一个共享闸门、同一段 `lockInterruptibly` 用例，输出一致；差异只在实现。所以读源码前先 `java -version`，再决定看哪一套。拿 `addWaiter` 去 17 的源码里搜，是搜不到的。

## 十一、几条别做的事

1. **不要在子类里自己 `park` / `unpark`。** `waitStatus` 是 AQS 和后继之间的约定，绕过它自己睡，唤醒一定丢。
2. **`tryAcquire` 里不要做阻塞操作。** 它是在"已经可能持有队列锁语义"的路径上被反复调用的，一次 IO 会把整个队列拖住。
3. **`tryAcquire` 抛异常要小心。** JDK 17 的 `acquire` 会 `catch (Throwable)` 后先 `cancelAcquire` 再抛（8 里靠 `finally` + `failed` 标志做同样的事），但状态位是否已经改脏，要你自己保证。
4. **`getQueueLength()` 是估算。** 它遍历时链表还在变，且不含已取消节点。用它做监控可以，做断言不行。
5. **`state` 的语义写进注释。** 读写锁那种高低位复用，不写清楚下一个人一定读错。

## 十二、收束

AQS 的复杂度不在算法，在竞态的边界：入队后要再试一次，是因为 CAS 入队和释放之间有个窗口；park 前要先置 SIGNAL，是因为唤醒可能发生在你睡下之前；唤醒要从 tail 反向找，是因为取消的节点会把 `next` 指向自己。每一条都能对应到一个具体的窗口，理解了这个，`acquire` 那三行就不再是黑盒。

下一篇回到使用者视角：`ReentrantLock` 怎么在 AQS 上加出公平、可重入、可中断和 `Condition`，以及那些用错的地方——`finally` 的位置、锁对象的选择、`if` 代替 `while`。

---

_JUC 系列 05｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
