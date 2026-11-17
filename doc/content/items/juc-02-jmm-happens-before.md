# JMM 与 happens-before：编译器能做和不能做的事

> 标签：JUC、happens-before、内存屏障

上一篇留了个问题：`if (instance == null) { ... instance = new Dcl(); }` 为什么在字段前加个 `volatile` 才算写对？字节码看起来明明是有序的——`new`、`invokespecial <init>`、`putstatic`，三步依次排着。

答案是：**字节码有序不代表执行有序**。JMM 允许 `putstatic` 那次引用写提前到构造完成之前生效，另一个线程就会拿到一个字段全为默认值的对象。这不是 JVM 的 bug，是规范留出的空间——只要单线程观察不到差别，重排就是合法的。

想把这件事说清楚，得先把 JMM 到底规定了什么讲明白。

## 一、JMM 描述的不是内存，是允许出现的结果

很多人第一次接触 JMM 是在"主内存/工作内存"那张图上。那套比喻来自很老的规范版本，Java 5（JSR-133）之后，JMM 的正式表述换了一种风格：它不描述数据存在哪里、怎么流动，而是**枚举一个程序允许出现哪些执行结果**。

具体是三层约束：

1. **每个线程内部，行为必须和单线程执行一致**（as-if-serial 的底线）。
2. **跨线程的读写，如果它们之间有 happens-before 关系，那么顺序与可见性都有保证**。
3. **没有 happens-before 关系的两次冲突访问，读到的值可以是任何值**——但不能凭空造出一个从未写入过的值（因果性要求，文献里叫 "out of thin air" 禁止）。

第三条是很多人没意识到的部分。它保证了：哪怕全是数据竞争，你也不会读到 `x == 3` 而从来没人写过 3。JMM 允许的是"读到旧值、读到别人的值、读到半成品"，不允许"无中生有"。

于是"数据竞争"有了精确定义（JLS 17.4.5）：两次访问同一变量、至少一次是写、并且它们之间没有 happens-before 排序。程序里只要存在这样的访问对，任何结果都不奇怪。反过来，一个程序如果**所有**执行里都没有数据竞争，就叫 correctly synchronized，此时它的行为等价于顺序一致：所有操作可以看成按某个全局顺序执行，而每个线程内部的顺序与代码一致。

## 二、八条规则，每条配一段代码

happens-before 是一组"动作对"的集合。八条规则里，一条管单线程内部，六条管跨线程的配对动作，最后一条负责把它们串起来。

**① 程序次序规则**：同一线程里，前面的语句 happens-before 后面的语句。

```java
int a = 1;      // ① 先于
int b = a + 1;  // ① 后于（有数据依赖，重排不了）
```

注意它只管"看起来的顺序"，不影响重排：两条没有依赖的语句照样可以换位置，只要单线程结果不变。所以这条规则单独拿出来，对别的线程毫无意义——它必须跟别的规则连起来才产生跨线程可见性。

**② 监视器锁规则**：对同一把锁的 unlock happens-before 后续的 lock。

```java
// 线程 A
synchronized (lock) { shared = 42; }     // unlock 时，shared 的写被"释放"出去
// 线程 B
synchronized (lock) { int v = shared; }  // lock 成功，能看到 42
```

**③ volatile 变量规则**：对同一 volatile 字段的写 happens-before 后续对它的读。

```java
volatile boolean ready;
int data;
// A: data = 42; ready = true;
// B: if (ready) use(data);     // 读到 true，就一定读得到 42
```

这一条比"读到最新值"强得多：它把 `ready` 之前的所有普通写一起带了过去。这就是 volatile 常被用来做"一次性发布"的原因。

**④ 线程启动规则**：`Thread.start()` happens-before 该线程里的任何动作。

```java
x = 1;
new Thread(() -> System.out.println(x)).start();   // 一定打印 1
```

**⑤ 线程终止规则**：线程里的所有动作 happens-before 其他线程从它的 `join()` 返回（或者通过 `isAlive()` 观察到它结束）。

```java
t.start();
t.join();
System.out.println(x);   // 线程 t 里对 x 的写，这里一定看得到
```

**⑥ 线程中断规则**：`interrupt()` happens-before 被中断线程检测到中断（`isInterrupted()` 返回 true 或抛 `InterruptedException`）。

```java
// A: t.interrupt();
// B（在 t 里）: while (!Thread.currentThread().isInterrupted()) { ... }
```

**⑦ 对象终结规则**：一个对象的构造器结束 happens-before 它的 `finalize()` 开始。这条在现代代码里基本用不上（`finalize` 已被弃用，JDK 18 起标记为 deprecated for removal，JDK 21 上仍可用但不建议），列在这里只是为了规则完整。

**⑧ 传递性**：A hb B、B hb C，则 A hb C。

这条才是把上面七条变成实用工具的东西。举例：

```java
// 线程 A
data = 42;
synchronized (lock) { flag = true; }   // ②: data→unlock，①: unlock 前的写
// 线程 B
synchronized (lock) { }                 // ②: lock 之后能看到 A 的所有写
int v = data;                           // ⑧: 传递过来
```

单看 ① 和 ② 都只能说明一部分，串起来才知道 `data` 为什么在 B 里可见。

![happens-before 的八条规则，以及靠传递性接成链](assets/juc-02-happens-before.svg)

## 三、happens-before 不是"先发生"

中文把它译成"先行发生"，容易误读成时间上的先后。它不是。

真实的含义只有两句：**如果 A hb B，那么 A 的结果对 B 可见，并且 A 不会被重排到 B 之后**。至于 A 和 B 在物理时间上谁先执行，规范不管；两个没有 hb 关系的操作，谁先谁后都合法。

有个容易绕晕的地方：`A hb B` 并不意味着 `B` 一定在 `A` 之后执行。它保证的是"如果 B 读到了 A 写进去的值，那么 A 之前的写对 B 都可见"。

```java
// 线程 A:  x = 1;  volatileFlag = true;
// 线程 B:  if (volatileFlag) { print(x); }
```

如果 B 的读发生在 A 的写之前，它读到的就是旧值，`if` 不进——这次执行里那条边根本没有触发。hb 是条件性的：它约束"读到之后能看到什么"，不约束"什么时候读"。

这也解释了为什么"数据竞争"的判定不能靠读代码顺序。你必须在所有跨线程的读写对之间找出 hb 链：一条都没有，就是竞争；有链，才有保证。

还有一点常被误读：这些边都是**单向**的。A 释放锁 happens-before B 获取锁，反过来不成立；B 之后对共享变量的写，A 看不到，除非再有一次反方向的同步。同理，`volatile` 的写 happens-before 后续的读，而"读 happens-before 后续的写"这件事根本不存在——它只有可见性方向的承诺，没有"我读过之后别人必须看到我"的承诺。这一点在写"发布—订阅"式代码时特别容易搞反：发布方负责 `volatile` 写，订阅方负责 `volatile` 读，方向只有一个。

## 四、四种屏障：语义写在哪，指令落成什么

规范只给语义，落到具体 CPU 上需要指令。HotSpot 用的是四类屏障（名字来自 Doug Lea 的 JSR-133 cookbook，不是规范术语）：

| 屏障 | 阻止什么重排 | 典型用法 |
| --- | --- | --- |
| LoadLoad | 前面的读不能被后面的读越过 | volatile 读之后 |
| StoreStore | 前面的写不能被后面的写越过 | volatile 写之前 |
| LoadStore | 前面的读不能被后面的写越过 | volatile 读之后 |
| StoreLoad | 前面的写不能被后面的读越过 | volatile 写之后；全能屏障，最贵 |

`volatile` 的写被编译成「StoreStore + 写 + StoreLoad」，读被编译成「读 + LoadLoad + LoadStore」。写侧的 StoreLoad 是四者里最贵的——它要求这个 store 真正对全局可见之后，后面的 load 才能执行。

![四种屏障摆在 volatile 读写两侧的位置](assets/juc-02-barriers.svg)

不同 CPU 上"落成什么指令"差别很大：

- **x86** 是 TSO（全序存储），只允许 StoreLoad 一种重排。所以 volatile 写只需要一条带 `lock` 语义的指令（`lock addl $0, (%rsp)` 这类空操作也算，它靠 `lock` 前缀清 store buffer），volatile 读**什么指令都不加**——TSO 已经保证了 LoadLoad/LoadStore。
- **ARM / POWER** 是弱内存模型，读写两侧都要真屏障（`dmb ish` 一类）。这也是同一段 Java 代码在 ARM 上跑得更"慢"的原因之一。

上面这些是 JVM 实现层面的常见做法，我没有在本机反汇编核对（`-XX:+PrintAssembly` 需要 hsdis 插件）。要确认自己这台机器上编译成了什么，得自己装 hsdis 看。

## 五、volatile 到底保证了什么

把语义收一下，四条：

1. **可见性**：写之后，任何后续读都能看到（靠 hb 边）。
2. **禁止重排**：写之前的操作不会被挪到写之后，读之后的操作不会被挪到读之前。
3. **不保证原子性**：`volatile int i; i++` 依然不是原子的。
4. **单个 volatile 字段的读/写本身是原子的**，`volatile long`、`volatile double` 也是（这一点和非 volatile 的 64 位写不同，见 JLS 17.7）。

在字节码层面，volatile 只是字段的一个访问标志，`javap -v` 里能看到：

```text
volatile int v;
  descriptor: I
  flags: ACC_VOLATILE

int plain;
  descriptor: I
  flags:
```

解释器执行时靠这个标志决定要不要插屏障；JIT 编译时同理。所以"volatile 有没有生效"是可以在字节码里核对的，不用猜。

这里有个边界要提前划清：**`volatile` 只保护"这一个字段"的读写，不保护它指向的内容**。`volatile int[] arr` 保证你看到的是那个数组引用，不保证你能看到 `arr[0]` 的最新值——数组元素不是 volatile 字段，写元素和读元素之间没有边。`volatile Map` 同理：换整个引用安全，往里 `put` 不安全。想安全地更新内容，要么换成 `AtomicIntegerArray` 这类专为元素设计的类，要么每次都替换成新的不可变对象。

JDK 9 之后多了一档更细的控制：`VarHandle` 提供 `getAcquire`/`setRelease`/`getOpaque`/`setOpaque`，语义比 volatile 弱、比普通字段强。比如只需要"写之前的东西别跑到后面去"，用 `setRelease` 就够，不必付 StoreLoad 的代价。这个类在 JDK 8 上不存在——我拿 JDK 8 编译下面这段，直接报 `cannot find symbol: class VarHandle`，换成 JDK 17 才能跑通：

```java
// class Foo { int value; }
static final VarHandle V = MethodHandles.lookup()
        .findVarHandle(Foo.class, "value", int.class);

V.setVolatile(foo, 7);      // 等价于 volatile 写
V.getVolatile(foo);         // 等价于 volatile 读
```

实务上，业务代码里用 `VarHandle` 的场合很少（主要是框架、并发容器、序列化库）；知道它存在，是为了在读到 `StampedLock`、`ConcurrentHashMap` 源码时不至于困惑——那些地方的 acquire/release 语义不是作者随手写的。

## 六、DCL 为什么必须 volatile

现在回到开头。JDK 8 编译出来的 `get()` 是这样：

```text
17: new           #3        // class Dcl
20: dup
21: invokespecial #4        // Method "<init>":()V
24: putstatic     #2        // Field instance:LDcl;
```

字面上是"分配 → 构造 → 发布"。但 JMM 只要求单线程观察一致：在没有同步的情况下，这三步的相对顺序对别的线程没有任何承诺。于是 `putstatic` 可以被提前到 `invokespecial` 完成之前生效——另一个线程在 `if (instance == null)` 处看到非 null，直接返回，拿到的对象字段全是 0/null。

这里缺的正是 ③：`instance` 是普通字段，写它和读它之间没有任何 hb 边，所以读到什么都不奇怪。加上 `volatile`，写侧就有了 StoreStore（保证构造里的写先落地）+ StoreLoad（保证这次写不被后面的读越过），读侧有了 LoadLoad，两步之间接上了 ③ 那条边。

我试着在这台 x86_64 上把它跑坏：8 秒里不停新建两个线程，一个走 `get()`，一个无锁读 `instance` 并检查字段，一次"半成品"都没抓到。**这不是它安全，是 x86 的 TSO 不重排 StoreStore**——而 DCL 的失效恰好需要那次引用写越过构造里的写。换 ARM 就不一样了。这类问题永远不能靠"我这跑不出来"结案。

顺带回答一个常见疑问：把整个 `get()` 方法声明成 `synchronized`，是不是就不用 `volatile` 了？是。那样每次读都在锁里，写侧的 unlock 和读侧的 lock 接上 ② 那条边，返回值也在同一个临界区里。DCL 之所以需要 `volatile`，恰恰是因为它把**第一次检查放在了锁外**——想省掉那次加锁，就得自己补一条边。

顺带说，DCL 在今天基本没必要写。要么用静态内部类（类初始化由 JVM 保证线程安全，且天然延迟）：

```java
private static class Holder { static final Dcl INSTANCE = new Dcl(); }
public static Dcl get() { return Holder.INSTANCE; }
```

要么直接用枚举单例，要么干脆在启动时初始化好。DCL 的价值现在主要是当教学样本——它是"看起来对、实际依赖内存模型"的最小例子。

## 七、final 的安全发布

`final` 字段有一条独立的语义（JLS 17.5），不走 volatile 也不走锁：

- 构造器里对 `final` 字段的写，在构造器结束时被"冻结"（freeze）。
- 任何线程只要在 freeze 之后读到这个对象的引用，就一定能看到 `final` 字段的构造值。

这条规则让"不可变对象天然线程安全"有了依据：`Integer`、`LocalDate` 这些类没有一处同步，靠的就是所有字段 `final` 加构造期赋值。`String` 也算这一类，只是它把 `hash` 缓存在一个非 final 字段里，那是一次良性竞争——算错了重算一遍，结果一样。

它有两个前提，缺一个就失效：

1. **构造器里不能泄漏 `this`**。把 `this` 注册到监听器、放进静态集合、传给另一个线程，freeze 就发生在别人拿到引用之后了，规则不再成立。
2. **只保护字段本身，不保护字段指向的内容**。`final int[] arr` 保证你能看到那个数组引用，不保证能看到数组里元素的写——数组元素不是 final 字段。

比较一下三种发布方式，都能给出安全发布，代价不同：

| 方式 | 需要什么 | 适用 |
| --- | --- | --- |
| `final` 字段 | 构造器不泄漏 `this` | 不可变对象，首选 |
| `volatile` 引用 | 一次 volatile 写 | 单例、配置快照 |
| 锁 | 读写都在临界区 | 需要复合操作时 |

## 八、收束

JMM 这套东西的实用价值，是让你能回答一个问题："这两次跨线程访问之间，有没有一条 hb 链？"有，就放心；没有，就别指望测试能帮你兜住。

三处最容易记岔的地方：happens-before 不是时间先后；volatile 只保证单次读写的原子性和可见性，管不了 `i++`；final 的安全性靠的是构造器不泄漏 `this`，不是靠字段类型。

下一篇回到最常用也最容易被低估的那个关键字：`synchronized`。它同时解决三个问题，代价是串行，而 HotSpot 为了把这份代价压下去，在对象头上做了不少文章。

---

_JUC 系列 02｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
