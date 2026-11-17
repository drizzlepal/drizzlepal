# 五个同步器：state 存在哪，决定它能干什么

> 标签：JUC、同步器、Phaser

`CountDownLatch`、`CyclicBarrier`、`Semaphore`、`Phaser`、`Exchanger` 这五个类，做的事都是"线程之间等一等"。但"等什么"和"谁负责解除等待"完全不是一回事，选错的表现也不会是编译错误，而是超时、死锁或者空转。

按名字记用途很容易串，按实现记反而清楚：**它们的区别首先是 state 存在哪、由谁维护队列**。前两个是 AQS 的直接子类，改改 `state` 就完事；`CyclicBarrier` 借了 AQS 的锁和条件；`Phaser` 和 `Exchanger` 连等待结构都自己写。这一篇顺着这条分界线走，顺带把 Latch 与 Barrier 那个老问题讲清楚。

## 一、AQS 的一句话模型

`AbstractQueuedSynchronizer` 里只有一个共享变量值得记：`volatile int state`。它的协议很短：

- 想获取：`tryAcquire` / `tryAcquireShared` 里用 CAS 改 `state`，改得动就是拿到了；
- 改不动：把当前线程包成节点挂到 CLH 变体队列尾部，然后 `park`；
- 释放：`tryRelease` / `tryReleaseShared` 改回去，唤醒后继节点。

所以写一个同步器 = 给 `state` 一个含义 + 实现两个 try 方法。`CountDownLatch` 和 `Semaphore` 就是这么干的，一共不到一百行。共享模式（一次唤醒多个）与独占模式（一次一个）的差别也只在返回值和唤醒循环里。

## 二、CountDownLatch：state 是剩余计数

```java
// Sync
protected int tryAcquireShared(int acquires) {
    return (getState() == 0) ? 1 : -1;      // 只有归零才放行
}
protected boolean tryReleaseShared(int releases) {
    for (;;) {
        int c = getState();
        if (c == 0) return false;
        int next = c - 1;
        if (compareAndSetState(c, next)) return next == 0;  // 减到 0，唤醒全部
    }
}
```

`tryAcquireShared` 返回 1 表示"共享获取成功且不需要传播"，-1 表示失败排队。这就是为什么归零那一刻，所有等待者会被一起唤醒——它们排的是同一个共享条件的队。

`state` 只减不加，所以它是**一次性**的：没有 `reset()`，想复用只能 `new` 一个。实证一下边界：`countDown()` 调得比初始值多，`getCount()` 保持 0，不抛异常，多余的调用被静默吃掉。

用途很直白：启动前等几个依赖就绪、等一批任务跑完、等若干 RPC 客户端连上。规矩只有一条但必须守：**`await()` 一定要带超时**。漏掉一个 `countDown` 就永久挂死，而且 `getCount()` 只能告诉你还剩几个，不告诉你是谁的锅。要知道"谁还没交"，得自己在外面另记一份。

## 三、CyclicBarrier：它根本不是 AQS 同步器

字段就这几个，一眼能看出设计：

```java
private final ReentrantLock lock = new ReentrantLock();
private final Condition trip = lock.newCondition();
private final int parties;
private final Runnable barrierCommand;
private Generation generation = new Generation();
private int count;
```

`await()` 走的是 `dowait`，流程是：

1. `lock.lock()`，检查 `generation.broken`，坏了直接抛 `BrokenBarrierException`；
2. `--count`，如果自己不是最后一个（`index != 0`），就 `trip.await()` 挂起——`await` 会释放 `lock`，别人才能接着进来；
3. 如果自己是最后一个（`index == 0`），**在持锁状态下**执行 `barrierCommand`，然后 `nextGeneration()`：换一个新的 `Generation`、`count` 复位成 `parties`、`trip.signalAll()`。

两个推论值得记：

- **barrier action 跑在"最后一个到达者"的线程里**，而且此时其他人还在 `trip` 上等着。action 里做耗时的事，等于让整批人一起等它，还占着锁。
- **可复用是靠 `generation` 换代**，不是靠重置计数器。`Generation` 对象本身只有一个 `broken` 字段，它的作用就是"这一轮的身份"——旧一轮的等待者拿着的还是旧引用，能分清自己是不是被新一轮的 `signalAll` 叫醒的。

破门（broken）是最容易被低估的部分。超时、中断、barrier action 抛异常，都会走 `breakBarrier()`：`broken = true`、`count` 复位、`signalAll`。我实测了一次：两个参与方的 barrier，单线程 `await(200ms)` 超时之后 `isBroken()` 变 `true`，紧接着另一次 `await()` 立刻抛 `BrokenBarrierException`，根本没等。

也就是说，**一个线程的放弃会把同时在等的那一批全部拆掉**。这在批量任务里可能是你想要的（一个失败全批退出），也可能是事故（某个线程偶发超时，把整轮计算废了）。要恢复只能 `reset()`，而 `reset()` 本身也是一次 `breakBarrier` 加换代，正在等的线程会收到 `BrokenBarrierException`——它不是"安静地重启"。

![Latch 与 Barrier 差在哪一步](assets/juc-08-latch-barrier.svg)

## 四、Latch 与 Barrier 到底差在哪

常见说法是"一次性 vs 可循环"，这只说对了一半。

| 维度 | CountDownLatch | CyclicBarrier |
| --- | --- | --- |
| 谁推进 | 外部事件（`countDown` 的调用方） | 最后一名参与者 |
| 等待者是否参与推进 | 不必，`countDown` 的线程不用 `await` | 必须，每个参与方都得 `await` |
| 复用 | 不能，`state` 只减 | 能，`generation` 换代 |
| 参与方数量 | 任意，谁都能 `countDown` | 构造时固定 `parties` |
| 失败语义 | 只有超时和中断 | 有 `broken`，一次失败整批退出 |
| 典型形状 | 一拨人等、另一拨人放 | 所有人到齐再一起走 |

最能区分它们的是第一行。"等编译完成再启动服务"是 Latch：编译线程 `countDown` 完就走，它不关心服务什么时候起来。"三个 worker 每轮都到齐才能进下一轮"是 Barrier：谁都不能先走。

反过来也有个判据很好用：**如果推进方自己也需要等，那就是 Barrier；如果推进方是外部世界，那就是 Latch。**

## 五、Semaphore：state 是可用许可数

非公平的获取就是个 CAS 循环：

```java
final int nonfairTryAcquireShared(int acquires) {
    for (;;) {
        int available = getState();
        int remaining = available - acquires;
        if (remaining < 0 || compareAndSetState(available, remaining))
            return remaining;          // 负数 = 失败，交给 AQS 排队
    }
}
```

公平版在循环前面多一句 `if (hasQueuedPredecessors()) return -1;`。`acquires` 可以大于 1，所以 `acquire(3)` 是一次扣三个，扣不下就整笔失败等——不会扣一半。

`release` 那头有个性质必须知道：**它不校验持有者**。

```java
protected final boolean tryReleaseShared(int releases) {
    for (;;) {
        int current = getState();
        int next = current + releases;
        if (next < 0) throw new Error("Maximum permit count exceeded");
        if (compareAndSetState(current, next)) return true;
    }
}
```

任何线程都能 `release` 任意次数。我试过把 2 个许可 `drainPermits()` 拿光（返回 2，`availablePermits()` 变 0），再 `release(3)`，`availablePermits()` 直接变 3。语义上这是"我替别人归还"，设计如此；用错就是凭空造许可。

另外 `drainPermits()` 一次拿光、`reducePermits()` 是 `protected`（只有子类能调），所以"运行时缩容"只能自己包一层子类。这些都不算坑，但看文档时容易以为是 public。

三个常见误用：

1. **拿 `Semaphore(1)` 当互斥锁。** 它没有所有者概念、不可重入，`finally` 里多 `release` 一次，许可就变成 2，互斥当场失效。要互斥用 `ReentrantLock`。
2. **拿它当限流。** 信号量限制的是"同时有几个在跑"，不是"每秒放几个"。请求很快返回时并发数很低，QPS 可以很高；要限速得用令牌桶/漏桶。
3. **用 `acquire()` 等一个可能永远不来的许可。** 用 `tryAcquire(timeout)`，把"等不到"变成一个可处理的返回值。

## 六、Phaser：可增可减的屏障

前面几个类各有各的死角：Latch 一次性、Barrier 参与方固定且必须全员到齐、Semaphore 只有一个计数没有阶段。而分片任务要按批来、worker 数会动态增减、流水线有多阶段——这三件事前四个类都做不了，于是有了 `Phaser`。

`Phaser` 不用 AQS，自己维护一个 `long state`：

```java
PARTIES_SHIFT   = 16;      // 16..31 位：注册的参与方数
PHASE_SHIFT     = 32;      // 高 32 位：第几阶段
UNARRIVED_MASK  = 0xffff;  // 低 16 位：还没到的数量
MAX_PARTIES     = 65535;
TERMINATION_BIT = 1L << 63;
ONE_ARRIVAL = 1;  ONE_PARTY = 1 << 16;  ONE_DEREGISTER = 0x10001;  EMPTY = 1;
```

一个 long 里同时装了"第几阶段、几个人、还差几个"，所以一次 CAS 就能完成"某人到达"——不用先改计数再改阶段。到达数归零时 `phase` 加一，这就是换代。

等待结构也是自己写的：`evenQ` / `oddQ` 两个 `AtomicReference` 指向的 Treiber 栈，按 phase 的奇偶交替使用。每个 `QNode` 记着自己等的是哪个 phase，唤醒时只释放同阶段的节点。这么做的直接好处是：上一阶段残留的节点不会被这一阶段误唤醒，而且两个栈轮换降低了栈顶的 CAS 争用。

行为上几个容易记错的点，我都跑过：

- `arrive()` 只计数、不等待。`Phaser(3)` 上调一次，`getPhase()` 还是 0，`getArrivedParties()` 是 1。
- `arriveAndAwaitAdvance()` = `arrive()` + `awaitAdvance(phase)`，返回推进后的新 phase。
- `register()` / `bulkRegister(n)` 只影响**当前阶段**的到达要求，不追溯。`Phaser(3)` 注册一个变成 4。
- `arriveAndDeregister()` 减少参与方；最后一个参与者注销后，`Phaser` 进入终止态，`getPhase()` 直接返回负数（实测 `-2147483647`），`isTerminated()` 为 `true`，此后所有 `await` 立即返回。
- 参与方为 1 的 `Phaser` 可以当闸门用：主线程先占一个参与方，worker 各自 `register()` 后 `arriveAndAwaitAdvance()`，主线程一 `arriveAndDeregister()`，`parties` 归零进入终止态，等待者一起放行。这里**worker 必须先注册**——我第一次试的时候省了 `register()`，两个 worker 各自把 `phase` 推了一格（返回 1 和 2），根本没等到一起走。原因是未注册的线程 `arrive` 照样扣 `unarrived`，`parties` 只有 1 时，它一个人就能把这一阶段凑满。

**分层**是 `Phaser` 最有意思的部分。`new Phaser(parent, parties)` 时，子 `Phaser` 每次推进都会向父 `Phaser` `arrive` 一次；父推进后再往下传。这样一千个参与者不是在同一个 `state` 上挤，而是在一棵小树上争：每个子节点只有自己那几十个线程。我实测过结构：`new Phaser(2)` 下面挂两个 `new Phaser(root, 2)`，`root.getRegisteredParties()` 是 4（自身 2 + 两个子各算 1）。代价是同步延迟多一跳，层数越深越明显。

最实际的坑是：**`Phaser` 没有 broken 这个概念**。某个参与方抛异常退出，其他人就在 `awaitAdvance` 上一直等，没人来打破。`CyclicBarrier` 至少有 `BrokenBarrierException` 兜底。所以 Phaser 必须配超时（`awaitAdvanceInterruptibly(phase, timeout, unit)`，实测中断会抛 `InterruptedException`）或者外部的看门狗。要控制终止，就覆写 `onAdvance(phase, registered)`，返回 `true` 表示结束——默认实现是 `registeredParties == 0`，也就是"人都走光了就结束"。

![五个同步器：state 存在哪，等待队列存在哪](assets/juc-08-who-state.svg)

## 七、Exchanger：只有两个位置

`Exchanger` 是五个里唯一"必须成对"的：两个线程各自把对象交出来，各自拿到对方的。实现上是一片 `Slot` 数组加 CAS，线程先在一个 slot 上放东西，对面来了就换走，中间用自旋（`SPINS = 1024`）加让出 CPU、再加 `park` 兜底。它没有队列，也不保证公平——谁先到谁先等，后来的直接换走。

所以：

- 单方调用会一直等（或超时），线程数奇数的场景用它等于自找挂死；
- 它不做缓冲，交接是瞬时的，只有一个"格子"；
- 典型用途是双缓冲：一个线程填缓冲区，填满后 `exchange` 换一块空的回来，另一个线程拿满的那块去发。

实测两个线程一个 `exchange("A")`、一个 `exchange("B")`，各自拿到对方的对象。也就是它传的是引用，不拷贝。

## 八、两个会直接挂住的组合

同步器本身的语义都好理解，出事基本都在"和线程池搭配"这一步。两个我亲手复现过的形状：

**一、`CyclicBarrier(4)` 跑在只有 2 根线程的池上。** 四个任务里最多只有两个能同时执行，剩下的两个还在队列里排着，而先到的两个在 `await` 上等第三、第四个人。等的人占了池子，能来的人永远来不了。

```text
party gave up: TimeoutException
party gave up: BrokenBarrierException
party gave up: BrokenBarrierException
party gave up: BrokenBarrierException
```

第一个任务超时把 barrier 打破，其余三个收到 `BrokenBarrierException`。这是"参与方数量必须小于等于可用线程数"的直接后果，不是 bug。用 `CyclicBarrier` 之前先算一遍：`parties` 会不会超过池子能同时给出的线程数？如果会，把阶段拆小，或者换成"提交任务 + `CountDownLatch` 收结果"的形状。

**二、在池内 `await` 一个需要池内其他任务推进的 Latch。** 同样是自锁：等待者占着线程，被等的任务排不进来。判据很简单——**`await` 的线程不能是推进方所在池子的成员**。主线程 `await`、池内任务 `countDown`，是安全的方向；反过来就危险。

还有一条不涉及死锁但会拖慢整批人：barrier action 里做 IO 或 RPC。它跑在最后一个到达者的线程里，还占着锁，其他参与方全在 `trip` 上等着，等于把串行点放大成"最慢那一段 × 全体"。action 只适合做汇总、换批次这类纯内存操作。

## 九、挂住了怎么查

这几个类在 jstack 里的样子都差不多——一片 `park`，看不出等的是什么。所以排查时要靠它们自己的状态方法，我一般在启动日志或健康检查里把它们打出来：

| 类 | 能读到的状态 | 说明什么 |
| --- | --- | --- |
| `CountDownLatch` | `getCount()` | 还差几个 `countDown`；卡住时看它是不是一直不降 |
| `CyclicBarrier` | `getNumberWaiting()` / `getParties()` / `isBroken()` | 到了几个、总共几个、是不是已经破门 |
| `Semaphore` | `availablePermits()` / `getQueueLength()` | 许可还剩几个、多少线程在排队 |
| `Phaser` | `getPhase()` / `getRegisteredParties()` / `getUnarrivedParties()` | 卡在第几阶段、几个人没到 |

`CyclicBarrier` 那两个数放在一起看最有用：`getNumberWaiting()` 长期停在 `parties - 1`，说明有一个参与方根本没来（任务没提交、或者被池子挡住了）；如果 `isBroken()` 是 true，说明已经有人放弃过一轮。

## 十、选型别背表，问一句"完成由谁定义"

| 需求 | 用什么 | 关键理由 |
| --- | --- | --- |
| 等 N 件事都完成，之后不再复用 | `CountDownLatch` | `state` 只减，归零即终态 |
| 每轮所有人到齐再一起走 | `CyclicBarrier` | 最后一名推进，`generation` 换代 |
| 限制同时进行的数量 | `Semaphore` | 许可可以一次申请多个 |
| 参与方动态增减、多阶段推进 | `Phaser` | 注册/注销只影响当前 phase |
| 两个线程交换缓冲 | `Exchanger` | 一个格子，成对交接 |

如果记不住这张表，就问一件事：**这批线程等的那个"完成"，是谁定义的？** 外部事件定义 → Latch；最后一名参与者定义 → Barrier；许可数定义 → Semaphore；阶段 + 参与方定义 → Phaser；对面到场定义 → Exchanger。想清楚"完成"这件事，表就不用背了。

顺便说一个共同点，也是下一篇的入口：这五个类的阻塞，最后都落到 `LockSupport.park()`。AQS 的队列、`Phaser` 的 Treiber 栈、`Exchanger` 的自旋兜底，都只是"决定要不要睡、睡醒之后检查什么"，真正把线程挂起来的是同一行代码。

---

_JUC 系列 08｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
