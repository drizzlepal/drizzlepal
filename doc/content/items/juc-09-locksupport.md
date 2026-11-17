# LockSupport：一个许可撑起来的等待

> 标签：JUC、LockSupport、线程协作

把 AQS 的队列、`ConditionObject` 的等待、`Phaser` 的 Treiber 栈一路翻到底，最后都会撞上同一行代码：`LockSupport.park()`。整个 `java.util.concurrent` 里，真正让线程睡下去的只有这一处（虚拟线程之外）。

所以 park/unpark 的语义值得单独记一次。它的全部规则只有一条：**每个线程有一个许可，取值只有 0 和 1**。剩下的现象——`unpark` 丢信号、`park` 空转、中断标志赖着不走——都是这条推出来的。

## 一、park 和 unpark 各自做了什么

HotSpot 里每个 Java 线程对应一个 `Parker`，核心是一个 `volatile int _counter`（许可）加一个平台相关的事件对象。两个操作就是围绕这个计数器：

- `park()`：看许可。为 1 就清零并立即返回；为 0 就把线程挂到事件对象上睡下去，等别人唤醒。
- `unpark(Thread t)`：把 t 的许可置 1；如果 t 正睡着，顺便唤醒它。

"置 1"这个词很关键——不是加一。许可的上限就是 1，所以信号最多欠一次。我在 JDK 8 / 17 / 21 上跑过同一个实验：主线程连调两次 `unpark(t)`，然后 t 连续 `park()` 两次。

```text
park#1 returned (permit consumed)        ← 立即返回，用掉了那个许可
park#2 returned after 1500ms             ← 阻塞，直到 1.5 秒后又有人 unpark
```

第二次 `unpark` 被吞掉了。所以"发两个信号、收两次"这件事在 park/unpark 上不成立。

反过来，顺序颠倒反而没问题：先 `unpark`、后 `park`，许可被存下来，`park` 立刻返回（实测 0ms）。这是 `wait/notify` 做不到的，也是 AQS 能正确工作的前提之一——释放锁的线程先改 `state` 再 `unpark`，就算被唤醒者还没来得及 `park`，信号也不会丢。

还有两点：

- **`unpark` 不需要任何锁，也不需要被唤醒者配合。** 它可以在任何时刻、被任何线程调用，甚至是还没 `park` 过的线程。
- **它只能叫醒指定线程。** `notify` 只能随机挑一个，`notifyAll` 全叫醒；`unpark(t)` 精确到线程。这是它比监视器更好用的地方。

## 二、和 wait/notify 的差别

| | `wait` / `notify` | `park` / `unpark` |
| --- | --- | --- |
| 需要监视器 | 必须持有 `synchronized` | 不需要 |
| 信号能否先发 | 不能，丢了 | 能，存一个许可 |
| 是否释放锁 | 释放监视器 | 不释放任何锁 |
| 唤醒粒度 | 一个 / 全部，不可指定 | 指定线程 |
| 被中断时 | 抛 `InterruptedException`，清标志 | 直接返回，标志保留 |
| 虚假唤醒 | 有 | 有，规范明确写了"可能无理由返回" |
| 条件判断 | 靠监视器 + while 循环 | 全靠自己写 |

几条值得单独验一下。

**信号丢失。** 主线程先 `notify()`，再让另一个线程进 `wait(300)`：那个 wait 照样超时返回。监视器上没有"待处理信号"这种东西，`notify` 找不到等待者就是空操作。

**park 不释放锁。** 一个线程拿着 `ReentrantLock` 去 `park()`，主线程 `tryLock()` 直接 `false`。`park` 只处理"我睡不睡"，不碰任何锁状态。这和 `wait` 释放监视器是完全不同的语义——`wait` 里如果不放锁，别的线程根本进不来 `notify`，整个机制就没法工作。

**顺带说说 `sleep`。** 它和 `park` 常被混着用，差别在三点：`sleep` 到点才醒，`park` 可以被 `unpark` 提前叫醒；`sleep` 被中断会抛 `InterruptedException` 并清标志，`park` 只返回、不清标志；两者都不释放锁，但 `sleep` 不接受 blocker，`jstack` 里看不出它在等什么。要"可被提前唤醒的定时等待"，用 `parkNanos`；要"单纯歇一会儿"，`sleep` 更直白。

**都要防虚假唤醒。** `park` 的 javadoc 把"无理由返回"列成三种返回可能之一。所以标准写法永远是循环：

```java
while (!condition) {
    LockSupport.park();
}
```

AQS 的 `acquireQueued` 就是这么写的：`for (;;) { if (tryAcquire()) return; park(); }`。`park` 只负责睡，条件判断每次醒来都要重做。

这里还有个细节能说明许可为什么必须存在。`acquireQueued` 在真正 `park` 之前会先过一遍 `shouldParkAfterFailedAcquire`：如果前驱节点还没标成 `SIGNAL`，它先把前驱标上，然后返回 `false`——**先给一次重试机会**，确认真的拿不到才睡。这个"改状态 → 返回 false → 再试一次"的顺序，加上许可能存一次，正好补上了"检查条件"和"睡下去"之间的窗口：如果释放发生在检查之后、`park` 之前，那个 `unpark` 会被记成许可，`park` 立刻返回，不会睡丢。

## 三、许可不可重入，也不可累计

把这条讲透，能省掉几类误用：

- **它不是计数器。** 想"发 N 次信号放行 N 个"要用 `Semaphore`，不是连调 N 次 `unpark`。
- **它没有配对关系。** 谁都能 `unpark` 任意线程，也没有"我 unpark 过一次，所以下次 park 会返回两次"。
- **它不提供互斥，也不提供可见性。** AQS 里那些 happens-before 来自 `state` 的 volatile 读写和 `setExclusiveOwnerThread`，不是来自 `park`。把 `park` 当同步原语用，读到脏数据是迟早的事。
- **它不知道"该不该睡"。** 条件、名单、顺序，全都得自己维护。这正是第七节要讲的 `Condition` 存在的理由。

![park / unpark 的许可：只有 0 和 1，且只记一次](assets/juc-09-permit.svg)

## 四、和中断的关系：最容易写出忙等的地方

`park` 被中断时，行为是：立即返回，不抛异常，**不清除中断标志**。实测序列很清楚：

```text
park with flag set: returns immediately, flag=true
second park also returns immediately, flag=true
Thread.interrupted() = true then flag=false
parkNanos with flag cleared blocked 300ms
```

也就是说，只要中断标志还是 true，后面**每一次** `park` 都会立刻返回。这就造出了一个很难查的事故形态：

```java
// 看着没问题，实际会被中断变成忙等
while (!done) {
    LockSupport.park();   // 中断过一次之后，这里再也不阻塞了
}
```

线程没死、日志还活着、CPU 却有一根核满载。`jstack` 上看它停在 `park`，看不出任何异常，因为 `park` 返回了，是循环自己在空转。这类问题比"睡不醒"难查得多。

正确姿势有两条路：

```java
// 路线一：把中断当作退出信号
while (!done) {
    if (Thread.interrupted()) { cleanup(); return; }   // 顺手清了标志
    LockSupport.park();
}

// 路线二：延后中断（AQS 的做法）
boolean interrupted = false;
while (!done) {
    LockSupport.park();
    if (Thread.interrupted()) interrupted = true;      // 记下来，先干活
}
if (interrupted) Thread.currentThread().interrupt();  // 退出前还回去
```

AQS 的 `ConditionObject.await` 用的就是第二种：带 `interruptible` 参数，需要中断就 `cancelWaiter` 并重新置位；不可中断版本则把标志记下来，返回前 `Thread.currentThread().interrupt()` 还回去。这不叫"忽略中断"，叫"延后中断"——调用方仍然能看见这个信号。

顺带一句：`Thread.interrupt()` 对正睡在 `park` 上的线程，效果就是 `unpark` 加置标志。所以中断是能唤醒 `park` 的，别以为它唤不醒。

线上怎么确认自己踩的是这个？看两根东西：`top -H -p <pid>` 里那根线程的 CPU 是不是贴满，`jstack` 连打三次看它是不是**一直停在 `park` 那一行**。CPU 高 + 栈一直显示在 `park`，就是"park 立刻返回、循环在空转"的典型形状；真在阻塞的线程 CPU 是 0。这个组合比看单次栈有用得多，因为单次 `jstack` 分不清"正睡着"和"刚醒来又睡回去"。

## 五、blocker：给 jstack 留一句人话

`LockSupport.park(Object blocker)` 多传的那个对象，唯一用途是诊断。挂起时 `jstack` 会显示 `waiting on <blocker>`，而不是一句没有上下文的 `parking to wait for <0x00000007...>`。

实测：线程用某个对象当 blocker 挂起时，`LockSupport.getBlocker(thread)` 返回那个对象；`park` 返回后变回 `null`。JDK 自己到处在用：`ReentrantLock` 的 `park(this)` 传的是它的 `Sync`，`ConditionObject` 传的是条件对象自己，`FutureTask` 传的是那个 future——所以 jstack 里看到的是 `waiting on <0x...> (a java.util.concurrent.locks.ReentrantLock$NonfairSync)` 这种带类型名的行，而不是一串裸地址。

超时版本 `parkNanos` / `parkUntil` 也都在，实测精度够用（`parkNanos(80ms)` 就是 80ms，`parkUntil` 到点返回）。自己实现带超时的等待时，用它们比自己算循环更省事——尤其要注意"被虚假唤醒后剩余时间还要接着算"。

## 六、自己拿 park 写一把锁，会挂在哪

理解了许可，很容易产生一个念头：互斥锁不就是"CAS 抢标志 + park 等 + unlock 时 unpark"吗？我照这个写了最小版本：

```java
final class MiniMutex {
    private final AtomicBoolean locked = new AtomicBoolean();
    private volatile Thread owner;

    void lock() {
        if (locked.compareAndSet(false, true)) { owner = Thread.currentThread(); return; }
        while (!locked.compareAndSet(false, true)) {
            LockSupport.park(this);          // 谁会被叫醒？这里不知道
        }
        owner = Thread.currentThread();
    }

    void unlock() {
        locked.set(false);
        LockSupport.unpark(owner);           // 只记得最后一个持有者
    }
}
```

两个线程各做 20 万次自增，用 JDK 8 和 21 各跑一遍：**都跑不完**。计数器停在 20 万零几百（8 上 200025，21 上 200194），线程卡在 `park` 里不动。三个线程那次停在 40 万出头，同样没跑完。

原因就在许可的语义里。`unlock` 把许可发给了 `owner`——最后一个持有锁的线程。可真正在 `park` 上睡着的往往是别人：那个 `owner` 可能正在跑，许可被存到它身上（然后它下次 `park` 会莫名其妙立刻返回），而睡着的线程一个信号都没收到。就算恰好叫醒了某个等待者，它抢不到锁又会睡回去，信号已经用掉了。

修法只有一个方向：**维护一份等待者名单，唤醒队首，被唤醒者自己重试**。名单要用无锁队列，唤醒要考虑"队首恰好正在入队"的窗口，还要处理取消、超时、中断。做完这些，你得到的就是 AQS——`state` 表达"被占没有"，CLH 队列表达"谁在等、按什么顺序"，`release` 唤醒队首，`acquireQueued` 在 `for(;;)` 里重试。

所以这个类不该在生产代码里手写。它的价值是反过来的：写一遍就知道为什么 `ReentrantLock` 有那么多行，也就不会再觉得"用 park 自己搭一个更轻"。

## 七、为什么 Condition 比裸 park 好用

`ConditionObject.await()` 展开是四步：把当前线程包成 `Node` 放进条件队列 → 完全释放锁 → `park` → 被 `signal` 转到同步队列后重新竞争锁。裸 `park` 只有第三步。

差别就在"名单"上：

- `Condition` 维护了一个等待者队列，`signal()` 知道该叫谁，`signalAll()` 知道该叫全部；
- `await` 天然和锁绑定，醒来时锁已经重新拿到，条件判断在锁保护下做；
- 多个条件可以挂在同一把锁上（`notFull` / `notEmpty`），各叫各的，不会互相误唤醒。

裸 `park` 要实现这些，得自己写队列、自己处理"唤醒后条件又不成立了"、自己处理多个等待者的分批唤醒。所以 `park/unpark` 是原语，`Condition` 是建立在它上面的协议。

![线程间协作的几种形态：信号存在哪](assets/juc-09-coop.svg)

## 八、线程间协作的全景

按"信号存在哪"分类，比按类名背要清楚：

| 机制 | 信号载体 | 会不会丢 | 典型用途 |
| --- | --- | --- | --- |
| `synchronized` + `wait`/`notify` | 监视器，无存储 | 会丢 | 老代码、单条件等待 |
| `park` / `unpark` | 每线程 1 个许可 | 存一次 | 实现锁和同步器 |
| `Lock` + `Condition` | 条件队列里的节点 | 不丢 | 有界队列、多条件等待 |
| `BlockingQueue` | 队列元素本身 | 不丢，且有界可背压 | 生产者-消费者 |
| `CountDownLatch` / `CyclicBarrier` / `Phaser` | 计数器 / 代号 / 阶段 | 不丢 | 批量等待、阶段推进 |
| `CompletableFuture` | 结果对象（值或异常） | 不丢 | 异步编排 |
| `Exchanger` | 双方的对象引用 | 不丢 | 双缓冲 |
| `volatile` + 自旋 | 内存里的标志位 | 不丢，但费 CPU | 极短临界区、无锁结构 |
| `Thread.interrupt` | 线程的中断标志（布尔） | 存一次 | 取消，不传数据 |

最后一行要单独强调：**中断是通知，不是数据通道**。它只有一个布尔位，没有载荷，也不保证"发了几次"。它和 `park` 的关系是：中断会让 `park` 返回，但不清标志——这也是第四节那个忙等的来源。

选型上我的经验是先问三个问题：这个信号丢了会怎样（决定能不能用 `wait/notify`）；等的人是一个还是一批（决定用 `Condition` 还是 `Latch`）；等的时候要不要带数据走（要就上队列或 `CompletableFuture`，别在锁上做文章）。

JDK 自己也这么选。`FutureTask.awaitDone` 就没用 `Condition`，而是把等待者串成一个 `WaitNode` 栈，然后 `LockSupport.park(this)`——因为一个 Future 一把锁太重，而它需要的只是"状态变了叫我一下"。所以 `Future.get()` 卡住时，jstack 里看到的是 `waiting on <某个 FutureTask>`，那就是 blocker 在起作用。`ForkJoinPool` 空闲 worker 的等待、`SynchronousQueue` 的配对等待，也都是直接 `park`，理由一样：**它们要的是一次性的唤醒，不是一套带锁的条件变量**。

## 九、版本差异

`park` / `unpark` 的语义从 JDK 5 到现在没变过，上面那些断言在 8 / 17 / 21 上结果一致。变化都在边角：

- JDK 9 增加了 `LockSupport.setCurrentBlocker(Object)`，可以在已经挂起的情况下换掉 blocker 记录；JDK 8 里没有这个方法。
- 中断与虚假唤醒的措辞在较新的 javadoc 里写得更明确，行为没变——`park` 一直允许无理由返回，所以循环判断不是"防御性编程"，是必需。
- 虚拟线程（JDK 21 正式）能工作的关键之一就在这层：`LockSupport.park` 挂起的是虚拟线程，载体线程会被释放去跑别人。所有 AQS 阻塞都经过 `park`，所以 `ReentrantLock`、`Semaphore`、`CountDownLatch` 在虚拟线程上基本可以直接用；而 `synchronized` 在 21 上会 pin 住载体线程（JEP 444），到 JDK 24 的 JEP 491 才解决。

写到这儿回头看，`LockSupport` 这个类小得不像话——两个方法，一个许可。但它把"线程怎么睡、怎么被叫醒"从监视器里剥了出来，才有了后面 AQS 那一整套。理解了"许可最多欠一次、中断不清标志、park 不释放锁"这三条，`java.util.concurrent` 里大半的等待行为都能自己推。

---

_JUC 系列 09｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
