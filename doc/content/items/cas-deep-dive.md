# CAS 深入剖析：从 CPU 指令、Unsafe 到 VarHandle

> 归档自 `drizzlepal-tech-blog` | 标签：Java、并发、CAS、Unsafe、VarHandle、无锁

AtomicInteger、ConcurrentHashMap、AQS（AbstractQueuedSynchronizer），几乎所有 JUC（java.util.concurrent）工具的底层都离不开 CAS（Compare And Swap）。这篇文章从三个层次把它讲清楚：硬件层看 CPU 怎样保证「比较并交换」不可分割；Java 层看 Unsafe 如何调用 CPU 指令，以及 JDK 9 之后的 VarHandle 做了什么改变；使用层看 ABA、自旋开销、单变量等经典问题及其解法。

系列：Java 并发（JUC）系列 · 第 2 篇

## 一、CAS 是什么

CAS 涉及三个值：内存位置 V、期望值 E、新值 N：

```text
if (V 的当前值 == E) {
    V = N;
    return true;
} else {
    return false;        // 有人改过了，什么都不做
}
```

关键点：`「比较"`和`「交换"`是一条不可分割的原子操作，中间不会被别的线程插入。

它是一种乐观锁思想的实现：不加锁，直接尝试更新；失败了就说明有竞争，由调用方决定重试或放弃。典型写法是`「自旋重试"`：

```java
// AtomicInteger.incrementAndGet 的思路
int old, next;
do {
    old = value.get();                           // 读当前值
    next = old + 1;                              // 计算新值
} while (!value.compareAndSet(old, next));       // 被别人改了就重来
```

## 二、硬件层：CAS 靠什么保证原子性

### 1. x86：lock cmpxchg

`cmpxchg` 的语义：把累加寄存器（放期望值）与目标内存比较，相等就写入新值，不相等就把内存当前值读回寄存器。加上 `lock` 前缀，整条指令对其他核心不可分割。

`lock` 前缀的实现分两种情况：

| 方式 | 说明 |
|------|------|
| 缓存锁（现代 CPU 的常规路径） | 目标数据在一个缓存行内时，核心通过缓存一致性协议（MESI）取得该缓存行的独占状态，操作期间其他核心不能访问这一行，不需要锁总线 |
| 总线锁（兜底） | 数据跨缓存行（未对齐），或内存类型不支持缓存锁时，退化为锁总线，所有核访问内存都被阻塞，代价很高 |

![x86 lock cmpxchg 指令流：缓存锁与总线锁](assets/cas-01-x86-cmpxchg.drawio.svg)

另外，x86 上带 `lock` 前缀的指令本身就是全内存屏障，所以 CAS 同时带来了可见性和有序性。

HotSpot 还有个小优化：只有多处理器时才加 `lock` 前缀，单核机器上一条指令本来就不会被其他核打断。

### 2. ARM：LL/SC 与 LSE cas

早期 ARM 没有`「读—比较—写"`的单条指令，用 LL/SC（Load-Linked / Store-Conditional）：

```asm
retry:
  ldxr  w1, [addr]        ; 独占加载，并在该地址上打「独占监视器」标记
  cmp   w1, expected
  b.ne  fail
  stxr  w2, new, [addr]   ; 独占存储：期间如果别的核动过这个地址，存储失败
  cbnz  w2, retry         ; 失败就重试
```

ARMv8.1 起提供原生 `cas` 指令（LSE 扩展），JVM 检测到支持时会使用。

LL/SC 里`「没人改过也可能因为缓存行被触碰而存储失败"`，这就是为什么后面会有`「允许伪失败"`的 `weakCompareAndSet`。ARM 是弱内存模型，JVM 还需要补充屏障或使用带 acquire/release 语义的指令来达到 Java 规定的语义，具体指令序列随 JDK 版本和 CPU 而变。

## 三、Java 层（JDK 8）：Unsafe

### 1. 调用链

```text
AtomicInteger.compareAndSet(expect, update)
  → Unsafe.compareAndSwapInt(this, valueOffset, expect, update)   Java 层的 native 声明
    → Unsafe_CompareAndSwapInt（unsafe.cpp）                       JVM 的 C++ 实现
      → Atomic::cmpxchg(...)                                       按平台封装的原子操作
        → lock cmpxchg 指令                                        CPU 完成原子比较交换
```

![Unsafe 调用链：从 Java 层到 CPU 指令](assets/cas-02-unsafe-callchain.drawio.svg)

CAS 在 Java 层没有任何算法，Java 代码只负责把`「哪个对象的哪个字段"`告诉 JVM。

### 2. 对象 + 偏移量

Unsafe 不认字段名，只认对象引用 + 字段偏移量：

```java
public class AtomicInteger {
    private static final Unsafe unsafe = Unsafe.getUnsafe();
    private static final long valueOffset;            // value 字段相对对象起始地址的偏移量
    static {
        valueOffset = unsafe.objectFieldOffset(AtomicInteger.class.getDeclaredField("value"));
    }
    private volatile int value;

    public final boolean compareAndSet(int expect, int update) {
        return unsafe.compareAndSwapInt(this, valueOffset, expect, update);
    }
}
```

![对象引用 + 字段偏移量 = 实际内存地址](assets/cas-03-object-offset.drawio.svg)

实际操作的内存地址 = 对象地址 + 偏移量。偏移量在类加载后固定，所以缓存在 `static final` 里；数组元素则用 `arrayBaseOffset` 和 `arrayIndexScale` 计算。

### 3. JVM 的 native 实现

```cpp
UNSAFE_ENTRY(jboolean, Unsafe_CompareAndSwapInt(JNIEnv *env, jobject unsafe,
                                                jobject obj, jlong offset, jint e, jint x))
  oop p = JNIHandles::resolve(obj);
  jint* addr = (jint *) index_oop_from_field_offset_long(p, offset);   // 对象地址 + 偏移量
  return (jint)(Atomic::cmpxchg(x, addr, e)) == e;                     // cmpxchg 返回旧值，等于期望值才成功
UNSAFE_END
```

### 4. JIT intrinsic：连 native 调用都省了

`compareAndSwapInt` 这类方法被 HotSpot 标记为 intrinsic（内联函数）：解释器阶段走 native；方法变热、被 C1/C2 编译后，编译器直接用一条 `lock cmpxchg` 替换整个调用，没有函数调用，也没有 native 过渡。

`getAndAddInt` 在 JDK 8 的 Java 源码里是 CAS 循环，但 JIT 对它也做了 intrinsic：x86 上直接编译成 `lock xadd`，一条指令完成，不再有软件重试循环；`getAndSet` 同理对应 `xchg`。

### 5. 引用类型 CAS 的额外工作

`compareAndSwapObject` 更新的是引用，要多做两件事：

- 压缩指针：堆内引用是 32 位压缩值，期望值和新值要先编码再比较写入。
- GC 写屏障：修改了引用字段，分代收集器要标记卡表（card marking）等，所以 `AtomicReference` 比 `AtomicInteger` 略重。

## 四、JDK 9+：VarHandle

### 1. 为什么要换

| 维度 | Unsafe | VarHandle |
|------|--------|-----------|
| 定位变量 | 对象 + 偏移量（裸数字，传错可能让 JVM 崩溃） | 字段名 + 类型，有检查 |
| 是否公开 API | 否（sun.misc，内部使用，逐步被限制） | 是（java.lang.invoke） |
| 方法设计 | 按类型分散（compareAndSwapInt/Long/Object） | 统一的一套 |
| 内存序 | 基本只有 volatile 语义 | 可选多档 |
| 可操作的变量 | 字段、数组元素 | 字段、静态字段、数组元素、byte[]/ByteBuffer 视图 |

性能不是区别。区别是安全性、规范性和灵活性。较新的 JDK 在逐步收紧 `sun.misc.Unsafe` 的内存访问方法（先废弃、再警告），自己的代码不要再用它。

### 2. 使用方式

```java
class Counter {
    private volatile int value;
    private static final VarHandle VALUE;          // 必须是 static final，JIT 才能充分优化
    static {
        try {
            VALUE = MethodHandles.lookup().findVarHandle(Counter.class, "value", int.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    boolean cas(int expect, int update) { return VALUE.compareAndSet(this, expect, update); }
    int getAndAdd(int delta)           { return (int) VALUE.getAndAdd(this, delta); }
}
```

注意三点：

- 私有字段能查到，因为 `lookup()` 在 `Counter` 内部调用，权限就是它自己的。
- 访问方法是`「签名多态"`的：返回值要显式强转，参数类型必须与变量类型严格匹配，传错会在运行时抛 `WrongMethodTypeException`，不是编译期报错。
- 声明成 `static final` 是为了让 JIT 把它当常量优化。

### 3. 四类变量

它们的区别只是定位方式和坐标参数个数，之后的读写和原子方法完全一样：

| 变量类型 | 创建方式 | 调用时的坐标 |
|----------|----------|-------------|
| 实例字段 | `findVarHandle(类, "字段名", 类型)` | 对象 |
| 静态字段 | `findStaticVarHandle(...)` | 无 |
| 数组元素 | `MethodHandles.arrayElementVarHandle(int[].class)` | 数组 + 下标 |
| 字节视图 | `MethodHandles.byteArrayViewVarHandle(int[].class, 字节序)` | 字节数组 + 字节偏移 |

```java
// 对原生数组的某个元素做 CAS（AtomicIntegerArray 做不到"直接操作现成数组"）
VarHandle ARR = MethodHandles.arrayElementVarHandle(int[].class);
int[] a = new int[4];
ARR.compareAndSet(a, 2, 0, 1);

// 把 byte[] 当作大端 int 读写，解析协议很方便
VarHandle INT_BE = MethodHandles.byteArrayViewVarHandle(int[].class, ByteOrder.BIG_ENDIAN);
byte[] buf = new byte[8];
INT_BE.set(buf, 0, 0x12345678);
int x = (int) INT_BE.get(buf, 0);
```

数组元素和字节视图，是 `AtomicXxxFieldUpdater` 做不到的能力。

### 4. 四档访问模式

这是 VarHandle 最大的价值：按需选择，只为需要的保证付费。

| 模式 | 方法前缀 | 保证 |
|------|----------|------|
| Plain | `get` / `set` | 和普通读写一样，无可见性与顺序保证 |
| Opaque | `getOpaque` / `setOpaque` | 对单个变量的访问不被省略、不被合并，按程序顺序，最终可见；不约束与其他变量的顺序，不建立 happens-before |
| Acquire / Release | `getAcquire` / `setRelease` | 单向屏障：`release` 写之前的读写不能重排到它之后，`acquire` 读之后的读写不能重排到它之前；配对使用可发布数据 |
| Volatile | `getVolatile` / `setVolatile`、`compareAndSet` | 最强，顺序一致 |

![VarHandle 四档访问模式：Plain / Opaque / Acquire-Release / Volatile](assets/cas-04-varhandle-modes.drawio.svg)

`Acquire/Release` 与 `Volatile` 的差别，在于 `Store-Load` 这一对：`Release/Acquire` 不提供最贵的 `StoreLoad`，所以两个线程各自`「先 release 写、再 acquire 读对方"`的写法，仍可能都读到旧值；`Volatile` 则不会。

选择原则：拿不准就用 `Volatile`（`compareAndSet`、`getVolatile`），正确性第一；只有写并发框架、并且有性能数据证明瓶颈时才降档，降档后的代码很难靠普通测试发现问题，要用 `jcstress` 之类的工具验证。

### 5. weakCompareAndSet 与 compareAndExchange

```java
// 弱 CAS：即使当前值等于期望值也可能返回 false（伪失败），必须放在重试循环里
int v;
do {
    v = (int) VALUE.getVolatile(this);
} while (!VALUE.weakCompareAndSet(this, v, v + 1));

// compareAndExchange：返回"当时实际读到的值"，失败后可直接当作新的期望值重试
int witness = (int) VALUE.compareAndExchange(this, expect, update);
// witness == expect 表示成功
```

### 6. 原子操作的三类

| 类别 | 方法 | 说明 |
|------|------|------|
| CAS 类 | `compareAndSet`、`compareAndExchange`、`weakCompareAndSet*` | 比较，相等才更新，可能失败，需要自己重试 |
| 无条件交换 | `getAndSet` | 直接设置，返回旧值，不会失败 |
| 读改写 | `getAndAdd`、`getAndBitwiseOr/And/Xor` | 不会失败；x86 上 `getAndAdd` 是单条 `lock xadd` |

能用 `getAndAdd` 就别手写 CAS 循环：前者在支持的硬件上是单条指令，不因竞争而反复重试。需要`「先看看再决定改不改"`才用 CAS（取最大值、条件更新、状态流转）。

## 五、CAS 的三大经典问题

### 1. ABA 问题

现象：线程 1 读到 A，被挂起；线程 2 把 A → B → A；线程 1 恢复后 CAS 成功，但中间其实变过。

对单纯的计数器通常无害。

对无锁栈、链表这类依赖`「栈顶没变过"`的结构可能出错（节点被弹出又压回，但它的 `next` 已经变了）。

Java 有 GC，被引用的对象不会被回收复用，C/C++ 里`「地址被释放后又分配给新对象"`的那种 ABA 基本不会发生；但对象池复用节点、值回到原值这类`「逻辑上的 ABA"`仍然存在。

解决方案：

```java
AtomicStampedReference<Integer> ref = new AtomicStampedReference<>(100, 0);

int[] stampHolder = new int[1];
Integer cur = ref.get(stampHolder);              // 同时取出值和版本号
int stamp = stampHolder[0];
// 值和版本号都匹配才成功，每次修改版本号 +1
boolean ok = ref.compareAndSet(cur, cur - 10, stamp, stamp + 1);
```

![ABA 问题与版本号解决方案](assets/cas-05-aba-problem.drawio.svg)

| 方案 | 说明 |
|------|------|
| `AtomicStampedReference` | 值 + 版本号 |
| `AtomicMarkableReference` | 值 + 布尔标记，只关心`「是否被改过"`（无锁链表的逻辑删除常用） |
| 打包进 `long` | 高 32 位版本号、低 32 位业务值，一次 CAS 同时校验，没有额外对象 |
| 设计层面避免 | 不可变节点、状态单向流转、数据库用 `version` 字段 |

踩坑提醒：这类引用 CAS 比较的是 `==`，`expected` 必须是 `get()` 取出来的同一个引用。`Integer` 超出缓存范围（-128 到 127）后，自己再装箱一个等值对象会比较失败。

### 2. 高竞争下的自旋开销

竞争激烈时，大量线程 CAS 失败、反复重试，CPU 空转；同一个缓存行在各核之间来回抢占（缓存行乒乓），线程越多吞吐反而可能越低。

| 对策 | 说明 |
|------|------|
| `LongAdder` / `LongAccumulator` | `base` + `Cell[]`，线程按哈希落到不同的格子各自 CAS，`sum()` 汇总。代价：`sum()` 不是某一时刻的精确快照，占用内存更多，不适合`「读到值立刻做精确判断"`的场景 |
| 退避 | 失败多次后 `Thread.onSpinWait()`（JDK 9+，对应 x86 pause）、`Thread.yield()`，或指数退避、随机退避 |
| 超限降级为锁 | 先 CAS 重试若干次，仍失败就用锁让线程挂起，`synchronized` 的锁升级就是这个思路 |
| 减少冲突本身 | 分片、线程本地累积后批量提交、缩短 CAS 循环里的计算 |

![LongAdder 分片机制：base 与 Cell 数组](assets/cas-06-longadder-sharding.drawio.svg)

### 3. 只能保证单个变量的原子性

需要同时更新多个变量并维持约束（比如 `lo <= hi`）时，两次独立的 CAS 之间别的线程能看到中间状态。

```java
record Range(int lo, int hi) {}
AtomicReference<Range> ref = new AtomicReference<>(new Range(0, 10));

Range old, next;
do {
    old = ref.get();
    next = new Range(old.lo() + 1, old.hi());
    if (next.lo() > next.hi()) throw new IllegalStateException("违反约束");
} while (!ref.compareAndSet(old, next));     // 两个字段一起生效
```

办法：合并成不可变对象整体替换；数值范围小就打包进一个 `long`；逻辑复杂就直接加锁，不要为了`「无锁"`而硬凑。

## 六、使用层面的陷阱

| 陷阱 | 说明 | 对策 |
|------|------|------|
| check-then-act 被拆开 | `if (a.get() < 10) a.incrementAndGet()`，检查与更新之间别人可能已改 | CAS 循环，或 `updateAndGet`、`accumulateAndGet` |
| 更新函数有副作用 | `updateAndGet(fn)` 冲突时会重复执行 `fn` | 函数必须纯、无副作用、尽量快 |
| 混用原子与普通访问 | 一部分地方走 `getAndAdd`，另一部分直接 `value = value + 1` | 同一个变量的所有并发修改都走原子操作 |
| 弱内存序误用 | `Plain`、`Opaque`、`weakCompareAndSet` 不建立 happens-before，还可能伪失败 | 拿不准用 `Volatile` 版本，弱版本放进重试循环 |
| 伪共享 | 多个独立原子变量落在同一缓存行，互相使对方缓存失效 | 缓存行填充；JDK 内部用 `@Contended`（用户代码需 `-XX:-RestrictContended`）；`LongAdder` 的 `Cell` 已处理 |
| 饥饿 | CAS 是 lock-free（系统整体有进展），不是 wait-free，个别线程可能长期失败 | 限制重试次数后降级，或用公平锁 |
| 对象分配压力 | `AtomicReference` + 不可变对象，每次更新都分配新对象 | 能打包成 `long` 就打包，热点路径评估 GC |
| 只在单个 JVM 内有效 | 多实例、多进程间 CAS 无效 | 数据库版本号、Redis Lua、分布式锁（见本系列第 6 篇） |

## 七、原子操作 ≠ 线程安全

单个原子操作保证原子性、可见性（以及按所选内存序的有序性），但下面这些情况依然不安全：

```java
AtomicInteger count = new AtomicInteger();
if (count.get() < 10) {            // ① 检查
    count.incrementAndGet();       // ② 更新     ← ①② 之间别的线程可能已经把值加到 10
}

// 正确：把"检查 + 更新"做成一个整体
int cur;
do {
    cur = count.get();
    if (cur >= 10) return false;
} while (!count.compareAndSet(cur, cur + 1));
return true;
```

另外三类：多变量联合约束（用不可变对象整体替换）、原子变量指向的对象本身不是线程安全的（`AtomicReference<List>` 只保护引用的读写）、选错弱内存序。

## 八、原子操作、CAS、volatile 的关系

原子操作 ⊇ volatile 的可见性和有序性 + 读改写的原子性

| 特性 | volatile | 原子操作（CAS、getAndAdd 等） |
|------|----------|------------------------------|
| 可见性 | ✔ | ✔ |
| 有序性 | ✔ | ✔ |
| 复合操作原子性 | ✘ | ✔ |

所以 `AtomicInteger` 内部的 `value` 字段本身就是 `volatile`，`get()` 直接读它；CAS 方法同时具备 `volatile` 读和写的语义。选择上：直接赋值、不依赖旧值（标志位）用 `volatile`；新值依赖旧值（`i++`、条件更新）用原子类或锁。

## 九、CAS 还是锁

| 适合 CAS | 适合锁 |
|----------|--------|
| 竞争不激烈、临界操作短小（计数、标志位、状态切换） | 竞争激烈、临界区逻辑复杂 |
| 读多写少 | 涉及多个变量 |
| 追求低延迟、避免线程挂起 | 需要公平性、阻塞等待、可中断、超时 |

不要迷信`「无锁一定更快"`：竞争严重时，让线程挂起排队（锁）往往比所有线程一起空转更省 CPU。

## 小结

CAS 的原子性来自 CPU 指令：x86 的 `lock cmpxchg`（缓存锁 + MESI，同时是全屏障），ARM 的 `LL/SC` 或 `LSE cas`。

JDK 8 的 `Unsafe` 以`「对象 + 偏移量"`定位内存，JIT 会把它直接内联成一条指令；`getAndAdd` 在 x86 上甚至是 `lock xadd`。

JDK 9 的 `VarHandle` 是官方替代：有类型和访问检查、覆盖数组与字节视图、提供 `Plain`/`Opaque`/`Acquire-Release`/`Volatile` 四档内存序，性能与 `Unsafe` 相当。

三大问题：ABA（版本号）、自旋开销（`LongAdder`、退避、降级为锁）、单变量（不可变对象整体替换或加锁）。

原子操作只保证单个操作安全，复合逻辑要把整体做成一个 CAS 循环。
