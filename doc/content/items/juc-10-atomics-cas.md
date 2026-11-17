# 原子类与 CAS：一次自旋值多少钱

> 标签：JUC、CAS、原子类

把每秒要加几百万次的计数器从 `synchronized` 换成 `AtomicLong`，QPS 没动，`top -H` 里那几根线程的 CPU 倒是先满了——这类结果常被归因成"换错了 API"，其实是 CAS 的模型没想清楚。它不是"无锁所以更快"，只是把排队从操作系统的等待队列挪到了 CPU 的寄存器里。挪过去一样要花钱，只是账单换了个地方寄。

这篇按这条线走：CAS 的原子性和代价从哪来、JDK 9 之后对外怎么描述它、ABA 在什么条件下才会真的咬人、以及 LongAdder 用分片换掉了什么。

先说清一件事：文中的对比数字来自我这台 16 核 WSL 机器上的一次性小实验，不是基准测试。参数写出来是为了让人能复现同一个**相对关系**，不是让你记住"18 倍"这个数。

## 一、原子性从哪来，代价又在哪

`AtomicInteger` 的核心就这几行（JDK 8）：

```java
private static final Unsafe unsafe = Unsafe.getUnsafe();
private static final long valueOffset;
static {
    valueOffset = unsafe.objectFieldOffset(AtomicInteger.class.getDeclaredField("value"));
}
private volatile int value;

public final boolean compareAndSet(int expect, int update) {
    return unsafe.compareAndSwapInt(this, valueOffset, expect, update);
}
```

`value` 本身是 `volatile`，所以 `get()` 就是一次 volatile 读。原子性不在字段上，在 `compareAndSwapInt` 这条指令里：它把"读当前值、和 expect 比较、相等则写 update"三件事合成一个不可分割的动作，返回是否写成。字段偏移 `valueOffset` 是类初始化时算出来的，所以后续每次调用都不需要反射。

`set` 之外还有个 `lazySet`（内部是 `Unsafe.putOrderedInt`）：值写出去，但不承诺"我之前的所有写"对别人可见。用它发布一个已经构造完的不可变对象（替换一个快照引用）是合适的；用它做"改完立刻要别人看见"的同步就不合适，那需要 `set`。

JDK 17 的实现长得几乎一样，只是 `Unsafe` 换成了 `jdk.internal.misc.Unsafe`，源码里还留着一句注释：`This class intended to be implemented using VarHandles, but there are unresolved cyclic startup dependencies.` 也就是说，对外语义早就用 VarHandle 描述，内部为了避开类初始化顺序问题，仍然走偏移量 CAS。

硬件这一层决定了代价。x86 上是 `lock cmpxchg`，`lock` 前缀保证原子，实现上一般是独占那条缓存行（必要时退化到锁总线）；ARMv8 是 `LDXR/STXR` 这组独占读写，`STXR` 失败就得从头再来，v8.1 之后才有单条 `CAS`。不管哪种，成功的那一次都要求这个缓存行处于独占状态——别的核手里的副本必须作废。所以同一个地址上的 CAS 天然是串行点，多核并不会让它并行，只是把"串行"藏进了缓存一致性协议里。

顺着这条就能解释一个常见现象：一个类里两个毫不相干的 `volatile long` 字段，一个线程只写 A、另一个只写 B，性能照样塌。两者落在同一条 64 字节缓存行上，每次写都在抢那一行（伪共享）。`LongAdder` 的 `Cell` 之所以要加 `@Contended`，就是在处理这件事。

## 二、JDK 9 之后：VarHandle 是给应用代码用的

`AtomicInteger` 的 javadoc 从 JDK 9 起不再说"和 volatile 一样"，而是逐条指向 `VarHandle#getVolatile`、`VarHandle#compareAndSet` 这样的方法。这个变化的意思是：内存语义有了正式的、可分级的描述，而应用代码对自己类里的字段做原子更新，正确入口是 `VarHandle`，不是 `sun.misc.Unsafe`。

```java
public class Counter {
    private volatile int value;

    private static final VarHandle VALUE;
    static {
        try {
            VALUE = MethodHandles.lookup().findVarHandle(Counter.class, "value", int.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public boolean cas(int expect, int update) {
        return VALUE.compareAndSet(this, expect, update);
    }

    public int addAndGet(int delta) {
        return (int) VALUE.getAndAdd(this, delta) + delta;
    }
}
```

`VarHandle` 比 `Unsafe` 多出来的不只是"合法"，是**可选的强度**：`getOpaque`/`setOpaque` 只保证不被人为优化掉，`getAcquire`/`setRelease` 给单向屏障，`getVolatile`/`setVolatile` 才是全序。写一个"发布对象"的场景用 `setRelease` 就够，没必要上 `setVolatile`；而 `Unsafe` 时代只有一档，想省也省不掉。

另一个实用的差别是 `compareAndExchange`：不管成功还是失败，它都返回那个字段的**当前值**。`compareAndSet` 失败只告诉你"失败了"，重试循环里还得再读一次；`compareAndExchange` 失败时顺手把别人的值带回来，少一次读。配合 `getAndAdd`（返回旧值）和 `addAndGet`（返回新值）一起记：这几个方法的名字很对称，但返回值的含义差一个增量，用错了不会报错，只是计数偏一格。

这里有个版本差异值得单独记：`weakCompareAndSet` 在 JDK 8 里是 `compareAndSet` 的别名，源码里直接 `return compareAndSet(expect, update);`。到了 JDK 9，它变成了真正的 plain 语义（不带任何内存序），方法本身也被标了 `@Deprecated(since="9")`，官方建议改用 `weakCompareAndSetPlain`。如果一份老代码用 `weakCompareAndSet` 当"弱一点但仍有 volatile 语义"的 CAS 用，升到 9 以后可见性就不再是它以为的那样了。

`sun.misc.Unsafe` 这条路也在收口：JEP 471（JDK 23）把它的内存访问方法标记为待移除。新代码没有理由再碰它。

## 三、ABA：只有节点会被复用时才咬人

ABA 的标准故事是无锁栈。栈顶是 A，A.next 是 B，线程 1 读到 `head == A`、`A.next == B`，准备执行 `CAS(head, A, B)`。这中间线程 2 把 A 弹了、B 也弹了，又把 A 推回来——如果 A 这个节点对象被复用，那么线程 1 看到的 A 还是同一个对象、`A.next` 还是 B，CAS 顺利成功，但它把已经被弹出的 B 又挂回了栈顶，B 之后的节点全是脏的。

关键在于"节点被复用"。如果每次 push 都 `new Node`，旧节点不会被重新挂上，ABA 顶多让 CAS 多成功一次无害的操作。这也是为什么用 `ConcurrentLinkedQueue`、`ConcurrentHashMap` 基本碰不到这个问题：它们不复用已删除的节点。

真要自己写无锁结构，两个现成的工具：

- `AtomicStampedReference<V>`：内部是一个 `volatile Pair<V> pair`，`Pair` 里放 `reference` 和 `stamp` 两个字段，CAS 的对象是整个 `Pair` 引用。引用相同但版本不同，比较就失败。版本号由调用方自己递增，类不管语义。
- `AtomicMarkableReference<V>`：只有一个 `boolean mark`。它只能识别"奇数次改动"，适合"这个节点有没有被标记删除"这类二值状态，不适合防 ABA（两次改动就抹平了）。

```java
AtomicStampedReference<Node> top = new AtomicStampedReference<>(head, 0);

int[] stamp = new int[1];
Node cur = top.get(stamp);          // 引用和版本一起取出
int next = stamp[0] + 1;
top.compareAndSet(cur, newNode, stamp[0], next);   // 版本对不上就失败
```

还有一个更常见的规避方式，比加版本号省事：**不复用节点**。每次更新都造一个新的不可变对象，`AtomicReference` 的 CAS 比的就是引用，旧对象被换掉之后再拿回来也不是同一个引用，ABA 自然不成立。函数式写法里那些"每次返回新快照"的更新（`updateAndGet` 里 `new State(old.x + 1)`）就是这个路子，代价是分配。

顺带说清 `AtomicStampedReference` 的取舍：`get` 返回引用、版本通过数组参数带出，看着是两步，读的其实是同一个 `Pair`，所以这两个值一定配套。但**调用方**从拿到 `stamp` 到调用 `compareAndSet` 之间，版本仍然可能被别人改掉——重试逻辑还是得自己写。它解决的是"版本可比较"，不是"帮我重试"。

## 四、AtomicIntegerFieldUpdater：省对象，不省约束

一个 `Map<Long, AtomicLong>` 存一百万个计数，光 `AtomicLong` 对象就够难受：对象头（压缩指针下 12 字节）+ 8 字节 `long`，对齐到 24 字节，一百万个就是 24MB，还没算 map 自己的 entry 数组。而这些对象里真正有用的只有那 8 个字节。

字段更新器把 `long` 直接放回业务对象里：

```java
public class Metric {
    volatile long count;        // 必须 volatile；可以 private，但不能 static / final
    private static final AtomicLongFieldUpdater<Metric> COUNT =
            AtomicLongFieldUpdater.newUpdater(Metric.class, "count");
}

COUNT.incrementAndGet(metric);
```

约束是硬的，一条都不省：

- 字段必须是 `volatile`。JDK 8 的 `newUpdater` 里直接判 `Modifier.isVolatile(modifiers)`，不满足抛 `IllegalArgumentException`。
- 不能是 `static`，也不能是 `final`（final 语义上就没法改）。
- 调用方必须能访问这个字段，创建时的 `Reflection.getCallerClass()` 和运行时的 `accessCheck(obj)` 一起把这件事卡住——跨包访问私有字段会在运行期抛 `RuntimeException`，不是编译期。

代价是每次操作多一层类型检查（`accessCheck` 要比对 `obj` 的类型），比直接 `AtomicLong` 略慢，换来的是对象数和内存。但要注意它**没有** `@Contended`：如果一百万个 `Metric` 挤在数组里、多个线程各写各的相邻元素，伪共享照样在，字段更新器帮不了你。

它还有个边界：只能改"你自己能改的类"。给第三方库的对象加原子字段没戏，只能在外面包一层自己的对象，那就又回到对象开销上了。这也是为什么 `VarHandle` 出现之后，字段更新器主要留给"老代码不想动结构"的场景。

## 五、LongAdder：把一处争用拆成 N 处

`AtomicLong` 的问题是所有线程 CAS 同一个 `value`，核越多，失败重试越多。`LongAdder` 换了个思路：争用不消失，但把它分散到多个格子里。

`Striped64`（`LongAdder` 的父类）只有三个关键字段：

```java
transient volatile Cell[] cells;      // 2 的幂，懒初始化，上限 NCPU
transient volatile long base;         // 无竞争时走这里
transient volatile int cellsBusy;     // 扩容/初始化的自旋锁

@jdk.internal.vm.annotation.Contended   // JDK 8 是 @sun.misc.Contended
static final class Cell {
    volatile long value;
}
```

`add` 的路径是三级降级：先 CAS `base`；失败就拿 `ThreadLocalRandom.getProbe()` 当哈希定位一个 `Cell`，CAS 它的 `value`；再失败进 `longAccumulate`，在那里重算 probe、必要时翻倍扩容、还不行就退回 CAS `base`。扩容前会把 `collide` 置 true 再试一轮，连续失败才翻倍，到 `NCPU` 停止——格子数不会超过核数，再分也没有并行度可分了。

同族的 `LongAccumulator` 结构一样，只是把"加法"换成传进来的 `LongBinaryOperator`。文档里那句"函数必须无副作用、满足交换律和结合律"不是客套：分片是各算各的、`get()` 时再合并，不满足交换律的函数（比如"取最新值"）在分片结构上算出来的结果取决于合并顺序，跟单线程跑出来的不是一回事。

`@Contended` 是这个设计成立的前提。几个 `Cell` 如果落在同一条缓存行上，分片等于没分，写起来还是互相作废。所以每个 `Cell` 会被填充到独占缓存行（默认 128 字节的对齐余量），代价是内存放大：16 个格子可能占 2KB 而不是 128 字节。

顺带一个成本细节：`cells` 是懒初始化的，低并发时它一直是 `null`，`add` 只碰 `base`，一个 `LongAdder` 和一个 `AtomicLong` 占的内存差不多。`@Contended` 的填充只在真的出现竞争、`cells` 被建出来之后才付。所以"用 `LongAdder` 会不会更占内存"这个问题，答案取决于并发度，不是取决于类本身。

一个常见的用法坑是 `sumThenReset()`。监控打点喜欢每秒调一次把计数清零。JDK 8 的实现是"读 `a.value` 再写 0"，这两步之间完成的 `add` 会被覆盖——那次自增直接丢了：

```java
sum += a.value;
a.value = 0L;      // 中间进来的 add 被抹掉
```

JDK 17 换成了 `c.getAndSet(0L)`，格子内部是原子的，增量不会再丢，但整体仍然不是快照：清零过程中别的线程继续加，那些增量会落到"下一轮"。所以它只适合"清零时没有并发写"或者"能接受跨轮漂移"的场景；要严格的区间计数，换一个新实例更省心。

本地单次实验，16 核、只开 8 个线程、每线程 2000 万次自增，取三轮中位数：

| 场景 | AtomicLong | LongAdder |
| --- | --- | --- |
| 1 线程 | 59.9 ms（3.0 ns/op） | 58.1 ms（2.9 ns/op） |
| 8 线程 | 2210 ms | 118 ms |

单线程上两者持平——`LongAdder` 并没有"更快的自增"，它在无竞争时也只是 CAS `base`，反而多了一层分支。差距全在竞争上：8 个线程抢同一个 `value`，`AtomicLong` 的 CAS 大面积失败重试，`LongAdder` 各写各的格子，几乎不碰面。

![LongAdder 的 base + cells 结构与 sum() 的遍历](assets/juc-10-longadder.svg)

但它换来的是**读的代价和读的语义**。`sum()` 是遍历 `base` 加所有 `cells` 累加：

```java
public long sum() {
    Cell[] as = cells; Cell a;
    long sum = base;
    if (as != null) {
        for (int i = 0; i < as.length; ++i) {
            if ((a = as[i]) != null)
                sum += a.value;
        }
    }
    return sum;
}
```

遍历过程中别的线程还在写，所以拿到的既不是某个时刻的快照，也可能比"真实值"小一点。这不是 bug，是设计：它适合"最后汇总一个计数"，不适合"用计数做决策"。用 `LongAdder` 做限流配额，会发现放过去的请求数偶尔超过阈值——判据本身就没有原子性。

## 六、四种写法放在同一台机器上

前面一直在说"哪个更快"，给一组同机对比：8 线程、每线程 200 万次自增、16 核，同一份代码里换实现，跑一次：

| 写法 | 耗时 |
| --- | --- |
| `synchronized` 代码块 | 602 ms |
| `AtomicLong` | 269 ms |
| `ReentrantLock` | 182 ms |
| `LongAdder` | 48 ms |

几个读法。第一，`synchronized` 和 `ReentrantLock` 在同一量级，`ReentrantLock` 快一些是因为 AQS 的"先 CAS 抢一下、抢不到才排队"比 monitor 的膨胀路径短，不是说它"更轻"——两者该选哪个，通常取决于要不要 `tryLock`、要不要超时、要不要多个条件队列，不取决于这点差距。第二，`synchronized` 的数字在 JDK 15 之后不能和 8 时代直接比：JEP 374 移除了偏向锁，低竞争下的那点便宜没有了。第三，跨量级的只有分片，269 → 48 是五倍多，而 602 → 182 只是三倍。

反过来说，如果临界区里不止一条语句，`AtomicLong` 那一行就不成立了。CAS 只能保证"一个变量的一次读改写"，保护不了"两个变量的关系"。转账那种"扣 A 加 B"的不变式，用两个 `AtomicLong` 拼是错的——中间那个"已扣未加"的状态一定有人能看见。

![CAS 的一次成功与失败重试，以及分片如何摊掉争用](assets/juc-10-cas-loop.svg)

## 七、几个用错的写法

**`get()` 加 `set()` 冒充自增。** `if (count.get() < limit) count.set(count.get() + 1);` 这不是原子的，两个线程可能都通过判断。要判断再加就 `compareAndSet` 循环，或者 `incrementAndGet` 之后看返回值是否超限再回滚——后者在超限时会短暂越界，得看业务能不能接受。

**把有副作用的函数传给 `accumulateAndGet`。** 它的实现是 CAS 循环，函数在每次重试时都会被重新调用一次。函数里如果写了日志、发了消息、改了外部状态，重试几次就多几次。`updateAndGet`、`getAndUpdate` 同理。这类函数必须是纯的。

**用 `AtomicReference` 保护两个字段。** `AtomicReference<Range>` 存一个不可变的 `Range(low, high)`，CAS 换引用是原子的，但"先读 low 再读 high"的两步读仍然可能读到新旧混合的值——除非一次 `get()` 拿到引用后只从这一个引用里取字段。写成 `ref.get().low` 和 `ref.get().high` 两行，就又散了。

## 八、什么时候不该自旋

把上面几条收成一张判断表：

| 情况 | 选择 | 理由 |
| --- | --- | --- |
| 单线程或低竞争自增 | `AtomicLong` | 和 `LongAdder` 同级，语义更强（`sum` 精确） |
| 高并发纯计数、偶尔读 | `LongAdder` | 分片摊掉争用 |
| 计数要参与判断（配额、水位） | `AtomicLong` 或加锁 | `LongAdder` 读不精确 |
| 每个 key 一个计数、key 极多 | 字段更新器 + 数组 | 省对象；注意伪共享 |
| 临界区不止一条语句 | `synchronized` / `ReentrantLock` | CAS 只能保护单个变量 |
| 跨对象、跨字段的不变式 | 锁 | 无锁方案要么复杂到不可维护，要么就是错的 |

`AtomicLong` 的自旋在竞争激烈时会退化成"读一次、算一次、失败、再来"，每一次失败都是一次缓存行往返。这时候锁反而更省 CPU：竞争线程被 `park` 掉，不占核。判断依据不是"哪个更快"的直觉，而是热点在哪——用 async-profiler 看 `Unsafe.compareAndSwapInt`（或 `VarHandle` 的 guard）占了多少采样，如果它在火焰图上是一根粗柱子，而这个变量又不是非共享不可，先想分片，再想换锁。

还有一个更彻底的做法常被忽略：根本不要共享。需要统计的计数改成"每线程一份，汇总时合并"，或者干脆写进 `LongAdder` 的 `Cell` 那样的结构里——本质上和分片是一回事，只是发生在应用层。

## 收束

CAS 的成本模型很简单：成功一次要独占缓存行，失败一次要重来。所有优化都是围绕这两件事做的——`LongAdder` 减少失败，`@Contended` 减少无关的独占，`VarHandle` 让你能把不需要的屏障去掉，字段更新器只是省内存。

三处容易记错的地方：`weakCompareAndSet` 在 JDK 8 等价于 `compareAndSet`，JDK 9 起才是 plain，语义变了；`AtomicStampedReference` 防的是"节点复用导致的 ABA"，不复用节点的结构不需要它；`LongAdder.sum()` 没有一致性快照，别拿它当判据。

---

_JUC 系列 10｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
