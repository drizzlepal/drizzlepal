# 线程与 ThreadLocal：值到底挂在谁身上

> 标签：JUC、线程状态、ThreadLocal

两个线上现象把这篇的两个话题连在一起：一个定时任务在 `shutdownNow()` 之后还在跑，因为它卡在 `synchronized` 块里等锁，中断对它无效；另一个是线程池复用的工人线程读到了上一个请求的租户 ID，接口把别人的数据返回了出去。前者是线程状态和中断语义没弄清，后者是 ThreadLocal 的生命周期比任务长。

下面所有输出都是在这台机器上跑出来的：JDK 8u462、17.0.16、21.0.9（Liberica）。三个版本行为一致的地方我直接给结论，有差异的单独标出来。

## 一、start() 不是"启动线程的写法"，run() 也不是

`Runnable` 是任务，`Thread` 是执行体。把 `run()` 直接调一下，它就是个普通方法调用：

```java
Thread t = new Thread(() -> System.out.println("run() 里看到的线程名="
        + Thread.currentThread().getName()), "worker");
t.run();     // run() 里看到的线程名=main
t.start();   // run() 里看到的线程名=worker
```

`start()` 走 `start0()`（native，最终到 `JVM_StartThread`）：分配栈、把线程登记进 `ThreadGroup`、状态从 `NEW` 推到 `RUNNABLE`，之后由 JVM 回调 `run()`。它只允许成功一次，第二次调用抛 `IllegalThreadStateException`——状态机不给 `TERMINATED` 回到 `RUNNABLE` 的路。

要返回值就用 `Callable` 配 `FutureTask`，或者直接交给线程池。手写 `new Thread` 只适合那种确实只有一根的线程（一个独立心跳、一个单例守护任务），其余情况线程池的队列、拒绝策略和线程命名都会替你省事。

还有一个和"谁执行"有关的坑：`run()` 里抛出的异常，`execute()` 提交时会交给 `Thread.UncaughtExceptionHandler`，默认实现往 `System.err` 打一段栈；而 `submit()` 提交的任务，异常被 `FutureTask` 抓住塞进 `Future`，不调 `get()` 就永远看不到。所以"任务明明抛异常了，日志里什么都没有"通常是 `submit()` 配了个没人读的 `Future`。要在这类地方留住异常，要么统一在任务里 try-catch，要么给线程池的线程工厂装上自己的 `UncaughtExceptionHandler`——注意它只对 `execute()` 路径生效。

## 二、六种状态，只有六种

`Thread.getState()` 返回 `Thread.State` 枚举，没有第七种。实测（JDK 17，8 与 21 结果相同）：

```text
NEW -> NEW alive=false
TERMINATED -> TERMINATED alive=false
BLOCKED(等 synchronized) -> BLOCKED alive=true
interrupt 之后仍 -> BLOCKED alive=true
TIMED_WAITING(sleep) -> TIMED_WAITING alive=true
WAITING(wait) -> WAITING alive=true
WAITING(在 join 上) -> WAITING alive=true
```

三个容易记错的地方：

- **读 socket 的线程是 `RUNNABLE`**。它在内核里阻塞，JVM 看不到，`getState()` 只告诉你"这个线程没在等 JVM 的锁或通知"。所以线程池监控里 `RUNNABLE` 数高，既可能是 CPU 打满，也可能全卡在数据库连接上。
- **`interrupt()` 打不断 `BLOCKED`**。第四行就是证据：对等 monitor 的线程调 `interrupt()`，状态仍是 `BLOCKED`，它要等锁释放才继续，然后才发现自己被打断过。要中断这类代码只能换可中断的锁（`lockInterruptibly()`，见 06 篇）或加超时。
- 状态是**观察值**，不是调度指令。看到 `RUNNABLE` 不代表正在 CPU 上跑，看到 `WAITING` 也不代表马上会被唤醒。

线上判断状态别靠猜，`jcmd <pid> Thread.print` 的输出里，每个线程头一行是摘要，第二行才是 `Thread.State`：

```text
"wait-monitor"  #23 ... waiting for monitor entry  [...]
   java.lang.Thread.State: BLOCKED (on object monitor)
"in-wait"       #24 ... in Object.wait()  [...]
   java.lang.Thread.State: WAITING (on object monitor)
"in-await"      #26 ... waiting on condition  [...]
   java.lang.Thread.State: WAITING (parking)
"in-sleep"      #25 ... waiting on condition  [...]
   java.lang.Thread.State: TIMED_WAITING (sleeping)
```

注意后两行：`sleep` 和 `LockSupport.park` 的摘要都是 `waiting on condition`，只有 `State` 后面的括号能区分（`sleeping` / `parking`）。只看摘要会把"等锁条件"和"定时睡"混在一起，这是读线程栈时最常见的误判。`waiting for monitor entry` 才是 `BLOCKED`，它对应的是 `synchronized` 的入口队列。

下面这张图把六条边放在一起：`NEW` 只有 `start()` 一条出口，`RUNNABLE` 有三个岔口（抢不到 monitor、主动无限等、带超时等），三条岔路最后都落到 `TERMINATED`。

![线程的六种状态与转换](assets/juc-04-thread-states.svg)

## 三、interrupt 是一个标志位，不是一个"停止"命令

`interrupt()` 干两件事：把目标线程的中断标志置 true；如果目标线程正卡在 `sleep` / `wait` / `join` / `LockSupport.park` 上，把它唤醒并让它抛 `InterruptedException`。

关键在于**抛异常时标志被清掉**：

```java
try {
    Thread.sleep(3000);
} catch (InterruptedException e) {
    // 此刻 Thread.currentThread().isInterrupted() == false
}
```

我实测过这一点，也实测了 `interrupted()` 和 `isInterrupted()` 的差别：

```text
先 isInterrupted=true 再 interrupted=true 之后 isInterrupted=false
```

`interrupted()` 是"读并清"，`isInterrupted()` 是"只读"。所以 catch 块里如果不打算退出，要自己决定：继续跑就把标志补回去（`Thread.currentThread().interrupt()`），否则收尾退出。AQS 里的 `parkAndCheckInterrupt()` 就属于前者——它把 `Thread.interrupted()` 的结果交给上层记录，最后用 `selfInterrupt()` 把标志补回来（05 篇细说）。

对于不进任何阻塞点的循环，中断只能靠自觉检查：

```java
while (!Thread.currentThread().isInterrupted() && hasMore()) {
    // 每轮查一次。用 isInterrupted()，不要用 interrupted()，后者会把标志吃掉
    doOneBatch();
}
```

线程池 `shutdownNow()` 返回的是"还没开始执行的任务"，正在跑的任务只能被 `interrupt()` 提示一下。任务不理这个提示，`awaitTermination` 就等不到——这是"服务已经停了但线程还在"最常见的原因。

NIO 的 `InterruptibleChannel` 是另一套：线程在 `read` / `write` 上被中断时，channel 会被关闭，调用方收到 `ClosedByInterruptException`，同时中断标志保持为 true。所以"中断一个卡在 socket 读上的线程"确实有效，但代价是这条 channel 废了。Netty 这类框架宁愿用 selector 的 `wakeup()` 自己管生命周期，也不愿让一次中断把连接打掉。

## 四、join / sleep / wait / yield：四件不同的事

| 方法 | 谁等谁 | 释放锁吗 | 响应中断 |
| --- | --- | --- | --- |
| `sleep(n)` | 自己停 n 毫秒 | 不释放任何锁 | 抛 `InterruptedException` |
| `join(n)` | 等另一根线程结束 | 释放目标 Thread 对象的 monitor | 抛 `InterruptedException` |
| `wait(n)` | 等 notify | 释放当前持有的 monitor | 抛 `InterruptedException` |
| `yield()` | 让出 CPU 的提示 | 不释放 | 不抛，也不清标志 |

`join` 的实现就是 `wait`。JDK 17 的 `Thread.join(long)` 是这样的：

```java
public final synchronized void join(final long millis) throws InterruptedException {
    if (millis > 0) {
        if (isAlive()) {
            final long startTime = System.nanoTime();
            long delay = millis;
            do {
                wait(delay);
            } while (isAlive() && (delay = millis -
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime)) > 0);
        }
    } else if (millis == 0) {
        while (isAlive()) {
            wait(0);
        }
    }
}
```

`synchronized` 加在方法上，锁的是 `Thread` 实例；线程退出时 JVM 会对它 `notifyAll`。这解释了两件事：为什么自己在 `Thread` 对象上调 `wait` / `notify` 会干扰 `join`（文档明确不建议），以及为什么"线程结束"这个事件本身不需要额外的锁来保护。

`sleep` 不释放锁，这一点排查死锁时经常被漏掉：一个线程 `synchronized` 住之后 `sleep(10s)`，别的线程照样进不来。`wait` 相反，它必须已经持有 monitor（否则 `IllegalMonitorStateException`），而且会把 monitor 完全放开——这就是 06 篇 `Condition.await` 语义的来源。

`yield()` 只是提示。Linux 上它落到 `sched_yield`，没有同优先级可运行线程时基本立刻返回。拿它做"让对方先跑完"是错的，同步要靠锁或信号，不靠礼让。

## 五、守护线程：JVM 退出的条件

JVM 退出的条件是**没有非守护线程在跑**，不是"main 结束"。守护线程会被直接掐掉：

```java
Thread d = new Thread(() -> {
    try {
        Thread.sleep(3000);
    } finally {
        System.out.println("finally 执行了");
    }
});
d.setDaemon(true);
d.start();
System.out.println("main 返回");
```

JDK 17 上输出只有 `main 返回`，`finally` 那行没出现。这不是 JVM 的 bug，`finally` 本来就不保证执行——线程被强行终止时栈直接没了，没有地方跑收尾代码。

两个约束：`setDaemon` 必须在 `start()` 之前调（启动后调抛 `IllegalThreadStateException`），子线程默认继承父线程的守护属性。心跳上报、指标采集这类"主流程结束就该停"的活适合守护线程；要落盘、要提交事务的活不行。

还有一点容易踩：`Executors` 的 `DefaultThreadFactory` 造出来的是**非守护线程**。所以"我把任务丢进线程池，它总不会拦住 JVM 退出吧"这个假设是错的——池里的工人线程没关，JVM 就不退。要么 `shutdown()` 之后 `awaitTermination`，要么在自定义 `ThreadFactory` 里显式 `setDaemon(true)`，但后者会让池在退出时被硬切，未完成的活一样丢。

## 六、ThreadLocal：值挂在 Thread 上，不在 ThreadLocal 上

`ThreadLocal` 这个名字容易让人以为值存在它自己身上。实际结构是反的：值存在 `Thread` 里。

```text
Thread
 └─ threadLocals: ThreadLocalMap            // 每个线程一个，懒创建
     └─ Entry[] table                        // 初始 16，阈值 len*2/3
         └─ Entry extends WeakReference<ThreadLocal<?>>
             ├─ key（弱引用）→ ThreadLocal 对象
             └─ value（强引用）→ 你 set 进去的对象
```

`set` 的路径：

```java
public void set(T value) {
    Thread t = Thread.currentThread();
    ThreadLocalMap map = getMap(t);       // t.threadLocals
    if (map != null) map.set(this, value);
    else createMap(t, value);             // 第一次 set 才建表
}
```

`ThreadLocalMap.set` 定位槽位用 `key.threadLocalHashCode & (len - 1)`，`threadLocalHashCode` 在 `ThreadLocal` 实例创建时从全局 `AtomicInteger` 取，每次加 `0x61c88647`——黄金分割常数，也就是常说的斐波那契散列，好处是连续创建的 `ThreadLocal` 实例散得开。冲突处理是线性探测（`nextIndex(i, len)` 就是 `i+1` 回绕），不是链表，也没有树化。`get` 走快路径 `getEntry`（只查散列位置），未命中再 `getEntryAfterMiss` 沿探测链往后找，路上遇到 key 为 null 的槽位顺手 `expungeStaleEntry`。

这里有个设计上的选择值得说清：`ThreadLocalMap` 的 key 是 **ThreadLocal 实例**，不是 Thread。所以一个 `ThreadLocal` 对象（比如某个 `static final` 常量）可以同时服务所有线程，每个线程在**自己那张表**里有一条记录。反过来，如果按 `Map<Thread, Object>` 来实现，每加一个变量都要一张全局表、一把全局锁，线程死了还得有人清理；挂在 Thread 上就变成了无锁的——写自己那张表不需要同步。

`withInitial` 只是把"没有值时算一个默认值"封起来：

```java
private static final ThreadLocal<SimpleDateFormat> FMT =
        ThreadLocal.withInitial(() -> new SimpleDateFormat("yyyy-MM-dd HH:mm:ss"));
```

它省掉的是判空，不是 `remove`。第一次 `get()` 时 `setInitialValue()` 会调 `initialValue()` 并把结果写进表里——从这一刻起，这个线程的表里就有了一条 Entry，线程池场景下该清的还是得清。

![ThreadLocal 的引用关系与线程池里的残留](assets/juc-04-threadlocal.svg)

### 弱引用解决的是哪一半问题

key 是弱引用，意味着"`ThreadLocal` 对象本身没人引用了，它可以被回收"。但回收之后 `Entry` 对象还在 `table` 里，`value` 还是强引用——只要这根线程活着，那块内存就还不掉。

我用反射把 `Thread.threadLocals` 的槽位打出来看（JDK 17，需要 `--add-opens java.base/java.lang=ALL-UNNAMED`）：

```text
刚 set 完       槽位容量=16 已用=1 陈旧 key=0 [key=ThreadLocal@7440e464 value=[B@49476842]
ThreadLocal 对象是否已被回收=true
GC 之后         槽位容量=16 已用=1 陈旧 key=1 [key=null(已被回收) value=[B@49476842]
```

`ThreadLocal` 对象被回收了，那 1KB 数组还在表里挂着，key 那一格变成 null。这就是"弱引用防不住泄漏"的现场。

而且清理是顺带的：`set` 结尾调 `cleanSomeSlots(i, sz)`，从插入位置往后扫 `log2(n)+1` 个槽位，扫到陈旧的就 `expungeStaleEntry`；只有 `rehash()` 和 `expungeStaleEntries()` 才全表清。所以陈旧槽位可能在表里躺很久。同一次实验里，紧接着又 `set` 了一个新的 `ThreadLocal`，那个陈旧槽位仍然在（`陈旧 key=1`）。

线程池把这个问题放大了一个量级：

```text
A tid=22 写入后读=任务A留下的 未 remove
B tid=22 读到=任务A留下的
C 在 remove 之后读到=null
```

同一个 `tid`，第二个任务读到了第一个任务写的值。业务代码里这一格通常是"当前登录用户"或"租户 ID"，后果不用多说。

规矩只有一条：**在线程池里用 ThreadLocal，就在 `finally` 里 `remove()`**。

```java
CTX.set(ctx);
try {
    handle();
} finally {
    CTX.remove();      // 不是 set(null)：set(null) 会留下 key 还在、value 为 null 的槽位
}
```

`set(null)` 和 `remove()` 不等价，前者保留 Entry，后者把 key 和 value 都断掉并触发清理。

## 七、InheritableThreadLocal：继承发生在建线程那一刻

`InheritableThreadLocal` 的值能传给子线程，机制在 `Thread` 的构造里：

```java
// Thread.init(...)
if (inheritThreadLocals && parent.inheritableThreadLocals != null)
    this.inheritableThreadLocals =
        ThreadLocal.createInheritedMap(parent.inheritableThreadLocals);
```

`createInheritedMap` 复制父线程那张表，复制时对每个值调 `childValue(parentValue)`，所以可以在这里加工。实测（JDK 17）：

```text
new Thread 看到=main-child           // childValue 生效
子线程改完后 main 看到=main           // 子线程的修改不影响父线程
poolB 首个任务看到=poolA-worker-child // 池 B 的工人由池 A 的工人创建，继承的是它
pool 任务1 看到=main-child
pool 任务2 看到=main-child（main 此刻是 main 后来改的）
```

第三行是重点：继承的是**创建这根线程的那个线程**的值，不是提交任务的那个线程的值。第四、五行说明工人线程建好之后就不再跟随，`main` 后来改成什么都不影响池里的任务。

所以"用 ITL 在线程池里传上下文"只在池刚建、工人线程由提交线程创建的那一次成立。池预热过，或者工人由别的线程创建过，就失效；跨池传递（父任务在 A 池，子任务提交到 B 池）更是必然失效。

三种能用的做法：

1. **显式传参**。最笨也最可靠：`handle(ctx)`，不要 `CTX.get()`。业务方法多一个参数，比线上查串数据便宜。
2. **装饰任务**。提交时在调用线程取快照，在工人线程里 `set` / `finally remove`。Spring 的 `TaskDecorator` 就是干这个的，`@Async` 配上它能把 MDC 和自定义上下文带过去。
3. **TTL（TransmittableThreadLocal）**。`TtlRunnable.get(task)` / `TtlExecutors.getTtlExecutorService(pool)` 在提交时抓快照、执行前后做 backup/restore，池化场景下比原生 ITL 靠谱。代价是多一层包装，快照要跟着任务走。

顺带一句：SLF4J 的 `MDC` 在 logback 里就是基于 `ThreadLocal`（`LogbackMDCAdapter`）。异步线程里日志丢 `traceId`、`@Async` 方法里 MDC 全空，根因和上面完全一样，不是日志配置的问题。

### 虚拟线程上的另一笔账

JDK 21 的虚拟线程同样有自己的 `ThreadLocalMap`，语义不变。但虚拟线程的数量可以到百万级，如果每个虚拟线程都往表里塞几条上下文，堆占用会直接翻上去。JDK 21 给的开关是构造时关掉继承：

```java
Thread t = Thread.ofVirtual()
        .inheritInheritableThreadLocals(false)   // 默认 true
        .start(task);
```

这解决的是"继承"那一半。真正占内存的是每个虚拟线程自己的表，所以 JDK 的文档建议在虚拟线程里慎用 ThreadLocal，尤其是把线程池那套上下文透传照搬过去的时候——传统池子只有几十根线程，虚拟线程可能是一次请求一根。

## 八、收束

ThreadLocal 不是"线程安全的共享变量"，它是"每个线程一份、用来省参数传递的变量"。它不解决数据竞争，真要共享还是得靠锁或原子类。

三句话带走：线程池里必须 `remove`；`InheritableThreadLocal` 只在建线程时继承一次，池化场景别指望它；`interrupt` 是协作式提示，卡在 `synchronized` 或 IO 上的线程不响应，得换可中断的锁。

下一篇拆 `AbstractQueuedSynchronizer`：上面提到的 `parkAndCheckInterrupt`、`selfInterrupt`，以及"锁拿不到时排在哪、谁来叫醒"都在那里。

---

_JUC 系列 04｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
