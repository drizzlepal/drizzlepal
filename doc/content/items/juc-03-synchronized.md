# synchronized：从对象头到 Monitor，以及什么时候该换 ReentrantLock

> 标签：JUC、synchronized、锁升级

`synchronized` 是那种"人人都在用、但很少有人知道它现在变成了什么样"的关键字。它在 Java 1.6 之前确实只有一条路：每次加锁都膨胀到 `ObjectMonitor`，一旦竞争就交给操作系统排队，代价高到当时推崇"能不用就不用"。1.6 之后 HotSpot 在对象头上做了一整套优化（偏向、轻量级、自旋、锁消除），很多场景下它已经不比 `ReentrantLock` 慢，某些场景还更快——因为它能做 JIT 层面的优化，而 `ReentrantLock` 是普通 Java 代码。

这一篇按"锁的是谁 → 锁存在哪 → 怎么升级 → 什么时候该换"的顺序走。版本差异比较密，凡是跟版本有关的我都标上在哪个 JDK 上验过。

## 一、先确认锁的是谁

三种写法，锁对象完全不同：

```java
public synchronized void a() { }              // 锁 this（实例）
public static synchronized void b() { }        // 锁 Sync.class（假设类名是 Sync）
public void c() { synchronized (this) { } }    // 锁 this
public void d() { synchronized (Sync.class) { } } // 锁 Class
```

`a()` 和 `c()` 用的是同一把锁：`this` 指向的那个对象。`b()` 和 `d()` 用的是同一个 `Class` 对象。**方法上的 `synchronized` 不会继承到子类，也不会因为在父类声明就锁住所有实例**——两把锁各管各的。

这件事在真实代码里的表现是：一个类里同时有静态同步方法和实例同步方法，看起来都在"锁这个类"，实际完全不互斥。我写了个最小验证：

```java
static synchronized void classLock() throws Exception {   // 睡 800ms
    Thread.sleep(800);
}
synchronized void instanceLock() throws Exception {       // 睡 800ms
    Thread.sleep(800);
}
// 两个线程分别调用
```

输出里两行"持有"几乎同时打印，总耗时：

```text
T-class 持有类锁
T-instance 持有实例锁
T-class 释放类锁
总耗时 875ms（若互斥应 >=1600）
```

875ms 说明它们并行跑完了（`instanceLock` 里没打释放那一行，所以输出只有三行）。如果这两把锁是同一把，总耗时会接近 1600ms。这类"以为锁住了、其实没锁"的 bug 不会有任何报错，只会在压测时表现为数据偶发不一致。

## 二、字节码：两种加锁方式，区别在异常表

方法级和代码块级的实现并不一样。JDK 8 的 `javap -v`：

```text
public synchronized void methodLock();
  flags: ACC_PUBLIC, ACC_SYNCHRONIZED
```

方法上只有一个访问标志，`ACC_SYNCHRONIZED` 由 JVM 在方法调用时处理——进入方法时取锁，退出时释放，异常退出也算。这就是它"绝对不会漏解锁"的原因：解锁不写在字节码里，而是调用协议的一部分。

代码块则是显式的两条指令：

```text
3: monitorenter
...
15: monitorexit
16: goto 24
19: astore_2          ← 异常路径
20: aload_1
21: monitorexit
23: athrow
Exception table:
   from  to  target type
      4  16     19   any
```

注意这里有**两条** `monitorexit`：一条正常退出，一条在异常路径上（异常表把这个区间映射到 19）。编译器把 `synchronized` 块展开成"try/finally + 两次 monitorexit"，所以你写 `synchronized` 不需要自己 `try...finally`——这一点和 `ReentrantLock` 正相反，后者忘了 `unlock()` 就是永久泄漏一把锁。

这个保证的边界只剩一种情况：线程被 `Thread.stop()` 强行终止（该方法早已废弃），锁不会经过任何 `monitorexit`。除此之外，正常返回、抛异常、`return` 中途跳出，都落在异常表或方法调用协议覆盖的范围内。

## 三、锁存在哪：对象头里那几位

锁状态存在对象头（mark word）里，64 位 HotSpot 上是 8 字节。下面这张表以"偏向锁存在、开启压缩指针"为参照：

| 状态 | mark word 内容（简化） | 含义 |
| --- | --- | --- |
| 无锁 | hash + 分代年龄 + lock=01 | 没有线程持有 |
| 偏向 | 线程 ID + epoch + 分代年龄 + lock=01 | 只有一个线程反复进出 |
| 轻量级 | 指向栈上锁记录的指针 + lock=00 | 有短暂竞争，靠 CAS |
| 重量级 | 指向 ObjectMonitor 的指针 + lock=10 | 竞争激烈，交给操作系统排队 |
| GC 标记 | 空 + lock=11 | 对象在回收过程中 |

这张表可以从 HotSpot 源码里找到依据，但**位域的具体划分随版本变**：偏向锁移除之后，偏向相关的位闲置；是否压缩指针也会改变可用位宽。我没有逐位核对各版本的布局，所以把它当"结构示意"用，别拿它去算 hash 偏移。

`identityHashCode()` 和锁状态是抢同一块空间的：一个对象一旦算过 hash，偏向锁就没法再存线程 ID——这是"调了 `hashCode()` 之后偏向锁失效"这类说法的来源。实际影响很小，知道有这回事即可。

## 四、锁升级：一条只往贵的方向走的路

![锁的四种形态与升级条件](assets/juc-03-lock-upgrade.svg)

**第一档：偏向锁。** 线程第一次拿到锁时，用一次 CAS 把线程 ID 写进 mark word。之后再进来，只检查 ID 是否等于自己——不需要原子操作，也不需要栈上记录。这是为"同一把锁几乎总被同一根线程拿到"的场景设计的，比如单线程里反复调用一个同步集合。

它的代价在撤销：一旦有第二个线程来抢，就得把偏向状态撤掉，而**撤销必须在安全点上进行**（要确认原线程此刻不在同步块里）。这是一次 STW 级别的暂停，只是很短。为了减少撤销频率，HotSpot 还加了批量重偏向：同一类的对象被撤销到 20 次（`BiasedLockingBulkRebiasThreshold`）就整批重新偏向，到 40 次（`BiasedLockingBulkRevokeThreshold`）就不再给这个类用偏向锁了。这两个阈值在 JDK 8 上是 20 和 40（`-XX:+PrintFlagsFinal` 实测）。

还有一个容易忽略的默认值：JDK 8 的 `BiasedLockingStartupDelay` 是 4000（毫秒），意思是 JVM 启动后前 4 秒不开偏向锁——因为启动期对象大量创建、撤销频繁，开了反而更慢。JDK 17 上这个值变成了 0（实测），那时偏向锁本身已经默认关闭，延迟也就没意义了。

**第二档：轻量级锁。** 竞争出现后，线程在自己的栈帧里建一个 Lock Record，用 CAS 把对象头里的 mark word 换成指向这条记录的指针。成功就进入临界区；失败说明有人抢先，先自旋重试。

**第三档：重量级锁。** 自旋也拿不到，就膨胀成 `ObjectMonitor`，等锁的线程进入 `EntryList` 并阻塞（状态变成 `BLOCKED`）。这一步涉及内核态的 park/unpark，代价最高，但也最公平——排队总比空转烧 CPU 强。

关于自旋，有个版本细节值得说：JDK 6 之后是**自适应自旋**，自旋次数不是固定值，而是按"这个锁上一次自旋有没有成功"动态调整——上次成功了就多转几圈，上次失败了就少转甚至不转。JDK 8 的 flag 列表里已经没有 `UseSpinning` 这一项（`-XX:+PrintFlagsFinal` 里 grep 不到），说明它不是可配置开关，而是固定策略。

**版本变化必须单独讲，因为网上大量资料还停留在 1.6 的语境里：**

- JDK 8：`UseBiasedLocking = true`，默认开启（实测 `-XX:+PrintFlagsFinal`）。
- JDK 15：JEP 374 弃用偏向锁并**默认关闭**，理由是它带来的复杂度收益在新硬件上已经很小——偏向锁优化的是"同一线程重复加锁"，而生对象的创建和撤销成本、以及 safepoint 上的撤销开销，把收益吃掉了。
- JDK 17：默认值仍是 `false`；显式 `-XX:+UseBiasedLocking` 还能生效，但会打一条警告，原文是 `Option UseBiasedLocking was deprecated in version 15.0 and will likely be removed in a future release.`（实测）。
- JDK 21：这个参数已经不存在，`-XX:+UseBiasedLocking` 直接报 `Unrecognized VM option 'UseBiasedLocking'`（实测），JVM 起不来。

所以"锁升级"这条链在今天要打折：**运行在 JDK 15 及以上时，第一档基本不参与**，路径是"无锁 → 轻量级 → 重量级"。我引的是 JEP 374 的编号和它在 15 里的落地；参数具体在哪个版本被删掉，我没有逐版本核对，只知道 17 还在、21 已无。

偏向锁关掉之后，短临界区的加锁路径从"比较一次线程 ID"退回到"一次 CAS"，理论上更贵。具体贵多少取决于临界区长度和竞争程度，我没做基准，不在这里给数字——真要量就上 JMH，别用 `System.nanoTime()` 包一层循环，那种测法量到的大半是 JIT 预热和测量本身的开销。

另外，"锁升级"这个词本身不是规范术语，是 HotSpot 的实现策略。JLS 只要求 `synchronized` 提供互斥与可见性，怎么实现不关规范的事。换个 JVM（比如 OpenJ9）实现可能完全不同。

## 五、Monitor 里的三个队列

膨胀之后，锁的对象变成 `ObjectMonitor`，关键字段是 `_owner`、`_EntryList`、`_WaitSet`、`_cxq`、`_recursions`。理解它们的区别，比记住名字有用：

- **`_owner`**：当前持有锁的线程，只能有一个。`_recursions` 记重入次数，这就是 `synchronized` 可重入的实现——重入只是计数，不是重新排队。
- **`_EntryList` / `_cxq`**：抢不到锁的线程在这里排队，状态是 `BLOCKED`。它们等的是"锁被释放"这件事。
- **`_WaitSet`**：调用 `wait()` 主动让出的线程在这里，状态是 `WAITING`。它们等的是"有人 notify"，而且**在等锁的时候不参与竞争**。

![ObjectMonitor 的三个队列与两种等待](assets/juc-03-monitor.svg)

`BLOCKED` 和 `WAITING` 的区别在排查时很有用。我写了个最小验证：一个线程持锁睡觉，第二个线程去抢同一把锁，各自打印状态；等它们都结束，再让第三个线程在锁里 `wait()`，同样打印状态：

```text
waiting-for-lock = BLOCKED
in-waitSet = WAITING
```

这个差别直接决定 jstack 怎么读：一堆 `BLOCKED` 说明有人在临界区里待太久（或者死锁）；一堆 `WAITING` 说明在等条件，通常得看是谁该 `notify` 却没 `notify`。

几个容易记错的细节：

- **`wait()` 会释放锁**，`notify()` **不会**。`notify` 只是把 `WaitSet` 里的一个线程挪到 `EntryList`，锁仍然在调用者手里，要等它退出同步块才真正释放。
- **被唤醒的线程不保证立刻运行，也不保证抢到锁**。它得跟新来的线程重新竞争，甚至可能抢输——所以 `wait()` 必须写在 `while` 循环里，而不是 `if` 里。这不是风格问题，是正确性要求。
- **`wait` / `notify` 必须持有同一把锁**，否则抛 `IllegalMonitorStateException`。

## 六、锁消除与锁粗化：JIT 替你省掉的那些锁

这两条都属于 JIT 优化，不是语言保证——解释执行时不发生。

**锁消除**依赖逃逸分析。典型例子：

```java
public String concat(String a, String b) {
    StringBuffer sb = new StringBuffer();   // 内部全是 synchronized 方法
    sb.append(a).append(b);
    return sb.toString();
}
```

`sb` 没有逃出方法，别的线程拿不到它，那些 `synchronized` 就没有意义。C2 判断它不逃逸之后，直接把锁去掉。`EliminateLocks` 和 `DoEscapeAnalysis` 在 JDK 8 / 17 / 21 上默认都是 `true`（三个版本的 `-XX:+PrintFlagsFinal` 实测结果一致）。

**锁粗化**处理的是反方向：循环里反复加同一把锁，或者相邻两段同步块锁同一个对象，JIT 会把它们合并成一个大的临界区，减少进出锁的次数。

```java
for (int i = 0; i < 1000; i++) {
    synchronized (lock) { total += i; }   // 可能被粗化成整段一个锁
}
```

这两项优化解释了为什么"在单线程代码里用 `StringBuffer` 会慢"往往测不出来——它被消除了。也解释了为什么在 `synchronized` 块里塞一个耗时的 IO，会比你想的更糟：粗化之后，那个耗时操作可能连带把整段循环都锁住。

## 七、什么时候该换成 ReentrantLock

先看数据。同样是"抢一把被别人持有的锁"，两者行为不同：

```text
synchronized 等待者被打断后仍在等：true
lockInterruptibly 抛了 InterruptedException，退出等待
```

`Thread.interrupt()` 对 `synchronized` 的等锁线程无效——它不在可中断的等待点上。`ReentrantLock.lockInterruptibly()` 则可以退出，这在"超时放弃、任务取消"的场景里是刚需。

按能力列一张表：

| 需求 | `synchronized` | `ReentrantLock` |
| --- | --- | --- |
| 互斥 + 可见性 | 有 | 有 |
| 可中断地等锁 | 不支持 | `lockInterruptibly()` |
| 尝试加锁 / 超时 | 不支持 | `tryLock()` / `tryLock(timeout)` |
| 公平锁 | 不支持 | `new ReentrantLock(true)` |
| 多个条件队列 | 一把锁一个 `WaitSet` | 多个 `Condition` |
| 读写分离 | 不支持 | `ReentrantReadWriteLock` |
| 忘记释放 | 不可能（字节码保证） | 会永久泄漏 |
| JIT 优化（消除/粗化） | 支持 | 不支持（普通 Java 代码） |

选型我一般这么走：

- **默认用 `synchronized`**。它不会漏释放，代码短，JIT 能优化，jstack 里能直接看到持锁位置。
- **需要可中断、超时、公平、多条件队列**，才换 `ReentrantLock`。判断依据是"这个等待能不能被取消"，不是"哪个更快"。
- **读多写少且临界区短**，考虑 `StampedLock`（乐观读）；临界区里有 IO，什么锁都别用，先改结构。

还有一个和虚拟线程直接相关的坑，值得单独说。JDK 21 上，虚拟线程在 `synchronized` 块里阻塞会**钉住（pin）载体线程**——它没法被卸载，载体线程跟着一起卡住。用 `-Djdk.tracePinnedThreads=full` 能直接看到：

```text
VirtualThread[#28,vt-1]/runnable@ForkJoinPool-1-worker-1 reason:MONITOR
    java.base/java.lang.VirtualThread.parkNanos(VirtualThread.java:635)
    java.base/java/lang/Thread.sleep(Thread.java:507)
    Pin.lambda$main$0(Pin.java:6) <== monitors:1
```

同一段代码换成 `ReentrantLock` 包住 `sleep`，`tracePinnedThreads` 一条输出都没有（这两个结果都是在 JDK 21 上跑出来的）。据 JEP 491 的说明，JDK 24 起 `synchronized` 阻塞不再钉住载体线程；我只在 21 上验证了 pin 的存在，24 的行为没有验证。

所以"虚拟线程时代该用 `ReentrantLock`"这个说法有它的具体条件：**JDK 21 上、临界区里会阻塞（IO、`sleep`、`await`）时成立**。如果临界区里只是一段纯计算，`synchronized` 不会让虚拟线程 park，pin 也就无从谈起。

## 八、收束

`synchronized` 的机制可以压成三句话：锁的对象决定了互斥的范围（`this` 还是 `Class`）；锁的状态存在对象头里，随竞争程度从偏向走到重量级；一旦走到重量级，等锁的线程就在 `ObjectMonitor` 的队列里排着，`BLOCKED` 等的是锁，`WAITING` 等的是通知。

版本上要留意的两件事：偏向锁在 JDK 15 起默认关闭、21 上参数已经消失，所以"锁升级四级"的说法只在 JDK 8 上完全成立；JDK 21 的虚拟线程里，`synchronized` 里阻塞会 pin 载体线程，这一点直接影响了新代码的选型。

下一篇往外走一层：`volatile` 和 `synchronized` 都是"保证正确"，但很多时候我们还需要"不阻塞地保证正确"——CAS 与原子类。

---

_JUC 系列 03｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
