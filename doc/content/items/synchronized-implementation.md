# synchronized 实现原理：字节码、对象头、锁升级，一直到操作系统的 futex

> 归档自 `drizzlepal-tech-blog` | 标签：Java、并发、synchronized、对象头、锁升级、Monitor

synchronized 是 Java 最常用的互斥手段，它把同步语句编译成对对象监视器的获取与释放。在无竞争时几乎不涉及内核，竞争激烈时才让线程挂起。要理解它到底快在哪、慢在哪，需要沿着一条链条由表及里：Java 语法 → 字节码 → 对象头 Mark Word → JVM 的 C++ Monitor → 操作系统 futex。

系列：Java 并发（JUC）系列 · 第 3 篇

版本说明：本文以 HotSpot 为准。偏向锁在 JDK 15 起默认关闭并被废弃，较新版本的锁升级路径与老版本不同，文中会标注。具体布局请以所用 JDK 和 JOL 的实际输出为准。

## 一、三种写法，锁的是谁

| 写法 | 锁对象 |
|------|--------|
| `synchronized (obj) { }` | `obj` |
| 修饰实例方法 | `this` |
| 修饰静态方法 | 当前类的 `Class` 对象 |

锁是加在对象上的，不同对象的锁互不影响；`this` 锁和 `Class` 锁也互不影响。

## 二、字节码层面

### 1. 同步代码块：monitorenter / monitorexit

下面这段同步代码块：

```java
void foo() {
    synchronized (this) {
        count++;
    }
}
```

用 `javap -c` 反编译后，大致是：

```text
aload_0
dup
astore_1
monitorenter          ← 进入：尝试获取对象的 Monitor
  ...临界区...
aload_1
monitorexit           ← 正常退出：释放
goto end
astore_2
aload_1
monitorexit           ← 异常退出：再释放一次
aload_2
athrow
```

一个 `monitorenter` 对应两个 `monitorexit`：正常路径一个，异常路径一个，由编译器自动生成。所以 `synchronized` 不会因为抛异常而忘记释放锁。

### 2. 同步方法：ACC_SYNCHRONIZED

同步方法在字节码里没有 `monitorenter`，而是方法的访问标志里多了 `ACC_SYNCHRONIZED`。JVM 在调用方法时检查这个标志，自动先获取 Monitor，方法结束（包括抛异常）自动释放。效果和同步块一致，只是实现位置不同。

## 三、对象头与 Mark Word

每个 Java 对象的对象头包含 Mark Word（64 位下 8 字节）和类型指针（Klass Pointer，压缩后 4 字节），数组对象另有 4 字节的长度。锁状态就记录在 Mark Word 里，低位的锁标志位区分当前状态：

| 锁标志位 | 状态 | Mark Word 存放的内容 |
|----------|------|---------------------|
| 01（偏向标志 0） | 无锁 | 对象哈希码、GC 分代年龄 |
| 01（偏向标志 1） | 偏向锁 | 偏向的线程 ID、epoch、分代年龄 |
| 00 | 轻量级锁 | 指向线程栈中锁记录（Lock Record）的指针 |
| 10 | 重量级锁 | 指向 Monitor（ObjectMonitor） 的指针 |
| 11 | GC 标记 | 用于 GC，如转发地址 |

几个细节：

- GC 分代年龄只有 4 位，所以最大是 15，这就是「晋升老年代年龄阈值最大为 15」的来源。
- 哈希码与偏向锁互斥：已经计算过 identity hashCode 的对象，Mark Word 里没位置再放线程 ID，不能再被偏向；已偏向的对象如果被调用 identity hashCode，会撤销偏向并膨胀。
- 想亲眼看，用 OpenJDK 的 JOL（Java Object Layout）：

```java
Object o = new Object();
System.out.println(ClassLayout.parseInstance(o).toPrintable());
synchronized (o) {
    System.out.println(ClassLayout.parseInstance(o).toPrintable());   // 锁标志位变了
}
```

![对象头 Mark Word 的锁状态布局](assets/syn-02-mark-word-states.drawio.svg)

## 四、Monitor（ObjectMonitor）

重量级锁状态下，对象头指向一个 C++ 实现的 `ObjectMonitor`，主要字段：

| 字段 | 作用 |
|------|------|
| `_owner` | 当前持有锁的线程 |
| `_recursions` | 重入次数 |
| `_EntryList` | 竞争锁失败、阻塞等待的线程队列（线程状态 BLOCKED） |
| `_WaitSet` | 调用了 `wait()` 的线程（线程状态 WAITING） |

重量级锁的加锁流程：

- `monitorenter`：
  - `_owner == null` → CAS 设为当前线程，`_recursions = 1`，获取成功
  - `_owner == 当前线程` → `_recursions + 1`（可重入）
  - `_owner` 是别的线程 → 先自旋若干次，仍失败则进入 `_EntryList` 阻塞
- `monitorexit`：
  - `_recursions - 1`，减到 0 时清空 `_owner`，唤醒 `_EntryList` 里的线程重新竞争

`wait` / `notify` 为什么必须在 `synchronized` 里：

```java
synchronized (lock) {
    while (!条件) {
        lock.wait();     // 释放 Monitor（含全部重入层数），进入 _WaitSet，挂起
    }
}
synchronized (lock) {
    lock.notify();       // 把 _WaitSet 里的一个线程移到 _EntryList，等持有者退出后再竞争
}
```

`wait` / `notify` 操作的就是这个对象的 Monitor，不持有锁调用会抛 `IllegalMonitorStateException`。调用 `wait()` 会让锁膨胀成重量级锁，因为 `_WaitSet` 只存在于 Monitor 中。

![JVM ObjectMonitor 的结构与线程等待队列](assets/syn-03-objectmonitor-structure.drawio.svg)

## 五、锁升级：JDK 6 的优化

早期 `synchronized` 一律使用重量级锁，每次加锁都要陷入内核，被叫做「重量级」。JDK 6 起引入逐级升级的策略，只升不降（常规情况下）：

无锁 → 偏向锁 → 轻量级锁 → 重量级锁

### 1. 偏向锁：只有一个线程反复进入

第一次获取时，用 CAS 把线程 ID 写进 Mark Word。之后同一线程再进入，只需比对线程 ID，连 CAS 都不用，几乎零开销。其他线程来竞争时触发偏向撤销（要等到全局安全点），升级为轻量级锁。

JDK 15 起默认关闭并废弃，较新版本里这一级可能已不存在。

### 2. 轻量级锁：线程交替进入，没有真正同时竞争

加锁：

1. 在当前线程栈帧里创建锁记录（Lock Record），拷贝对象原来的 Mark Word
2. CAS 把对象头的 Mark Word 替换成「指向锁记录的指针」
   - 成功 → 获取锁
   - 失败 → 若是当前线程重入则记录一个空锁记录；否则说明有竞争，进入自旋

解锁：

CAS 把保存的 Mark Word 换回对象头；失败说明已膨胀为重量级锁，走重量级的释放流程。

### 3. 自旋

竞争失败后不立刻挂起，先空转几次，等持有者释放，避免线程切换。JDK 6 起是自适应自旋：根据上一次在同一把锁上自旋是否成功、持有者是否正在运行，动态决定自旋多久。适合锁持有时间很短的场景，持有时间长就是白烧 CPU。

### 4. 重量级锁：竞争激烈

自旋一定次数仍失败，或者有多个线程在等待，就锁膨胀：创建 `ObjectMonitor`，Mark Word 改为指向它，之后竞争失败的线程直接阻塞。

![锁升级路径：无锁、偏向、轻量级、重量级](assets/syn-04-lock-upgrade.drawio.svg)

## 六、JIT 的两项锁优化

| 优化 | 说明 |
|------|------|
| 锁消除 | 逃逸分析发现锁对象不会逃出当前线程，直接去掉同步（如方法内局部使用的 `StringBuffer`） |
| 锁粗化 | 连续多次对同一对象加锁解锁（如循环里 `append`），合并成一次，减少开销 |

锁消除依赖逃逸分析，是尽力而为的优化，是否生效取决于 JIT 的判断，性能判断要用 JMH 实测。

## 七、操作系统层面：futex

重量级锁真正需要「让线程睡觉」时，JVM 并不直接操作内核，而是走这条链：

`ObjectMonitor` → HotSpot 的 `ParkEvent`（每个线程一个） → `pthread_mutex_t` / `pthread_cond_t` → Linux `futex` 系统调用 → 内核调度器

竞争失败阻塞时：`park()` → `pthread_cond_wait` → `futex(FUTEX_WAIT)`：陷入内核，线程挂起，让出 CPU。

释放唤醒时：`unpark()` → `pthread_cond_signal` → `futex(FUTEX_WAKE)`：内核把等待线程变成可运行。

futex 的设计思想：无竞争不进内核

futex 的锁就是用户空间的一个整数：

- 加锁：用原子指令（CAS）把 0 改成 1；成功 → 拿到锁，全程没有系统调用（纳秒级）；失败 → 有竞争，才调用 `futex(FUTEX_WAIT)` 进内核睡眠
- 解锁：用原子指令把值改回 0；如果有人在等，才调用 `futex(FUTEX_WAKE)`

为什么「重」：一次阻塞与唤醒涉及用户态到内核态切换、线程上下文切换、调度器介入、缓存失效。无竞争的原子操作是纳秒级，一次挂起加唤醒是微秒级甚至更多，差一到两个数量级。所以 JVM 才花大力气做偏向锁、轻量级锁、自旋，尽量避免走到这一步。

注意：「重量级锁一定进内核」并不准确。无竞争、或自旋期间拿到锁时，内核根本不参与，只有真正需要挂起线程时才进内核。

其他系统对应的机制：Windows 用关键段、事件、`WaitOnAddress`；macOS 基于 pthread，底层用 Mach 内核的同步原语，JVM 通过平台抽象层屏蔽差异。

![从 synchronized 到 Linux futex 的调用链](assets/syn-05-futex-chain.drawio.svg)

## 八、内存语义与特性

| 动作 | 效果 |
|------|------|
| 加锁 | 清空工作内存里的共享变量副本，之后从主内存重新读取 |
| 解锁 | 把工作内存中的修改刷新到主内存 |
| 规则 | 对同一把锁，解锁 happens-before 随后的加锁 |

所以 `synchronized` 同时保证原子性、可见性、有序性。有序性有个细节：临界区内部仍可能重排，但对获取同一把锁的其他线程来说，表现为串行有序。这也是 DCL 单例里依然需要 `volatile` 的原因：锁外的第一次判空没有同步保护。

| 特性 | 说明 |
|------|------|
| 可重入 | 同一线程可重复获取，靠 `_recursions` 计数（轻量级锁靠栈上的多个锁记录） |
| 非公平 | 不保证按等待顺序获取 |
| 不可中断 | 等锁时（BLOCKED）不响应中断 |
| 自动释放 | 正常结束或抛异常都会释放 |
| 无超时、无 tryLock | 只能死等 |

## 九、与 ReentrantLock 对比

| | `synchronized` | `ReentrantLock` |
|---|---|---|
| 实现 | JVM 层面（C++，对象头 + Monitor） | JDK 层面（Java，AQS） |
| 锁状态存放 | 对象头 Mark Word | AQS 的 `state` |
| 升级机制 | 偏向、轻量、重量 | 无，CAS + 队列 |
| 公平性 | 非公平 | 可选 |
| 中断、超时、tryLock | 不支持 | 支持 |
| 条件变量 | 一个等待集 | 多个 `Condition` |
| 释放 | 自动 | 手动，必须 `finally` |
| 性能 | JDK 6 优化后两者相近 | 相近，竞争极激烈时可能略优 |

两套体系完全独立：AQS 的 `state`、`waitStatus` 与对象头里的锁状态没有关系，不要混着理解（AQS 见本系列第 4 篇）。

## 十、实践建议

- 锁对象要固定且私有：不要锁会变的引用，也不要锁 `String` 常量、`Integer` 缓存对象（可能和别处共享，造成意外竞争）。
- 缩小同步范围：只包住必须同步的代码，别把远程调用、I/O 放进去。
- 多把锁时固定加锁顺序，避免死锁。
- 看锁状态：JOL 打印对象头；`jstack` 看线程是 `BLOCKED`（等 Monitor）还是 `WAITING`（`wait()`）。
- 锁竞争严重时，CPU 占用不一定高但吞吐很低（大量线程在 futex 里睡眠），用 `vmstat`、`pidstat -w` 看上下文切换，用 `async-profiler` 的 lock 模式定位热点锁。
- 虚拟线程（JDK 21）：`synchronized` 里发生阻塞时，虚拟线程会「钉住」载体线程，影响吞吐；这点在 JDK 24 起有改进，具体以所用版本为准。对这类场景可以考虑 `ReentrantLock`。

## 小结

- 字节码：同步块用 `monitorenter`/`monitorexit`（带异常路径的第二个 `monitorexit`），同步方法用 `ACC_SYNCHRONIZED`。
- 状态：记录在对象头 Mark Word，低位锁标志区分无锁、偏向、轻量级、重量级。
- 升级：偏向（JDK 15 起默认关闭）→ 轻量级（CAS + 自旋）→ 重量级（`ObjectMonitor` + 阻塞），尽量不让线程挂起。
- 操作系统：重量级锁经 `ParkEvent`、`pthread` 互斥量与条件变量，最终落到 Linux `futex`；无竞争不进内核，挂起和唤醒才有上下文切换的代价。
- 可重入、非公平、不可中断、自动释放；与 `ReentrantLock` 是两套独立实现。
