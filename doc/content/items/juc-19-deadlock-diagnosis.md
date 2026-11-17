# 死锁、活锁与饥饿：从线程栈里读出并发故障

> 标签：JUC、死锁、线程转储、故障排查

三十行代码就能让一个 JVM 变成植物人：进程还在，CPU 接近 0，日志停在某一行，接口全部超时，异常日志一条没有。我在本机复现这个状态只用了两个线程、两把锁和一次 `Thread.sleep`，然后把 `jstack` 的输出原样贴在下文——它比任何描述都直观。

这篇按"现象 → 在哪一层 → 为什么 → 如何验证"来组织：先把死锁这件事从条件讲到栈，再讲活锁和饥饿这两种看起来像死锁、其实不是的现象，最后落到 CPU 飙高、线程暴涨、队列堆积这几类线上最常见的问题，以及 JFR 和 async-profiler 在锁竞争上各自能看到什么。文中所有命令都在本机跑过，JDK 8u462 打底，17.0.16 和 21.0.9 的差异单独标出来。

## 一、四个条件，在 Java 里分别是什么形态

死锁的四个必要条件大家都背过，但真正决定"你能怎么修"的是它们在 Java 里的具体形态：

| 条件 | Java 里的样子 | 能不能破 |
| --- | --- | --- |
| 互斥 | `synchronized` 的 monitor、`ReentrantLock` 的独占模式 | 基本不能破，业务语义就要求互斥（改余额必须串行） |
| 持有并等待 | 已经拿到 A，再去拿 B | 能，`tryLock` 可以做到"拿不到就放手" |
| 不可剥夺 | monitor 不能被抢走，只能等持有者释放 | 不能。`lockInterruptibly` 只影响等待方，不影响持锁方 |
| 循环等待 | 线程 1 走 A→B，线程 2 走 B→A | 能，给资源排个全序，所有路径按同一方向取 |

所以工程上的修复几乎都落在最后两行。而 `synchronized` 只给你"循环等待"这一条路可走——它拿不到锁就阻塞，没有超时、没有非阻塞尝试、不能被中断。这不是风格问题，是 API 层面的结构性差异：用 `synchronized` 嵌套两把锁，你唯一的防线是顺序；用 `ReentrantLock`，你还有"限时"这条退路。

## 二、把死锁复现出来

```java
public class DlPair {

    private static final Object LOCK_A = new Object();
    private static final Object LOCK_B = new Object();

    static void transfer(boolean aFirst) throws InterruptedException {
        Object first = aFirst ? LOCK_A : LOCK_B;
        Object second = aFirst ? LOCK_B : LOCK_A;
        synchronized (first) {
            Thread.sleep(50);                 // 放大窗口：让另一条线程先拿到第二把锁
            synchronized (second) {
                System.out.println(Thread.currentThread().getName() + " done");
            }
        }
    }

    public static void main(String[] args) throws Exception {
        Thread t1 = new Thread(() -> { try { transfer(true);  } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }, "transfer-a-first");
        Thread t2 = new Thread(() -> { try { transfer(false); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }, "transfer-b-first");
        t1.start();
        t2.start();
        System.out.println("PID=" + ManagementFactory.getRuntimeMXBean().getName().split("@")[0]);
        t1.join();
        t2.join();
        System.out.println("finished");
    }
}
```

那段 `sleep(50)` 是我故意加的。真实代码里这个窗口是"取锁之后、发 SQL 之前"的几微秒，线上要靠几万次请求才撞上一次；`sleep` 只是把它拉到人眼可见的长度。**放大窗口不改变问题的性质，只是让它变得可观察**，这一点在下一篇讲竞态测试时还会反复用到。

跑起来的样子：进程不退出，`finished` 永远不打印，没有任何异常，`top` 里两个线程的 CPU 都是 0。顺带一个基线差异：`ProcessHandle.current().pid()` 是 Java 9 才有的，我在 JDK 8 上第一次编译就失败了，换成 `ManagementFactory.getRuntimeMXBean().getName()` 才通过。写"JDK 8 基线"的文章，这类小地方最容易翻车。

## 三、jstack 里到底该看哪几行

```bash
jstack <pid> > dump.txt
```

JDK 8u462 上抓到的原样输出（只留关键部分）：

```text
"transfer-a-first" #18 prio=5 os_prio=0 tid=0x00007bb3c8163800 nid=0x5c88e waiting for monitor entry [0x00007bb3933fe000]
   java.lang.Thread.State: BLOCKED (on object monitor)
	at DlPair.transfer(DlPair.java:15)
	- waiting to lock <0x00000006c51e34f0> (a java.lang.Object)
	- locked <0x00000006c51e34e0> (a java.lang.Object)
	at DlPair.lambda$main$0(DlPair.java:22)
	at DlPair$$Lambda$1/471910020.run(Unknown Source)
	at java.lang.Thread.run(Thread.java:750)

Found one Java-level deadlock:
=============================
"transfer-b-first":
  waiting to lock monitor 0x00007bb3140024f8 (object 0x00000006c51e34e0, a java.lang.Object),
  which is held by "transfer-a-first"
"transfer-a-first":
  waiting to lock monitor 0x00007bb35c006648 (object 0x00000006c51e34f0, a java.lang.Object),
  which is held by "transfer-b-first"

Java stack information for the threads listed above:
===================================================
"transfer-b-first":
	at DlPair.transfer(DlPair.java:15)
	- waiting to lock <0x00000006c51e34e0> (a java.lang.Object)
	- locked <0x00000006c51e34f0> (a java.lang.Object)
...
Found 1 deadlock.
```

三段话就够读完它：

1. **`BLOCKED (on object monitor)` 才是"在等锁"。** 同一个 JVM 里还有 `WAITING (parking)`、`TIMED_WAITING (sleeping)`，那些是等条件、等队列、等超时，不是抢 monitor。先把状态看错，后面全错。
2. **`- waiting to lock <X>` 是"我要的"，`- locked <Y>` 是"我手里的"。** 两条线程的 X/Y 正好互换，环就成立了。地址是 JVM 打印的对象标识，不是稳定的业务 ID——中间做过一次 GC，同一个对象在两次 dump 里的地址可能变，别拿它跨时间比对。
3. **`Found one Java-level deadlock` 是 JVM 自己算的。** 它内部维护了一张 wait-for 图，发现环就打出来，还替你把"谁持有谁在等"翻译成了线程名。这一段不需要你手工拼图，直接抄进工单就行；结尾 `Found 1 deadlock.` 是计数，多个环会累加。

版本差异都在细节里，我三个版本都跑了一遍：

- **线程头**：JDK 8 是 `#18 prio=5 os_prio=0 tid=... nid=0x5c88e`；17 多了 `cpu=0.65ms elapsed=5.67s`；21 在线程号后面再插一个 OS 线程号，变成 `"transfer-a-first" #28 [502581] prio=5 ... nid=502581`。
- **`nid` 的进制变了**：8 和 17 打十六进制（`nid=0x6d83a`），21 打十进制（`nid=502581`）。这件事直接影响下面"CPU 飙高"那一节的换算步骤，照着老文章 `printf '%x'` 在 21 上会找不到线程。
- **lambda 的类名**：8 是 `DlPair$$Lambda$1/471910020`，17/21 是 `DlPair$$Lambda$1/0x000071253c000a08`。
- **栈底**：`java.lang.Thread.run(Thread.java:750)` 在 17/21 上变成 `java.base@17.0.16/Thread.java:840`。

结论是别用行号或固定字符串去 grep 这些字段。我自己习惯只 grep `waiting to lock` 和 `Found`，其余靠人读。

还有一处措辞差异值得记住：`Found one Java-level deadlock` 这段覆盖两种锁，写法不一样。monitor 写 `waiting to lock monitor 0x..., which is held by`；`ReentrantLock` 写 `waiting for ownable synchronizer 0x..., (a java.util.concurrent.locks.ReentrantLock$NonfairSync), which is held by`。我用 `ReentrantLock` 复现同一个环时，先按 `waiting to lock` 去 grep，一条没命中，差点以为检测失效。

`-l` 补的是另一半信息：每根线程末尾会多一段 `Locked ownable synchronizers`，列出它**手里**的锁。同一份 dump，带 `-l` 有 20 处这段，不带是 0 处。环没闭合时（比如持锁线程正在做 IO、还没走到第二个 `lock()`），"我在等谁"和"我拿着什么"对不上，这段就是唯一的线索。代码里自检也分两个 API：`findMonitorDeadlockedThreads()` 只看 monitor，要连 AQS 一起查得用 `findDeadlockedThreads()`。

## 四、四个入口，其中一个有坑

- **`jstack <pid>`**：最常用。要 `-l` 才带锁的附加信息（`ownable synchronizers`），排查 `ReentrantLock` 时有用——`synchronized` 的 monitor 信息不加 `-l` 也有。
- **`jcmd <pid> Thread.print`**：内容和 jstack 一样，前面多打一行 PID 和时间戳。容器镜像里经常只留了 `jcmd`，或者 `jstack` 因为 `/tmp` 权限 attach 失败，这时它是替代品。
- **`kill -3 <pid>`**：把 dump 打到进程的 stdout（`nohup.out` 或容器日志）。线上没权限 attach 时的最后一招，代价是它混在业务日志里，得靠时间戳切。
- **`arthas thread -b`**：只打"挡住别人的那一根"，输出短到可以直接贴群里。Arthas 3.7.2 + JDK 8u462 的实测输出：

```text
"transfer-a-first" Id=18 BLOCKED on java.lang.Object@7aea9177 owned by "transfer-b-first" Id=19
    at DlPair.transfer(DlPair.java:15)
    -  blocked on java.lang.Object@7aea9177
    -  locked java.lang.Object@1f2d4bcc <---- but blocks 1 other threads!
    at DlPair.lambda$main$0(DlPair.java:22)
    at DlPair$$Lambda$1/471910020.run(Unknown Source)
    at java.lang.Thread.run(Thread.java:750)
```

`<---- but blocks 1 other threads!` 是它的价值所在：它替你算好了"这根线程卡住了几个"。线程多的时候，`jstack` 里几十个 BLOCKED 长得一模一样，`thread -b` 能直接把你送到源头。注意它只报"挡住别人"的线程，单纯自己在等、没挡住任何人的线程不会出现。

还有一个可以写进代码的入口：`ThreadMXBean.findDeadlockedThreads()`。在一个 JVM 内起一根低频看门狗线程，检出后把线程名、持锁者、栈顶打出来：

```java
ThreadMXBean mx = ManagementFactory.getThreadMXBean();
long[] ids = mx.findDeadlockedThreads();          // wait-for 图上的环检测
if (ids != null) {
    for (ThreadInfo ti : mx.getThreadInfo(ids, true, true)) {
        LockInfo lock = ti.getLockInfo();
        log.error("deadlock thread={} waitingOn={} owner={} at={}",
                ti.getThreadName(),
                lock == null ? "-" : Integer.toHexString(lock.getIdentityHashCode()),
                ti.getLockOwnerName(),
                ti.getStackTrace()[0]);
    }
}
```

实测输出（100ms 内检出，两条线程一条都不少）：

```text
detected 2 deadlocked threads after 100ms
  thread=acct-b state=BLOCKED waitingOn=87aac27 owner=acct-a
    at DlSelfCheck.transfer(DlSelfCheck.java:16)
  thread=acct-a state=BLOCKED waitingOn=816f27d owner=acct-b
    at DlSelfCheck.transfer(DlSelfCheck.java:16)
```

**这个坑我踩过**：第一版我把检测写成独立的小程序，去"检测"业务进程，结果一直打印 `no deadlock`。`ThreadMXBean` 是 JVM 内部的视图，跨进程看不到别人的线程——要检测只能在业务进程内跑，或者走 `jstack`/`jcmd` 这种 attach 通道。低级错误，但我确实先写错了一次。

最后一个操作习惯：**dump 抓三次，间隔几秒**。一次 dump 是快照，你分不清"稳定卡住"和"刚好路过"。判据很干脆——三次都停在同一个 `waiting to lock` 上，是死锁或长事务；三次里等的人一直在换，是竞争激烈但没死；三次里线程数在涨，是泄漏或重连风暴。

## 五、三种"像死锁但不是"的状态

| 状态 | jstack 里的样子 | 通常意味着 | 下一步 |
| --- | --- | --- | --- |
| `BLOCKED` | `waiting for monitor entry` | 抢 monitor 没抢到：竞争或死锁 | `thread -b` 看持锁者在干什么 |
| `WAITING (parking)` | `at Unsafe.park` → `LinkedBlockingQueue.take` / `Condition.await` | 在等条件，可能是正常的空闲消费 | 看上游有没有 `put`/`signal`，别急着当故障 |
| `TIMED_WAITING (sleeping)` | `Thread.sleep` / `parkNanos` | 带超时的等待，通常是重试退避 | 所有线程都停在这，说明在等下游 |
| `RUNNABLE` 但业务不动 | 栈停在业务方法里 | 死循环、正则回溯、`while(!flag)` 忙等 | `top -H` 找那根真在烧 CPU 的线程 |

最后一行值得单独说：**`RUNNABLE` 不等于在烧 CPU**。Linux 上 socket 读也是 `RUNNABLE`（阻塞在系统调用里，JVM 没有更细的状态可报），所以"全是 RUNNABLE"既可能是死循环，也可能是在等网络。区分办法只有一个：`top -H -p <pid>` 看那根线程的 CPU 占比。

## 六、活锁：tryLock 把死锁换成了"两边都失败"

把第二节的代码改成 `tryLock` 加超时，看起来就"解决"了：

```java
static boolean transferTimed(ReentrantLock first, ReentrantLock second) throws InterruptedException {
    if (!first.tryLock(100, TimeUnit.MILLISECONDS)) {
        return false;
    }
    try {
        Thread.sleep(120);                                   // 制造"持有 A 去等 B"的窗口
        if (!second.tryLock(100, TimeUnit.MILLISECONDS)) {
            System.out.println(Thread.currentThread().getName() + " 放弃，回滚");
            return false;
        }
        try {
            return true;
        } finally {
            second.unlock();
        }
    } finally {
        first.unlock();
    }
}
```

实测输出：

```text
timed-b-then-a 放弃，回滚
timed-a-then-b 放弃，回滚
t3 ok=false
t4 ok=false
```

没死锁，但两笔转账都没成功。如果上层逻辑是"失败就立刻重试"，两条线程会以完全相同的节奏再次相撞：都拿到第一把、都在 100ms 后放弃、都立刻重来。CPU 上去了，业务零进展，`jstack` 里看不到一个 `BLOCKED`——只有两条正在重试的 `RUNNABLE` 栈。这就是活锁，它比死锁难查，因为没有任何"卡住"的证据。

修法三条，按有效性排：

1. **打破对称**：按 id 决定谁优先重试（小的先试，大的退让 50ms）。活锁的根源就是两个参与者的策略完全一样，只要有一侧让步，碰撞概率立刻塌下去。
2. **随机退避**：`ThreadLocalRandom.nextLong(1, 10)` 毫秒起步，重试次数指数放大。纯随机在两侧步调接近时仍会撞，但配合上限够用了。
3. **重试上限 + 失败出口**：超过 N 次直接失败，把决定权交回业务。没有上限的重试在活锁里就是死循环。

## 七、饥饿：不是没锁，是总轮不到

饥饿的线程状态和正常等锁一样，都是 `BLOCKED` 或 `WAITING`，区别在"等多久"和"为什么轮不到"。三种现实形态：

- **非公平锁 + 长临界区。** `ReentrantLock(false)`（默认）允许新来的线程插队，临界区一长，先到的线程就一直被插。换成 `new ReentrantLock(true)` 能保证先来先得，代价是每次唤醒都要维护队列顺序，吞吐会掉——具体掉多少要看临界区长度，我没量过，不编数字。
- **读写锁的写者饥饿。** `ReentrantReadWriteLock` 在非公平模式下不保证写者优先，读多写少时源源不断的读请求会把写线程压住；`StampedLock` 的乐观读更是完全不排队。写操作对延迟敏感时，这一条比死锁更容易出问题。
- **线程池饥饿。** 一个池子里混着快任务和慢任务，慢任务占满核心线程，快任务在队列里排队；更隐蔽的是"任务里再往同一个池提交子任务并等结果"，池满时父子互相等，这是死锁的变体。

判据：连续几次 dump，同一根线程都停在等锁/等条件上，而且它自己的 CPU 时间是 0（JDK 17+ 的线程头里有 `cpu=` 字段，或者 `top -H` 里那根线程的 CPU 恒为 0），同时队列里有任务在堆。这时候不是"锁坏了"，是调度策略让它排不上。

## 八、性能瓶颈：五类现象，各自一条路径

![先定层，再定原因：现象 → 在哪一层 → 证据](assets/juc-19-fault-layers.svg)

**CPU 飙高。** 三步定位：

```bash
top -H -p <pid>                      # 找出最热的线程 tid
printf '%x\n' <tid>                  # JDK 8/17：转十六进制；JDK 21 的 nid 已是十进制，跳过这步
jstack <pid> | grep -A 30 "nid=0x<hex>"   # JDK 21 上直接 grep "nid=<tid>"
```

命中的线程决定方向：是业务线程 → 死循环、忙等、算法退化、正则回溯；是 `GC task thread` → `jstat -gcutil <pid> 1000` 看 GC 时间和 CPU 是否同步飙；是 `C2 CompilerThread` → 启动期正常，稳态还高说明代码在被反复去优化（`-XX:+PrintCompilation` 能看到 `made not entrant` 的刷屏）。

**线程暴涨。** 先数，再归类：

```bash
jcmd <pid> Thread.print | grep -c '^"'                                   # 总数
jcmd <pid> Thread.print | grep '^"' | awk -F'"' '{print $2}' \
  | sed 's/[0-9]\+//g' | sort | uniq -c | sort -rn | head                # 按线程名前缀聚合
```

判据看增长的相关性：与 QPS 同向涨 → 每请求 `new Thread`；与连接数同向涨 → 每连接一线程（常见于自研 RPC、旧版 HTTP client）；周期性锯齿 → 定时任务重入或连接池反复重建；只涨不落 → 线程池泄漏（`submit` 了不结束的任务）。

**队列堆积。** 分两种，看工作线程在干什么：全部停在 `LinkedBlockingQueue.take`（`WAITING`）说明生产不足，是正常的空闲；停在业务代码里且 `RUNNABLE`、队列还在涨，说明消费慢于生产。想看队列里到底堆了多少，不改代码的办法是数对象：

```bash
jcmd <pid> GC.class_histogram | grep -E 'LinkedBlockingQueue\$Node|ArrayBlockingQueue'
```

`jcmd help` 里这个命令的 Impact 标的是 `High`（堆越大越慢，还可能带着一次 GC），线上别在高峰跑；`-all` 会把不可达对象也数进去，结果里混着待回收的，适合粗看数量级。

**线程池把自己锁死。** 这一类比前三条隐蔽，形态是：核心线程全被占满，队列堆着，而每个占着线程的任务都在等一个"要进同一个池才能跑"的子任务。`jstack` 里所有 `pool-N-thread-M` 都停在 `Future.get` 或 `CompletableFuture.join`，队列里的任务永远等不到线程。判据很直接——工作线程数等于 `corePoolSize` 或 `maximumPoolSize`，且每个栈都在等一个未完成的结果。修法是给子任务单独一个池，或者用 `ForkJoinPool`/`CompletableFuture` 的异步链而不是阻塞等待。

**吞吐下降但 CPU 不高。** 这类问题的答案通常不在 JVM 里：大面积 `BLOCKED` 是锁竞争，大面积 `WAITING (parking)` 是等下游（连接池耗尽、DB 慢查询、RPC 超时），`RUNNABLE` 且栈停在 `socketRead0` 也是等下游。用 `-e wall` 采样比 `-e cpu` 有用，因为 CPU 火焰图上根本看不到等待。

## 九、锁竞争：JFR 与 async-profiler 各自看到什么

JFR 常开成本低，`jdk.JavaMonitorEnter` 是我最常用的一个事件。JDK 17.0.16 上实测的一段：

```text
jdk.JavaMonitorEnter {
  duration = 10.1 ms
  monitorClass = java.lang.Object (classLoader = bootstrap)
  previousOwner = "worker-4" (javaThreadId = 29)
  address = 0x7C6290000FD0
  eventThread = "worker-5" (javaThreadId = 30)
  stackTrace = [
    Contend.lambda$main$0(long) line: 13
    java.lang.Thread.run() line: 840
  ]
}
```

价值全在 `previousOwner`：`jstack` 只告诉你"在等哪个对象"，JFR 直接告诉你是**哪根线程**持有它。但它是按阈值过滤的——同一段 16 线程抢一把锁的程序，async-profiler 的 `lock` 事件采到 132,738 个样本，JFR 的 `jdk.JavaMonitorEnter` 只落了 5 条事件，因为它只记"等得够久"的那几次进入。所以这个事件的计数不能当争用次数用，只能当"最痛的几次"看。要看总量，还是得靠采样器。

async-profiler 用 Arthas 3.7.2 自带的那份，JDK 8 上以 agent 方式加载：

```bash
java -agentpath:/path/to/libasyncProfiler-linux-x64.so=start,event=lock,file=lock.txt -cp . Contend
```

输出（节选）：

```text
Total samples       : 132738

--- 118745958586 ns (99.95%), 132664 samples
  [ 0] java.lang.Object
  [ 1] Contend.lambda$main$0
  [ 2] Contend$$Lambda$1/531885035.run
  [ 3] java.lang.Thread.run
```

`[0] java.lang.Object` 就是 monitor 本身，它没有方法名，只有类名；真正的信息在 `[1]`——谁在拿这把锁。这里有个容易误读的地方：**`-e lock` 量的是"等锁的时间"，不是"持锁的时间"**，火焰图越宽说明等得越久，不代表那行代码本身贵。要区分"锁太粗"（持有时间长）和"抢得太凶"（等待多），得配 `-e wall` 一起看：wall 里线程大量停在 `park`/monitor enter 是被挡住，停在业务方法内部才是真在算。

## 十、能落到代码里的四条

![破坏循环等待的两种写法，代价不一样](assets/juc-19-lock-order.svg)

1. **固定顺序。** 给资源一个全序，所有路径按同一方向取。本文那版按账户 id 排序的实现，实测两条线程都正常完成（`alive=false,false`）。要注意顺序必须覆盖**所有**调用方，一处例外就等于没做；跨模块时把"按 id 排序取锁"封成一个公共方法，别指望每个调用点自觉。
2. **限时 + 退避。** `tryLock(timeout)` 加随机退避加上限。它不保证成功，但保证"不会永远卡住"，适合锁来自不同模块、无法统一顺序的场景。
3. **缩小临界区，锁里别调外部。** 锁里做 RPC、读文件、写同步日志，会把"锁竞争"变成"锁 + IO"，等待时间从微秒级跳到毫秒级，任何锁都撑不住。这一条比调锁参数有效得多。
4. **自检与回归。** 进程内挂一根低频看门狗跑 `findDeadlockedThreads()`，成本很低（具体数值我没量，别当结论）；CI 里加一个"两边同时反向操作"的并发用例，专门覆盖锁顺序的回归。

## 十一、收束

死锁的排查成本几乎全在"确认层"这一步：确认是等锁而不是等 IO，确认是环而不是竞争，确认是哪两把锁。这三件事 `jstack` 都能回答，前提是你会读那三行字，并且知道在 17 和 21 上它们长得不太一样。

工具只能救已经发生的事故。下一篇换个方向：在它上线之前，怎么把这种"几万次才撞一次"的问题变成"每次都撞"的测试用例，以及怎么判断一个并发优化到底是真快了还是测量方法错了。

---

_JUC 系列 19｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
