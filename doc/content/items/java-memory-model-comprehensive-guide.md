# Java 内存模型（JMM）全解：可见性、有序性、happens-before 与内存屏障

> 归档自 `drizzlepal-tech-blog` | 标签：Java、并发、JMM、volatile、内存屏障

---

很多并发 Bug 只在线上、高并发场景或特定 CPU 上出现，根源往往同一个：我们以为的「代码顺序」和「内存可见性」，并不是硬件和编译器真正提供的保证。**Java 内存模型（Java Memory Model，JMM）** 正是 Java 语言对这件事的「承诺清单」。它规定了线程间通过内存通信时必须遵守的语义，哪些结果被允许，哪些行为绝不会出现。

系列：Java 并发（JUC）系列 · 第 1 篇

这篇文章回答五个问题：

1. **为什么会有可见性、有序性问题？** 从 CPU 缓存、写缓冲区、编译器与处理器重排序讲起。
2. **JMM 到底规定了什么？** 它和 JVM 内存区域（堆、栈、方法区）完全不是一回事。
3. **happens-before 是什么，它不是什么？** 八条规则、三个常见误解，以及传递性的威力。
4. **内存屏障是什么，和 happens-before 是什么关系？** 四种屏障、x86 与 ARM 的差异、volatile 的屏障插入策略。
5. **volatile、synchronized、final 的内存语义分别是什么？** 为什么 DCL 单例一定要加 volatile，以及 JDK 9+ 的 VarHandle 如何提供更细粒度的内存序。

> 阅读建议：前四章建立「硬件与规范」的直觉，第五到八章是实战重点，第九到十一章用于查漏补缺。文中的 9 张图都可以直接用来复习。

---

## 一、问题的根源：硬件和编译器都在「偷偷优化」

现代计算机为了快，做了三件会影响多线程正确性的事：

| 优化 | 带来的现象 |
|------|-----------|
| **多级缓存**：每个 CPU 核心有自己的 L1/L2 缓存 | 一个核写了数据，还停留在自己的缓存或写缓冲区里，别的核看不到 → **可见性问题** |
| **编译器重排序**：在不改变单线程结果的前提下调整语句顺序 | 代码顺序 ≠ 执行顺序 |
| **CPU 指令重排序**：乱序执行、投机执行、写缓冲区 | 同上，且不同 CPU 架构的「乱」法不同 |

### 1.1 多级缓存、写缓冲区与可见性

CPU 的执行速度远高于内存访问速度，为了弥补这个数量级差距，硬件层面做了两层缓冲：

- **CPU 缓存（L1/L2/L3）**：每个核心有私有缓存，缓存以缓存行（Cache Line，通常 64 字节）为单位在核心之间同步。
- **写缓冲区（Store Buffer）**：核心执行写操作时，先把写结果放进自己的 Store Buffer 就继续往下执行，随后再异步刷入缓存。这样写操作不会阻塞后续指令，但代价是：**写的结果不会立刻对其他核心可见**。

也就是说，一个线程写了一个共享变量，这个写可能还停留在自己的写缓冲区或私有缓存里；另一个线程去读时，读到的可能仍是旧值。即使有缓存一致性协议（如 MESI）来保证最终一致，**「什么时候可见」在并发时序上也是没有保证的**。

一个经典例子（初始 `a = b = x = y = 0`）：

```java
// 线程 1              // 线程 2
a = 1;                 b = 1;
x = b;                 y = a;
// 可能出现 x == 0 且 y == 0
```

看起来 `x = b` 一定读到 0，`y = a` 也一定读到 0？恰恰相反：如果线程 1 和线程 2 的两次写都还停在自己的写缓冲区里，就去执行后面的读了，那么 **`x == 0` 且 `y == 0` 完全可能发生**。从另一个线程的视角看，这就像是 Store 被重排到了后面的 Load 之后。这种 **Store-Load 重排序**，连内存模型较强的 x86 也会发生。

![可见性与有序性的硬件根源：缓存、写缓冲区与重排序](assets/jmm-01-hardware-visibility.drawio.svg)

> 一句话记住：**缓存导致「看不到」，写缓冲区导致「写延迟可见」，重排序导致「顺序被打乱」**。JMM 要做的，就是给这些优化划定边界。

### 1.2 重排序的三层来源

重排序分三层，依次叠加：

`源代码` → **① 编译器优化重排序** → **② 指令级并行重排序** → **③ 内存系统重排序** → `实际执行`

| 重排序类型 | 发生了什么 | 典型例子 |
|-----------|-----------|---------|
| **① 编译器重排序** | 在不改变单线程结果的前提下调整语句顺序 | JIT 把循环内不变的读取提到循环外；消除死代码；合并相邻写操作 |
| **② 指令级并行重排序** | CPU 乱序执行、投机执行，没有数据依赖的指令并行执行 | 现代超标量处理器同时发射多条指令；分支预测失败后回滚 |
| **③ 内存系统重排序** | 写缓冲区延迟写入、缓存一致性协议异步生效 | Store 被延迟到后续 Load 之后，即 Store-Load 重排序 |

![重排序的三层来源与 as-if-serial 边界](assets/jmm-02-reorder-layers.drawio.svg)

单线程里这一切都是透明的：规范要求不管怎么重排，**单线程的执行结果必须和按代码顺序执行一致**，这就是 **as-if-serial** 语义。编译器、JVM、CPU 都只能在这个前提下优化，所以你在单线程里察觉不到重排序的存在。

那么哪些操作之间有「数据依赖」、不能重排？经典教材里总结为三种：

- **写后读（RAW）**：先写 a，再读 a，读必须看到写的结果。
- **写后写（WAW）**：先写 a，再写 a，必须保留最后一次写的值。
- **读后写（WAR）**：先读 a，再写 a，读必须看到旧值，不能被覆盖。

编译器和处理器会遵守这些依赖约束，但**这些约束只考虑单线程内的指令序列**，不会考虑其他线程会观察什么。一旦进入多线程，没有 happens-before 关系保护的操作之间，就可能出现各种令人意外的执行顺序。

---

## 二、JMM 规定了什么

### 2.1 抽象模型：主内存与工作内存

JMM 用「**主内存 + 工作内存**」来描述线程之间的通信：

- **主内存（Main Memory）**：存放所有共享变量（实例字段、静态字段、数组元素）。
- **工作内存（Working Memory）**：每个线程私有，保存它用到的共享变量的副本；线程对变量的读写都发生在工作内存里。
- **线程之间不能直接访问对方的工作内存**，通信必须经过主内存。
- **局部变量、方法参数在栈上**，线程私有，不存在共享，也就不受 JMM 约束。

![JMM 抽象模型：线程间通信必须经过主内存](assets/jmm-03-jmm-abstraction.drawio.svg)

需要强调：这是**抽象概念**。「工作内存」并不真实存在，它概括了 CPU 缓存、寄存器、写缓冲区和编译器优化的综合效果。JMM 不绑定某一种硬件实现，而是给出所有平台都必须遵守的语义规范。

在 JMM 的抽象里，主内存与工作内存之间的交互被拆成 8 种原子操作（理解这些概念有助于阅读 JLS，现代 JVM 并不逐条照搬实现）：

| 操作 | 作用 |
|------|------|
| **lock / unlock** | 作用于主内存变量，标识为锁 / 释放锁 |
| **read / load** | read 把主内存变量传到工作内存；load 把副本赋值给工作内存变量 |
| **use / assign** | use 把工作内存变量交给执行引擎；assign 把执行引擎结果赋给工作内存变量 |
| **store / write** | store 把工作内存变量传回主内存；write 把值写入主内存变量 |

一个常见的规则是：`read` 与 `load`、`store` 与 `write` 必须成对出现，不允许只做一半；但对 volatile 之外的普通变量，JMM 仍然允许缓存、重排等优化带来的延迟可见。

### 2.2 JMM ≠ JVM 内存结构

这是最常见的混淆：

| 维度 | **JMM（Java 内存模型）** | **JVM 运行时数据区** |
|------|--------------------------|----------------------|
| 讨论什么 | 线程之间如何通过内存通信，可见性与有序性 | 内存如何划分：堆、栈、方法区、程序计数器…… |
| 性质 | **并发语义规范** | **内存布局** |
| 关注点 | happens-before、重排序、可见性、原子性 | 对象放哪、如何分配与回收、类信息放哪 |
| 典型关键词 | volatile、synchronized、final、内存屏障 | 堆、方法区、虚拟机栈、本地方法栈、程序计数器 |

可以这样区分：**JVM 内存结构回答「数据放在哪」，JMM 回答「多线程读写时能看到什么、按什么顺序看到」**。两者有关联，但不是一个层面的东西。

### 2.3 JMM 的目标

不同 CPU 架构的内存模型强弱不同：

- **x86 / x86-64（TSO）**：较强，只允许 Store-Load 等少数重排序。
- **ARM / POWER**：较弱，指令级并行度高，允许更多类型的重排序。

如果 Java 代码直接暴露硬件差异，同一份并发代码在 x86 上跑得对、在 ARM 服务器上却偶发错误，那「一次编写、到处运行」就成了一句空话。JMM 的目标就是：**屏蔽不同硬件和操作系统的内存模型差异，让同一份 Java 代码在各平台上有一致的并发语义**。

代价由 JVM 承担：它在合适的位置插入内存屏障、限制编译器优化、生成带内存序语义的指令。这是从 Java 5（JSR-133 修订）开始真正完善的核心承诺，也修复了早期 Java 内存模型中 `volatile` 语义不够强、`final` 字段发布不可靠等缺陷。

---

## 三、并发的三大特性

并发编程里的几乎所有问题，都可以归到原子性、可见性、有序性这三个特性上：

| 特性 | 含义 | 保证手段 |
|------|------|---------|
| **原子性** | 一个操作或一组操作不可被打断 | `synchronized`、`Lock`、`Atomic*`（CAS）、数据库事务等 |
| **可见性** | 一个线程的修改，别的线程能及时看到 | `volatile`、`synchronized`、`Lock`、`final`、线程 `start`/`join` 等 happens-before 规则 |
| **有序性** | 程序按预期顺序执行（不被随意重排） | `volatile`、`synchronized`、happens-before 规则 |

### 3.1 原子性的两个细节

1. **基本类型的单次读写通常是原子的**；但 JMM 规范允许 32 位 JVM 把 `long`、`double`（64 位）的读写拆成两次 32 位操作。主流 64 位 JVM 实际都按原子处理，但如果你要写严格跨平台的代码，`volatile long` / `AtomicLong` 才是有规范保证的选择。
2. **`i++` 不是原子的**：它是「读 `i` → 加 1 → 写回 `i`」三步。哪怕 `i` 是 `volatile`，两个线程仍然可能同时读到同一个旧值，各自加 1 后写回，最终只加了 1，这就是典型的**丢失更新**。

### 3.2 可见性问题的典型症状

```java
boolean stop = false;          // 没有 volatile

// 线程 A：while (!stop) { /* 干活 */ }   ← JIT 可能把 stop 的读取提到循环外，变成死循环
// 线程 B：stop = true;
```

在没有同步措施的情况下，线程 A 可能永远看不到 `stop = true`：JIT 编译器观察到循环体里没有对 `stop` 的写操作，就把读取提升到循环外只读一次，之后一直使用寄存器里的旧值。这是 **JMM 允许的合法优化**，而非「内存坏了」。

*（这里也可以看出：`synchronized`、`volatile` 不只是「加个锁」，它们在建立 happens-before 关系，限制优化并强制刷新/失效缓存。）*

### 3.3 有序性问题的典型症状

单例 DCL、状态标志位、双重检查、懒加载等模式，最容易踩到重排序的坑。后面第八章会用 DCL 单例完整拆解一遍。

---

## 四、内存屏障：把「不许越过」落实到指令

JMM 是规范，不是实现。JVM 要在具体 CPU 上兑现规范，靠的主要手段之一就是**内存屏障（Memory Barrier / Memory Fence）**。

### 4.1 四种屏障

内存操作只有读（Load）和写（Store）两种，两两组合得到四种屏障：

| 屏障 | 含义 |
|------|------|
| **LoadLoad** | 屏障前的读，必须先于屏障后的读完成 |
| **StoreStore** | 屏障前的写，必须先于屏障后的写完成，并且前面的写要对其他处理器可见 |
| **LoadStore** | 屏障前的读，必须先于屏障后的写完成 |
| **StoreLoad** | 屏障前的写，必须先于屏障后的读完成；**开销最大**，兼具其他三种屏障的效果 |

![内存屏障的四种类型与不同 CPU 的差异](assets/jmm-04-memory-barriers.drawio.svg)

可以把屏障想象成一条「不许越过」的线：**线前的操作必须全部做完，才能做线后的操作**。对编译器来说，屏障是禁止跨越的优化边界；对 CPU 来说，屏障会刷新写缓冲区或等待内存操作完成。

为什么 **StoreLoad 开销最大**？因为读操作通常可以越过「还在写缓冲区里的写」直接执行，要禁止这种重排，必须把写缓冲区冲刷到缓存/主内存，并等待后续读看到一致的结果。这个动作代价远高于其他屏障。

### 4.2 不同 CPU 需要的屏障不同

| 重排序类型 | x86（TSO，较强） | ARM / POWER（较弱） |
|------------|------------------|---------------------|
| Load-Load | 不会发生 | 会发生 |
| Load-Store | 不会发生 | 会发生 |
| Store-Store | 不会发生 | 会发生 |
| Store-Load | 会发生 | 会发生 |

所以在 x86 上，JVM 只需要为 **volatile 写**真正生成 StoreLoad 屏障（HotSpot 里通常表现为带 `lock` 前缀的指令），其余三种只需要约束编译器；而在 ARM / POWER 上，则要生成更多实际的屏障指令（例如 `dmb` 系列）。

程序员不需要关心这些差异：**写 `volatile`、`synchronized` 这些高级语义，JVM 会按平台插入合适的屏障**。这也解释了为什么「同一段并发代码在 x86 上压测没问题，迁移到 ARM 就出问题」是真实存在的事故类型，x86 替我们兜住了很多弱内存模型下会暴露的 Bug。

---

## 五、happens-before：JMM 对程序员的承诺

### 5.1 定义和三个常见误解

> **如果操作 A happens-before 操作 B，那么 A 的执行结果对 B 可见，并且 A 的执行顺序排在 B 之前。**

这里的「排在 B 之前」是**规范层面的可见性与顺序承诺**，不是物理时间上的先后。理解这一点，能避开三个高频误解：

| 误解 | 事实 |
|------|------|
| 「A happens-before B，就是 A 在时间上一定先于 B 执行」 | **不是时间顺序**。只要最终结果与「按这个顺序执行」一致，JVM 就允许在时间上重排 |
| 「没有 happens-before，就一定会乱序」 | 只是**不保证可见、允许重排**，并不是一定发生。可能一万次都没问题，第一万零一次出事 |
| 「happens-before 就是内存屏障」 | 它是**规范层面的承诺**，屏障只是 JVM 兑现承诺的手段之一 |

三者的分层关系可以这样理解：

| 层级 | 内容 | 谁负责 |
|------|------|--------|
| **上层规范** | 你的代码 + happens-before 规则（锁、volatile、`start`/`join`…） | 程序员看到的承诺 |
| **JVM 兑现** | 限制编译器重排 + 插入内存屏障 + 缓存刷新 / 失效 + 生成带内存序的指令 | JVM / JIT 编译器 |
| **底层硬件** | CPU 内存模型（x86 / ARM / POWER）+ 缓存一致性协议 | CPU 硬件 |

![happens-before 的三个常见误解、八条规则与传递性推导链](assets/jmm-05-happens-before.drawio.svg)

### 5.2 八条 happens-before 规则

| 规则 | 内容 | 记忆点 / 例子 |
|------|------|---------------|
| **程序顺序规则** | 同一线程内，前面的操作 happens-before 后面的操作 | 单线程里 `a=1; b=2;`，`a=1` hb `b=2` |
| **监视器锁规则** | 对一个锁的解锁 happens-before 之后对同一个锁的加锁 | 线程 A 释放锁前写的变量，线程 B 拿到同一把锁后能看到 |
| **volatile 规则** | 对 volatile 变量的写 happens-before 之后对同一变量的读 | volatile 写之后的读能看到最新值 |
| **线程启动规则** | `Thread.start()` happens-before 该线程内的任何操作 | 主线程启动子线程前准备好的数据，子线程能直接看到 |
| **线程终止规则** | 线程内所有操作 happens-before 其他线程检测到它终止（`join()` 返回、`isAlive()` 为 false） | 子线程写的结果，主线程 `join()` 后能读到 |
| **线程中断规则** | 对线程的 `interrupt()` 调用 happens-before 被中断线程检测到中断 | 中断标志 / `InterruptedException` 的可见性 |
| **对象终结规则** | 对象构造函数结束 happens-before 它的 `finalize()` 开始 | 对象构造完成后才可能被回收处理 |
| **传递性** | 如果 A hb B，B hb C，那么 A hb C | 把不直接相关的操作通过中间关系连起来 |

> 注意：**happens-before 不是「必然先执行」**。即使 A hb B，只要重排后 B 看不到 A 的结果（或者结果等价），JVM 仍可能在物理时间上先执行 B。但只要 B 需要观察 A 的结果，规范就保证 B 能看到。

### 5.3 传递性的威力：volatile 为什么能「带着」普通变量一起可见

```java
int data = 0;
volatile boolean ready = false;

// 线程 A                      // 线程 B
data = 42;        // ①         if (ready) {            // ③ volatile 读
ready = true;     // ② volatile 写    print(data);       // ④ 一定输出 42
                                 }
```

推导链非常清晰：

1. ① → ②：同一线程，**程序顺序规则**；
2. ② → ③：volatile 写 happens-before 后续对同一个 volatile 变量的读，**volatile 规则**；
3. ③ → ④：同一线程，**程序顺序规则**；
4. ① → ④：由 **传递性** 得出。

所以你只给 `ready` 加了 volatile，但 `data` 这个普通变量也因此获得了可见性保证。这就是「用 volatile 变量安全发布数据」的原理：**写数据在 volatile 写之前，读数据在 volatile 读之后，中间的 volatile 关系把两端连成一条 happens-before 链**。

如果去掉 `ready` 上的 volatile，线程 A 的写和线程 B 的读之间没有任何规则能连起来，就构成**数据竞争**：线程 B 可能一直看不到 `ready = true`，也可能看到 `ready = true` 却读到 `data = 0`。

### 5.4 如何把 happens-before 用在平时

判断一段代码有没有可见性问题，不要靠猜，按这三步：

1. 找出**共享变量**（被多个线程读写的字段、静态变量、数组元素）。
2. 找出一个线程「写」和另一个线程「读」之间的**同步动作**：锁、volatile、`start`/`join`、`Future.get`、并发容器等。
3. 看能否用八条规则和传递性**连成一条链**。能连起来，就有可见性保证；连不起来，就是数据竞争。

---

## 六、volatile 的内存语义

### 6.1 保证什么、不保证什么

| 特性 | volatile | 说明 |
|------|---------|------|
| **可见性** | ✔ | 写会让其他线程缓存中的副本失效，读总是读到最新值 |
| **有序性** | ✔ | 禁止 volatile 读写与前后操作的相关重排序（等价于插入内存屏障） |
| **复合操作的原子性** | ✘ | 只保证单次读/写的原子性；`count++` 仍是读改写三步 |

```java
private volatile int count = 0;
count++;                          // 读、加、写三步，不是原子的，会丢更新

private final AtomicInteger n = new AtomicInteger();
n.incrementAndGet();              // 原子
```

**判断口诀：新值是否依赖旧值？**

- 依赖旧值（`i++`、取最大值、累加）→ 不能只用 volatile，要用 `Atomic*`、锁或单线程聚合。
- 不依赖旧值（直接赋值 `flag = true`、发布一个不可变对象引用）→ volatile 就足够。

volatile **不适合**「先检查再操作」的组合逻辑，比如：

```java
if (instance == null) {     // 即使 instance 是 volatile
    instance = new Singleton();  // 两个线程可能都通过检查，创建两次
}
```

这种场景要么用锁，要么用 CAS（`AtomicReference.compareAndSet`）。

### 6.2 屏障的保守插入策略

JVM 对 volatile 的屏障插入采用**保守策略**，宁可多插，不可漏插：

| 位置 | 插入的屏障 | 作用 |
|------|-----------|------|
| volatile 写**之前** | StoreStore | 前面的普通写先于这次 volatile 写，保证写出的数据不会延迟到 volatile 写之后 |
| volatile 写**之后** | StoreLoad | 这次写对后续读写可见，防止与后面的 volatile 读写重排 |
| volatile 读**之后** | LoadLoad + LoadStore | 后面的读写不能提前到这次读之前 |

![volatile 的保证与屏障插入策略](assets/jmm-06-volatile-barriers.drawio.svg)

在 x86 上，实际只有 **volatile 写之后的 StoreLoad** 会落成真正的指令（带 `lock` 前缀的指令，如 `lock addl $0x0, (%rsp)` 或 `mfence`），其余三种主要起约束编译器的作用；因此在这类架构上，**volatile 写通常比 volatile 读更贵**。在弱内存模型（ARM / POWER）上，读侧也可能需要真实的屏障指令来保证顺序。

### 6.3 适用场景

- **状态标志位**：`volatile boolean running = true;`，一个线程改，多个线程轮询退出。
- **安全发布**：一写多读，写操作不依赖旧值（如发布配置快照、不可变对象引用）。
- **DCL 单例**：配合 `synchronized` 防止「半初始化对象」被发布。
- **与 `Atomic*`、锁配合**：用 volatile 降低高频状态读取的开销，而不是替代它们。

### 6.4 进阶：volatile 在字节码和 JIT 层面做了什么

- 字段会被标记 `ACC_VOLATILE`，JIT 不会把它长期缓存在寄存器里，读写都按内存语义处理。
- volatile 写带有 **Release** 语义：之前的读写在它之前完成，并且结果对其他线程可见。
- volatile 读带有 **Acquire** 语义：之后的读写不能在它之前发生。
- 在硬件层面，x86 的写通过带 `lock` 前缀的指令触发缓存一致性动作；ARM 上则可能生成 `dmb ish` 等屏障指令，读侧使用 acquire 语义的加载。

---

## 七、synchronized 与 final 的内存语义

### 7.1 synchronized

`synchronized` 同时保证原子性、可见性、有序性，底层通过对象监视器（Monitor）实现，字节码中表现为 `monitorenter` / `monitorexit`：

| 动作 | 效果 |
|------|------|
| **进入同步块（加锁）** | 清空工作内存里的共享变量副本，之后从主内存重新读取 |
| **退出同步块（解锁）** | 把工作内存中的修改刷新回主内存 |
| **规则** | 解锁 happens-before 同一把锁的后续加锁 |

需要说明的是：**临界区内部仍然可能发生指令重排**，但对于获取同一把锁的其他线程来说，它表现得像是串行有序的，因为锁的互斥和释放/获取语义把可见性与顺序边界都兜住了。这也是「锁不只保证互斥，还保证内存可见性」的原因。

**synchronized = 互斥 + 可见性 + 有序性**，而 volatile 只提供后两者且不保证复合操作原子性。这是两者最核心的区别。

### 7.2 final

构造函数里对 `final` 字段的写入，与「把被构造对象的引用赋给其他变量」不会被重排序。因此只要对象被正确构造（**`this` 没有在构造函数中逸出**），其他线程不需要同步，就能看到 `final` 字段已初始化的值。这是不可变对象天然线程安全的基础。

```java
public final class Point {
    private final int x;
    private final int y;

    public Point(int x, int y) {
        this.x = x;
        this.y = y;
    }
}
```

JMM 对 final 的保证包含两个层面：

1. 构造方法中对 `final` 字段的写入，不会被重排到构造方法之外；
2. 通过该对象引用访问到的、在构造方法结束时已初始化完毕的对象状态，也对这些线程可见。

**但 final 不是万能的**。它保证的是「引用和构造完成时的状态可见」，并不保证被引用对象内部字段的后续修改不可见/不可变：

```java
public final class Holder {
    private final int[] values = new int[]{1, 2, 3}; // final 只是引用不可变
    public void mutate(int i, int v) {
        values[i] = v; // 数组内容仍然可以被修改，需要额外同步
    }
}
```

另一个典型陷阱是 **this 逸出**：

```java
public class ThisEscape {
    private final int value;

    public ThisEscape(EventSource source) {
        source.registerListener(e -> System.out.println(this.value)); // ✗ this 在构造中逸出
        this.value = 42; // 可能还没执行，监听器已经能看到对象
    }
}
```

构造函数中把 `this` 注册到外部（监听器、线程池、回调、`static` 引用），`final` 的可见性保证就会失效。**构造期间不要发布 this**，或改用工厂方法在构造完成后再注册。

---

## 八、经典案例：DCL 单例为什么必须加 volatile

### 8.1 对象创建不是一步完成的

```java
public class Singleton {
    private static volatile Singleton instance;      // 必须是 volatile

    public static Singleton getInstance() {
        if (instance == null) {                      // 第一次检查（无锁）
            synchronized (Singleton.class) {
                if (instance == null) {              // 第二次检查（持锁）
                    instance = new Singleton();
                }
            }
        }
        return instance;
    }
}
```

`instance = new Singleton()` 在 JVM 层面实际分三步：

1. **分配内存**；
2. **初始化对象**（执行构造方法，写入字段值）；
3. **把引用赋给 `instance`**。

没有 volatile 时，**2 和 3 可能被重排成 1 → 3 → 2**：引用先被赋值，构造方法还没执行完。此时另一个线程在锁外的第一次检查看到 `instance != null`，直接返回了一个**还没初始化完成的对象**，后续访问字段就可能读到默认值（0 / null），甚至触发异常。

![DCL 单例：没有 volatile 时的重排风险与加上 volatile 后的语义](assets/jmm-07-dcl-singleton.drawio.svg)

加上 `volatile` 之后：

- **禁止重排**：volatile 写的 StoreStore 屏障阻止构造方法中的写操作被排到「引用赋值」之后，保证 1 → 2 → 3；
- **保证可见性**：volatile 写对后续读可见，线程 B 一旦看到 `instance != null`，就能看到完整初始化后的对象状态。

> 为什么还要两次 `if (instance == null)`？第一次检查在锁外，已初始化后直接返回，避免每次都加锁；第二次检查在锁内，防止两个线程同时通过第一次检查后重复创建实例。

### 8.2 替代方案：为什么静态内部类不需要 volatile

```java
public class Singleton {
    private Singleton() {}

    private static class Holder {
        private static final Singleton INSTANCE = new Singleton();
    }

    public static Singleton getInstance() {
        return Holder.INSTANCE;
    }
}
```

类的初始化过程由 JVM 保证线程安全（类加载阶段只初始化一次，且初始化完成 happens-before 后续对该类的主动使用），因此静态内部类持有者模式天然满足延迟加载 + 线程安全 + 无需显式锁。**枚举单例**则还能防止反射与反序列化破坏单例。

### 8.3 如何验证重排序问题

DCL 的错误在没有 volatile 时极难复现（窗口只有几条指令），但可以用 **JCStress**（OpenJDK 的并发压力测试工具）批量构造交错执行来观察；也可以查看 `javap -c` 字节码确认字段带 `ACC_VOLATILE`，或通过 JIT 汇编日志观察是否生成了 `lock` 前缀指令。现实中更重要的是：**不要靠「压测没复现」来判断并发代码正确，要按 happens-before 规则推导**。

---

## 九、数据竞争与 DRF-SC

### 9.1 什么是数据竞争

在 JMM 中，如果满足以下三个条件，就构成**数据竞争（Data Race）**：

1. 两个线程访问同一个共享变量；
2. 至少有一个是写操作；
3. 这两个访问之间**没有 happens-before 关系**（即没有正确同步）。

注意：只有写读并发才算；如果两个线程都只读、或者访问之间有 happens-before 链，就不是数据竞争。访问「同一变量」还要求至少一个是写，两个线程同时写不同变量不算竞态（但可能有其他问题）。

### 9.2 DRF-SC：无数据竞争 = 顺序一致

JMM 有一个非常重要的保证，**DRF-SC（Data-Race-Free Sequential Consistency）**：

> 如果一个程序是正确同步的（没有数据竞争），那么它的所有执行都表现为**顺序一致（Sequentially Consistent）**：所有线程看到的内存操作顺序与代码中的程序顺序一致，你可以不用关心底层重排序。

只要用 happens-before 把共享数据的读写保护起来，你就能像在单线程里一样思考和推理。这也是为什么 JMM 要求我们通过锁、volatile、并发工具类来建立同步，而不是去猜硬件会怎么排。

### 9.3 有数据竞争的程序呢？

JMM 对数据竞争程序的约束非常弱：可能出现违反直觉的结果（看到旧值、看到不一致的组合状态等），且在不同 CPU、不同 JIT 版本上表现不同。一句话：**不要试图理解数据竞争的具体行为，直接把竞争修掉**。

实践建议只有一句：**用 happens-before 规则（锁、volatile、并发工具类）把共享数据的访问保护起来，而不是去猜重排序会怎么发生。**

---

## 十、JDK 9 之后：VarHandle 与更细的内存序

`VarHandle` 在 JDK 9 引入，提供了比 `volatile` 更细的访问模式，让并发库作者能「只为需要的保证付费」，不需要每次访问都付出最强内存序的代价：

| 模式 | 大致语义 |
|------|---------|
| **Plain** | 普通读写，无额外保证（类似普通字段访问） |
| **Opaque** | 保证对单个变量的访问不被省略、按程序顺序、最终可见，但不约束与其他变量的顺序 |
| **Acquire / Release** | 单向屏障，配对使用时可以建立 happens-before（`setRelease` 写 + `getAcquire` 读） |
| **Volatile** | 最强，顺序一致（与 volatile 变量语义一致） |

![JDK 9+ VarHandle 的四种内存序模式](assets/jmm-09-varhandle-memory-modes.drawio.svg)

```java
VarHandle vh = MethodHandles.lookup()
        .findVarHandle(Foo.class, "state", int.class);

int v = (int) vh.getOpaque(this);   // 保证按程序顺序、最终可见
vh.setRelease(this, 1);             // release 写
int x = (int) vh.getAcquire(this);  // acquire 读，与 setRelease 配对可建立 happens-before
```

**业务代码基本用不到 VarHandle**，它主要服务于 JDK 内部的并发组件（`AQS`、`ConcurrentHashMap`、`StampedLock`、`Atomic*` 等）以及高性能框架作者。掌握「Plain < Opaque < Acquire/Release < Volatile」的梯度，以及 Acquire/Release 为什么可以配对建立 happens-before，就足够了。

---

## 十一、一张图看清：三大特性 vs 各手段

![并发三大特性与 volatile、synchronized、final、Atomic 的保障矩阵](assets/jmm-08-guarantee-matrix.drawio.svg)

| 手段 | 原子性 | 可见性 | 有序性 | 备注 |
|------|:------:|:------:|:------:|------|
| **volatile** | ✘（复合操作） | ✔ | ✔ | 适合状态标志、安全发布 |
| **synchronized / Lock** | ✔ | ✔ | ✔ | 互斥 + 内存语义，代价较高 |
| **final** | — | ✔（正确构造后） | ✔（禁止构造写入与引用赋值重排） | 不可变对象安全发布的基础 |
| **Atomic\* / CAS** | ✔（单变量复合操作） | ✔ | ✔ | 无锁、自旋，高竞争下需注意 CAS 失败重试 |
| **并发容器 / 工具类** | 按组件语义 | ✔ | ✔ | `BlockingQueue`、`ConcurrentHashMap`、`CountDownLatch` 等都建立了 happens-before |
| **线程 start / join** | — | ✔ | ✔ | 启动前写对子线程可见；子线程写对 join 后可见 |

> 补充：`Lock`（如 `ReentrantLock`）与 `synchronized` 有相同的 happens-before 语义（`unlock` hb 后续 `lock`）；`Future.get()`、`ExecutorService.submit()`、`CountDownLatch.await()`、`CyclicBarrier.await()` 等也都通过内部同步建立了 happens-before。

---

## 十二、常见问题与场景化问答

### Q1：volatile 能保证有序性，能保证原子性吗？

**问题/场景**：volatile 能保证有序性，但能否保证原子性？

**分析**：volatile 只保证单次读/写的原子性、可见性，以及禁止相关重排序；它不保证复合操作的原子性。`i++` 是「读 → 加 1 → 写回」三步，两个线程可能同时读到同一个旧值，各自加 1 后写回，最终只加了 1，即丢失更新。

**解决思路**：复合操作（新值依赖旧值）不能只用 volatile，应使用 `Atomic*`、`synchronized`/`Lock` 或单线程聚合。

### Q2：volatile 和 synchronized 有什么区别？

**问题/场景**：在变量级同步与代码块级同步之间如何选择？

**分析**：volatile 是变量级别，只保证单次读写的原子性、可见性和有序性，不阻塞线程；synchronized 是代码块/方法级别，保证临界区整体原子、可见性和有序性，可能阻塞并发生锁竞争升级。

**解决思路**：用于状态标志、安全发布选 volatile；用于复合操作、临界区保护选 synchronized。

### Q3：happens-before 是时间顺序吗？

**问题/场景**：A happens-before B，是否意味着 A 在物理时间上一定先于 B 执行？

**分析**：不是。happens-before 是可见性承诺：如果 A hb B，B 能看到 A 的结果，行为上等价于 A 先执行；但物理时间上 A 不一定先执行，只要最终结果与按这个顺序执行一致即可。

**解决思路**：判断可见性时，只看是否能用八条规则和传递性连成链，不要依赖物理时间先后。

### Q4：DCL 单例为什么要加 volatile？静态内部类为什么不用？

**问题/场景**：双重检查锁单例中，instance 字段为何必须声明 volatile？

**分析**：`new` 分为「分配内存 → 初始化对象 → 赋值引用」三步，没有 volatile 时第 2、3 步可能重排，导致其他线程拿到半初始化对象。静态内部类由 JVM 类初始化机制保证线程安全和初始化完成后的可见性，所以不需要 volatile。

**解决思路**：DCL 单例的 instance 必须声明 volatile，禁止构造写入与引用赋值重排；或直接使用静态内部类持有者模式、枚举单例。

### Q5：final 字段一定能保证不可变吗？

**问题/场景**：final 修饰的字段，其他线程就能看到不可变的值吗？

**分析**：不能。final 保证的是「构造完成时的引用和值对其他线程可见」，字段指向的对象内部仍可能被修改；而且前提是 this 没有在构造期间逸出。

**解决思路**：真正不可变还需对象内部不暴露可变状态，且构造期间不发布 this。

### Q6：volatile 写一定比读贵吗？

**问题/场景**：volatile 的写操作开销是否总是高于读操作？

**分析**：在 x86 上通常如此：volatile 写需要 StoreLoad 屏障（`lock` 前缀指令），读侧主要靠编译器屏障；在 ARM 等弱内存模型上，读侧也可能需要真实屏障指令。具体要看架构和 JIT 生成。

**解决思路**：不要笼统断言哪一侧更贵，需结合目标架构和 JIT 汇编确认。

### Q7：为什么 `while (!stop)` 加了 volatile 就能退出？

**问题/场景**：一个线程轮询 `stop` 标志，另一个线程把它设为 true，加 volatile 后循环为何能退出？

**分析**：volatile 的读语义要求每次读取都从内存获取最新值（并带有 Acquire 语义），JIT 不能把读取提到循环外；同时线程 B 的 volatile 写对后续读可见。更严格地说，这是 volatile 规则 + 程序顺序规则的传递结果。

**解决思路**：状态标志位跨线程读写时，在标志上加 volatile，避免 JIT 把读取提到循环外导致死循环。

### Q8：数据竞争和竞态条件是一回事吗？

**问题/场景**：数据竞争与竞态条件（Race Condition）有什么区别？

**分析**：不是一回事。数据竞争是 JMM 层面的内存访问冲突（同一变量、至少一个写、无 happens-before 关系）；竞态条件更宽泛，指结果依赖执行时序（典型如 check-then-act），即使没有数据竞争也可能出现竞态条件。正确同步是消除数据竞争的必要条件，但业务逻辑上的竞态还需要用原子操作、锁或状态机来解决。

**解决思路**：先用 happens-before 规则消除数据竞争，再针对业务时序问题用原子操作、锁或状态机保护。

### Q9：32 位 JVM 上 long/double 读写一定原子吗？

**问题/场景**：在 32 位 JVM 上，long/double 的读写一定是原子的吗？

**分析**：JMM 规范允许非 volatile 的 `long`/`double` 读写拆成两次 32 位操作；要获得原子性保证，需要 `volatile long` / `AtomicLong`。主流 64 位 JVM 实际按原子实现，但写严格代码时不要依赖未规范保证的行为。

**解决思路**：跨平台或严格代码中，64 位共享变量用 `volatile long` 或 `AtomicLong`。

### Q10：怎么判断一段代码是否线程安全？

**问题/场景**：面对一段多线程代码，如何快速判断是否线程安全？

**分析**：就问一句话：写和读之间，能不能用 happens-before 规则连成一条链？能连起来，且原子性也满足，就安全；连不起来，或者复合操作没保护，就存在并发风险。

**解决思路**：找出共享变量，找出写和读之间的同步动作，用八条规则和传递性连成链；连不起来的就是并发风险。

---

## 十三、小结

1. **JMM 抽象出主内存 + 工作内存**，规定线程间通信必须经过主内存；它是并发语义规范，不等于 JVM 内存结构（堆、栈、方法区）。
2. **问题根源是缓存、写缓冲区、编译器重排序、CPU 重排序**；单线程靠 as-if-serial 保持结果不变，多线程要靠 JMM 提供的手段。
3. **happens-before 是可见性承诺，不是时间顺序**；JVM 通过限制编译器优化、插入内存屏障、刷新/失效缓存来兑现它。
4. **内存屏障分为 LoadLoad、StoreStore、LoadStore、StoreLoad**；StoreLoad 开销最大，x86 与 ARM 对屏障的需求差异很大，JVM 会按平台处理。
5. **volatile 保证可见性与有序性，不保证复合操作的原子性**；关键在于「新值是否依赖旧值」。
6. **synchronized 三者都保证**；**final 保证正确构造后的安全发布**（前提是 this 不逸出）。
7. **DCL 单例的 volatile 是为了禁止「对象半初始化」的重排序**，并保证初始化结果对其他线程可见。
8. **DRF-SC：正确同步的程序表现得像顺序一致**；不要依赖数据竞争的任何行为，用同步规则把访问保护起来。
9. **JDK 9+ 的 VarHandle** 提供 Plain / Opaque / Acquire-Release / Volatile 的更细粒度内存序，主要用于并发库内部。

判断并发代码是否线程安全，不要靠猜重排序，也不要靠「压测没复现」：去问写和读之间，能不能用 happens-before 规则连成一条链。**

---

## 附录：参考资料与工具箱

| 类别 | 推荐资源 |
|------|---------|
| **官方规范** | [JLS §17 Threads and Locks](https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html) / [JSR-133 FAQ](https://www.cs.umd.edu/~pugh/java/memoryModel/jsr-133-faq.html) |
| **经典论文** | [JSR-133: Java™ Memory Model and Thread Specification](https://www.cs.umd.edu/~pugh/java/memoryModel/jsr133.pdf) / [The Java Memory Model (Manson, Pugh, Adve)](https://www.cs.umd.edu/~pugh/java/memoryModel/) |
| **源码与博客** | [Doug Lea：The JSR-133 Cookbook for Compiler Writers](https://gee.cs.uwm.edu/dl/jmm/cookbook.html) |
| **书籍** | 《Java 并发编程实战》（Brian Goetz 等）、《深入理解 Java 虚拟机》（周志明）、《Java 并发编程的艺术》 |
| **验证工具** | [JCStress](https://github.com/openjdk/jcstress)（并发交错压力测试） / `javap -c -v`（看字节码 ACC_VOLATILE）/ JMH（性能测试） |
| **延伸阅读** | VarHandle 文档、`java.util.concurrent` 包文档、MESI 缓存一致性协议、Store Buffer 与 Invalidate Queue |

---

*文档版本：v1.0 | 维护者：DrizzlePal 技术组 | 系列：Java 并发（JUC）系列 · 第 1 篇*
