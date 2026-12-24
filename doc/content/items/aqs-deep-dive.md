# AQS 源码级解析：state、同步队列、waitStatus、共享模式与 Condition

> 归档自 `drizzlepal-tech-blog` | 标签：Java、并发、AQS、ReentrantLock、Condition、Semaphore

ReentrantLock、Semaphore、CountDownLatch、ReentrantReadWriteLock、线程池里的 Worker……这些看上去毫不相干的工具，背后是同一个骨架：AbstractQueuedSynchronizer（AQS）。理解了 AQS，JUC 里一大半同步器就都能「一眼看穿」。这篇文章回答：AQS 的核心结构是什么？state 和 waitStatus 各管什么？抢不到锁的线程怎么排队、怎么挂起、怎么被唤醒？独占模式与共享模式有什么区别？条件队列和同步队列是什么关系？怎么基于 AQS 自己写一个同步器？

系列：Java 并发（JUC）系列 · 第 4 篇

版本说明：下文源码思路基于 JDK 8 的经典实现，便于理解原理。JDK 17 起 AQS 内部做过较大重构（字段、状态位的管理方式有变化），但「state + 队列 + 钩子方法」的整体模型不变。细节以所用 JDK 源码为准。

## 一、设计思想：模板方法

AQS 把同步器里复杂又通用的部分封装好，把「怎么算获取成功」留给子类：

| 谁负责 | 内容 |
|--------|------|
| AQS | 排队、阻塞（park）、唤醒（unpark）、中断、超时、条件队列 |
| 子类 | 通过钩子方法定义「同步状态（state）的获取与释放规则」 |

| 模式 | 子类要实现的钩子方法 |
|------|---------------------|
| 独占 | `tryAcquire`、`tryRelease`、`isHeldExclusively` |
| 共享 | `tryAcquireShared`、`tryReleaseShared` |

这样每种同步器只需要几十行代码，就能得到完整的排队、阻塞、唤醒能力。

## 二、核心结构

```
AbstractQueuedSynchronizer
 ├── volatile int state            同步状态（含义由子类定义）
 ├── Node head / tail              同步队列（双向链表，CLH 的变体）
 └── Node
      ├── Thread thread            等待的线程
      ├── Node prev / next         双向链表指针
      ├── volatile int waitStatus  节点状态
      └── Node nextWaiter          条件队列里的下一个节点 / 标识共享或独占
```

同步队列：`head（哨兵 / 当前持锁者）` ⇄ `A` ⇄ `B` ⇄ `C（tail）`，竞争锁的线程。

条件队列：`firstWaiter` → `W1` → `W2` → `lastWaiter`，`await` 的线程（单向链表）。

AQS 里有四处核心的 CAS：`compareAndSetState`（抢锁）、`compareAndSetTail`（并发入队）、`compareAndSetHead`（初始化哨兵）、`compareAndSetWaitStatus`（改节点状态）。CAS 是更底层的原语，AQS 是建立在它之上的框架（CAS 详见本系列第 2 篇）。

![AQS 核心结构：state、head/tail 队列与 Node](assets/aqs-01-core-structure.drawio.svg)

## 三、state：由子类定义含义

state 只是一个由 CAS 保护的 volatile int，AQS 完全不关心它代表什么：

| 同步器 | state 的含义 |
|--------|-------------|
| ReentrantLock | 0 未持有，≥1 表示被持有，数值是重入次数 |
| Semaphore | 剩余许可数 |
| CountDownLatch | 剩余计数，减到 0 后放行所有等待者（一次性） |
| ReentrantReadWriteLock | 高 16 位是读锁持有数，低 16 位是写锁重入数 |
| ThreadPoolExecutor.Worker | 0 未锁定，1 已锁定（-1 表示尚未启动，禁止中断） |

同样是一个 int，对 ReentrantLock 是计数器，对 Semaphore 是资源数量，对读写锁是拆成两半的复合状态。

## 四、waitStatus：节点自己的状态

注意区分两个「状态」：

| 维度 | state | waitStatus |
|------|-------|------------|
| 数量 | 整个 AQS 一个 | 队列里每个 Node 一个 |
| 描述什么 | 同步资源的状态（锁有没有被占） | 等待线程的状态（要不要唤醒后继、是否已取消） |
| 谁定义含义 | 子类，各不相同 | AQS，统一 |

| 值 | 名称 | 含义 |
|----|------|------|
| 0 | 初始 | 新入队的节点，或后继没有登记过唤醒需求 |
| -1 | SIGNAL | 后继节点正在或即将挂起，本节点释放或取消时必须唤醒后继 |
| 1 | CANCELLED | 因超时或中断取消，唯一大于 0 的值，会被跳过和清理 |
| -2 | CONDITION | 节点在条件队列中等待 |
| -3 | PROPAGATE | 共享模式下，释放操作需要继续向后传播 |

SIGNAL 最容易理解反：

```text
head(持锁，运行中) ⇄ A ⇄ B ⇄ C
        ↑
   head.waitStatus = SIGNAL
```

意思：head 释放锁时，有义务把后面的 A 叫醒。

SIGNAL 记录在前驱节点上，表示「我有义务唤醒我的后继」，而不是「我自己要被唤醒」。所以线程在挂起之前，必须先把前驱的状态设为 SIGNAL，否则会丢失唤醒：

B 直接挂起，但前驱 A 不知道有人在等。A 释放时看到 waitStatus == 0，认为没人需要唤醒，直接走了。→ B 永远睡下去。

「先登记，后睡觉」，这就是 `shouldParkAfterFailedAcquire` 的作用。

运行中的线程对应什么节点：

拿到锁、正在运行的线程，它的节点就是同步队列的 head（thread 字段被置 null，只是占位）。它的 waitStatus 通常是 0（后面没人等）或 SIGNAL（后面有线程已登记并挂起）。不会是 CANCELLED，也不会是 CONDITION。第一个直接抢到锁的线程，甚至根本不会进入队列。

![waitStatus 节点状态与 SIGNAL 的含义](assets/aqs-02-waitStatus-states.drawio.svg)

## 五、独占模式：加锁与解锁

### 1. 加锁 acquire

```java
public final void acquire(int arg) {
    if (!tryAcquire(arg) &&                                // ① 先尝试直接获取（子类的钩子）
        acquireQueued(addWaiter(Node.EXCLUSIVE), arg))     // ② 失败：入队 + 排队等待
        selfInterrupt();                                   // ③ 等待期间被中断过，补上中断标记
}
```

入队 `addWaiter`：

1. 创建 Node（当前线程）
2. `node.prev = tail`
3. CAS 把 `tail` 设为 `node`；失败就进入 `enq` 循环重试，队列为空时先 CAS 创建哨兵 `head`
4. `pred.next = node`

一个重要细节：先设置 `node.prev`，CAS 成功后才设置 `pred.next`。中间有个窗口 `next` 还没连上，所以唤醒后继时，必要时要从 `tail` 往前遍历，`prev` 才是可靠的。

排队循环 `acquireQueued`：

```java
for (;;) {
    Node p = node.predecessor();
    if (p == head && tryAcquire(arg)) {         // 只有排在队首（前驱是 head）才有资格抢
        setHead(node);                          // 抢到了：自己成为新的 head
        p.next = null;                          // 旧 head 出队，帮助 GC
        return interrupted;
    }
    if (shouldParkAfterFailedAcquire(p, node) && // 把前驱设为 SIGNAL，确认可以安心睡
        parkAndCheckInterrupt())                 // LockSupport.park 挂起，醒来后检查中断
        interrupted = true;
}
```

`shouldParkAfterFailedAcquire` 的逻辑：

| 前驱状态 | 处理 |
|----------|------|
| SIGNAL | 可以挂起 |
| CANCELLED（> 0） | 跳过已取消的节点，往前找一个有效前驱 |
| 其他 | CAS 把前驱设为 SIGNAL，返回 false，外层再循环一次（再抢一次锁，再确认），避免设置 SIGNAL 的间隙里前驱刚好释放了锁 |

### 2. 解锁 release

```java
public final boolean release(int arg) {
    if (tryRelease(arg)) {                        // 子类：state 减到 0 才算彻底释放
        Node h = head;
        if (h != null && h.waitStatus != 0)       // 不为 0 说明后继登记过需要唤醒
            unparkSuccessor(h);
        return true;
    }
    return false;
}
```

`unparkSuccessor` 先把 `head` 的状态清零，再找后继：如果 `next` 为空或已取消，就从 `tail` 向前找离 `head` 最近的有效节点，然后 `LockSupport.unpark`。被唤醒的线程回到 `acquireQueued` 的循环里重新尝试获取。

只唤醒一个后继，避免所有等待线程同时被唤醒、再次竞争（惊群）。

### 3. 以 ReentrantLock 串起来

```java
// 非公平锁 lock()
final void lock() {
    if (compareAndSetState(0, 1))                  // 先插队抢一次
        setExclusiveOwnerThread(Thread.currentThread());
    else
        acquire(1);                                // 抢不到，走标准流程
}

// 非公平 tryAcquire
final boolean nonfairTryAcquire(int acquires) {
    Thread current = Thread.currentThread();
    int c = getState();
    if (c == 0) {
        if (compareAndSetState(0, acquires)) {     // 没人持有：CAS 抢
            setExclusiveOwnerThread(current);
            return true;
        }
    } else if (current == getExclusiveOwnerThread()) {   // 持有者是自己：重入
        setState(c + acquires);                    // 不需要 CAS，只有持有者能改
        return true;
    }
    return false;
}

// tryRelease：只有减到 0 才真正释放并唤醒后继
protected final boolean tryRelease(int releases) {
    int c = getState() - releases;
    if (Thread.currentThread() != getExclusiveOwnerThread())
        throw new IllegalMonitorStateException();
    boolean free = (c == 0);
    if (free) setExclusiveOwnerThread(null);
    setState(c);
    return free;
}
```

公平锁与非公平锁的区别：公平锁的 `tryAcquire` 多一个判断 `!hasQueuedPredecessors()`，队列里有人在等就不抢，老老实实排队，也不做 `lock()` 开头那次插队 CAS。非公平锁吞吐更高，代价是队列里的线程可能饥饿。

![独占模式加锁流程：tryAcquire、addWaiter、acquireQueued、park](assets/aqs-03-exclusive-acquire.drawio.svg)

## 六、共享模式

### 1. 与独占模式的区别

| 对比项 | 独占 | 共享 |
|--------|------|------|
| 同时持有的线程数 | 1 个 | 多个 |
| 钩子方法 | `tryAcquire` / `tryRelease` | `tryAcquireShared` / `tryReleaseShared` |
| 钩子返回值 | `boolean` | `tryAcquireShared` 返回 `int`：负数失败，0 成功但无剩余，正数成功且还有剩余 |
| 持有者线程 | 有 `exclusiveOwnerThread` | 没有，任何线程都可以释放 |
| 唤醒后继 | 只唤醒一个 | 获取成功后继续往后传播 |
| 代表 | ReentrantLock、写锁 | Semaphore、CountDownLatch、读锁 |

### 2. 传播（Propagate）

独占模式释放一次只需要唤醒一个后继；共享模式不是：`Semaphore.release(3)` 一次加三个许可，队列里可能有多个线程都能通过；`CountDownLatch` 归零时要唤醒所有等待者。

所以共享模式里，一个线程获取成功后，要把「唤醒」像接力一样继续往后传：

`setHeadAndPropagate`：

1. 把自己设为新 `head`
2. 如果 `tryAcquireShared` 返回值 > 0（还有剩余资源），并且后继是共享节点，就继续唤醒下一个（`doReleaseShared`）

`PROPAGATE` 状态解决的是并发释放时的信号丢失：线程 1 释放并唤醒了后继 B，B 还没来得及成为新 `head`，线程 2 又释放，此时 `head` 状态为 0，它以为没人要唤醒就走了，这次释放的信号就丢了。`doReleaseShared` 在 `head` 状态为 0 时 CAS 成 `PROPAGATE` 留下记号，B 成为新 `head` 时看到旧 `head` 的状态为负数，就知道「我获取期间有人释放过」，继续往后传播。（JDK 后续版本的实现里这块有重新设计，以所用版本源码为准。）

### 3. 共享模式的使用场景

| 工具 | 用法 |
|------|------|
| Semaphore | 限制并发数，state 是许可数 |
| CountDownLatch | 等待一组事件，state 是剩余计数，归零后放行所有等待者 |
| ReentrantReadWriteLock 的读锁 | 多个读线程并行，读读不互斥 |

注意几个常见混淆：

- 共享不等于可重入：共享描述「不同线程能否同时持有」，可重入描述「同一线程能否重复获取」。Semaphore 是共享但不可重入（同一线程连续 `acquire` 两次会消耗两个许可）；读锁是共享且可重入；`StampedLock` 是独占且不可重入。
- `CyclicBarrier` 基于 `ReentrantLock` + `Condition`，`Phaser` 自己用 CAS 管理状态，都不直接用 AQS 的共享模式。

![共享模式传播：获取成功后继续往后唤醒](assets/aqs-04-shared-propagate.drawio.svg)

## 七、条件队列：Condition

### 1. 两个队列的分工

| | 同步队列 | 条件队列 |
|--|----------|----------|
| 属于谁 | AQS 本身（`head`、`tail`） | 每个 `ConditionObject` |
| 数量 | 一个 | 一把锁可以有多个 |
| 链表 | 双向 | 单向（靠 `nextWaiter`） |
| 存什么线程 | 等锁的 | 拿到过锁、因条件不满足主动 `await` 的（此时已释放锁） |
| 节点状态 | 0、SIGNAL、CANCELLED、PROPAGATE | CONDITION |
| 线程安全靠 | CAS | 调用者持有 AQS 独占锁（互斥保证） |

`ConditionObject` 是 AQS 的内部类，条件队列自己不做并发保护，完全依赖「持有锁」。所以 `await`、`signal` 必须先持有锁，否则抛 `IllegalMonitorStateException`：AQS 靠子类实现的 `isHeldExclusively()` 判断当前线程是否是独占持有者。因此只有独占模式的同步器才能用 `Condition`，且子类必须实现 `isHeldExclusively()`（默认实现直接抛异常）。读写锁的读锁调用 `newCondition()` 会抛 `UnsupportedOperationException`。

### 2. await 与 signal 的流程

`await()`：

1. 创建节点（`waitStatus = CONDITION`），加入条件队列
2. 完全释放锁（含全部重入层数，并记下重入次数）
3. `park` 挂起
4. 被 `signal` 转移到同步队列后，重新排队抢锁
5. 抢到锁后恢复原来的重入次数，从 `await` 返回

`signal()`：

1. 检查 `isHeldExclusively()`
2. 取条件队列的第一个节点
3. CAS 把 `waitStatus` 从 `CONDITION` 改为 0，加入同步队列尾部，前驱设为 `SIGNAL`

条件队列的节点 ──signal──→ 同步队列的节点 ──轮到它且抢到锁──→ 从 `await` 返回

`signal()` 不会让线程立刻运行。它只是把节点从条件队列「搬」到同步队列，调用 `signal` 的线程仍持有锁、继续执行，要等它 `unlock()` 之后，被搬过去的线程才有机会拿到锁。没有线程在等时调用 `signal`，什么也不会发生，通知也不会被保留，所以要用条件变量本身的状态（如 `count`）来判断，而不是依赖通知。

### 3. 为什么需要多个条件队列

`synchronized` 一个对象只有一个等待集，生产者和消费者混在一起，只能 `notifyAll` 全部唤醒。`Condition` 可以按条件拆分，实现精确唤醒，这是 `ArrayBlockingQueue` 的实现思路。

![Condition await / signal：条件队列 → 同步队列](assets/aqs-05-condition-await-signal.drawio.svg)

## 八、动手写：基于 AQS 的三个同步器

下面三段代码都已在 JDK 21 下编译运行并通过并发测试。

### 1. 不可重入的互斥锁（独占模式）

```java
class SimpleMutex {
    private static class Sync extends AbstractQueuedSynchronizer {
        @Override protected boolean tryAcquire(int arg) {
            if (compareAndSetState(0, 1)) {                       // CAS 抢占
                setExclusiveOwnerThread(Thread.currentThread());
                return true;
            }
            return false;
        }
        @Override protected boolean tryRelease(int arg) {
            if (getState() == 0 || getExclusiveOwnerThread() != Thread.currentThread())
                throw new IllegalMonitorStateException();
            setExclusiveOwnerThread(null);
            setState(0);
            return true;
        }
        @Override protected boolean isHeldExclusively() {          // 判断的是「当前线程」是否持有
            return getState() == 1 && getExclusiveOwnerThread() == Thread.currentThread();
        }
        Condition newCondition() { return new ConditionObject(); }
    }

    private final Sync sync = new Sync();
    void lock()   { sync.acquire(1); }
    void unlock() { sync.release(1); }
    Condition newCondition() { return sync.newCondition(); }
}
```

只实现了「怎么抢」和「怎么放」，排队、挂起、唤醒全部由 AQS 完成。注意 `isHeldExclusively` 判断的是当前线程是持有者，不能只看 `getState() != 0`，否则别的线程持有时，没持有锁的线程也能通过检查。要支持重入，在 `tryAcquire` 里判断持有者是不是自己并累加 `state` 即可。

### 2. 限流门（共享模式，简化版 Semaphore）

```java
class Gate {
    private static class Sync extends AbstractQueuedSynchronizer {
        Sync(int permits) { setState(permits); }
        @Override protected int tryAcquireShared(int n) {
            for (;;) {
                int cur = getState();
                int next = cur - n;
                if (next < 0 || compareAndSetState(cur, next))
                    return next;          // 负数：失败入队；>=0：成功，值越大说明剩余越多，会触发传播
            }
        }
        @Override protected boolean tryReleaseShared(int n) {
            for (;;) {
                int cur = getState();
                if (compareAndSetState(cur, cur + n)) return true;   // true：AQS 会去唤醒后继
            }
        }
    }
    private final Sync sync;
    Gate(int permits) { sync = new Sync(permits); }
    void acquire() throws InterruptedException { sync.acquireSharedInterruptibly(1); }
    void release() { sync.releaseShared(1); }
}
```

共享模式下，修改 `state` 必须用 CAS 循环（多个线程并发修改）；独占模式持有锁时可以直接 `setState`。

### 3. 用 Condition 实现有界缓冲区

```java
class BoundedBuffer<T> {
    private final SimpleMutex lock = new SimpleMutex();
    private final Condition notFull  = lock.newCondition();   // 等「不满」
    private final Condition notEmpty = lock.newCondition();   // 等「不空」
    private final Object[] items;
    private int putIdx, takeIdx, count;
    BoundedBuffer(int cap) { items = new Object[cap]; }

    void put(T x) throws InterruptedException {
        lock.lock();
        try {
            while (count == items.length) notFull.await();     // 必须用 while，不能用 if
            items[putIdx] = x;
            if (++putIdx == items.length) putIdx = 0;
            count++;
            notEmpty.signal();                                 // 只唤醒等「不空」的消费者
        } finally { lock.unlock(); }
    }

    @SuppressWarnings("unchecked")
    T take() throws InterruptedException {
        lock.lock();
        try {
            while (count == 0) notEmpty.await();
            Object x = items[takeIdx];
            if (++takeIdx == items.length) takeIdx = 0;
            count--;
            notFull.signal();                                  // 只唤醒等「不满」的生产者
            return (T) x;
        } finally { lock.unlock(); }
    }
}
```

要点：条件检查必须用 `while`，因为存在虚假唤醒，并且被唤醒后条件可能已被别的线程改变；改变条件之后再 `signal`。

## 九、中断、超时与取消

| 方法 | 对中断的处理 |
|------|-------------|
| `acquire` / `lock()` | 不响应中断：等待期间被中断只记录标记，拿到锁后 `selfInterrupt()` 补上 |
| `acquireInterruptibly` / `lockInterruptibly()` | 被中断立即抛 `InterruptedException`，节点标记为 `CANCELLED` |
| `tryAcquireNanos` / `tryLock(time)` | 带超时，超时返回 `false`，节点同样取消 |

取消的节点不会被立即物理删除：后续线程在 `shouldParkAfterFailedAcquire` 或 `unparkSuccessor` 时顺便跳过、清理。`cancelAcquire` 会把自己从队列中摘出（处理 `tail`、中间节点、前驱是 `head` 三种情况），并把 `next` 指向自己以帮助 GC。`CANCELLED` 是终态。

## 十、为什么 AQS 这样设计

| 设计 | 目的 |
|------|------|
| CAS + volatile | 状态修改和可见性不依赖重量级锁 |
| 队列 + park/unpark | 排队有序，等待时让出 CPU，而不是空转 |
| 只让队首的后继去竞争 | 避免惊群 |
| 先 CAS 抢一下，抢不到再入队挂起 | 低竞争时走快速路径，高竞争时节省 CPU（兼顾自旋和阻塞的优点） |
| 模板方法 | 通用复杂逻辑集中在一个类，扩展新同步器成本很低 |

## 小结

- AQS = `volatile int state` + 双向同步队列 + `park`/`unpark`，通过模板方法把「状态语义」交给子类。
- `state` 由子类定义含义（重入次数、许可数、剩余计数、读写拆分）；`waitStatus` 是 AQS 统一的节点状态，其中 `SIGNAL` 记在前驱上，表示「我要唤醒我的后继」，挂起前必须先设置。
- 独占模式：`acquire` 先 `tryAcquire`，失败入队，只有前驱是 `head` 的节点才有资格抢，抢不到就挂起；`release` 只唤醒一个后继，找不到时从 `tail` 往前找。
- 共享模式：`tryAcquireShared` 返回值区分失败、成功无剩余、成功有剩余，获取成功后继续传播唤醒，`PROPAGATE` 防止并发释放丢信号。
- 条件队列是 `ConditionObject` 里的单向链表，`await` 时释放锁并入队，`signal` 只是把节点搬到同步队列重新抢锁；它依赖 `isHeldExclusively()` 保证互斥，所以只有独占模式能用。
