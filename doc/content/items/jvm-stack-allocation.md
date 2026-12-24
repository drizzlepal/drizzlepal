# Java 栈上分配机制：逃逸分析与标量替换

> 归档自 `drizzlepal-tech-blog` | 标签：Java、JVM、逃逸分析、栈上分配

栈上分配机制说说

先说一个关键事实：HotSpot 并没有真正实现"栈上分配"。很多人讲的"栈上分配"，在 HotSpot 里实际是靠逃逸分析 + 标量替换达到"对象不在堆上创建"的效果。这是最常见的误解点，先把它说清楚。

## 一、要解决什么问题

堆上分配对象有代价：

分配本身要走 TLAB，竞争时要同步。
对象最终要靠 GC 回收，对象越多，GC 压力越大。

如果一个对象只在方法内部使用，方法结束就没人要了，那它根本没必要放在堆上。理想的做法：直接放在栈帧里，方法返回时随栈帧一起销毁，不需要 GC。这就是"栈上分配"的初衷。

## 二、逃逸分析（Escape Analysis）：判断的前提

JIT 编译器分析对象的作用范围，判断它有没有"逃出"当前方法或线程：

| 逃逸程度 | 含义 | 例子 |
|----------|------|------|
| 不逃逸 | 只在方法内使用，没传出去 | 局部变量，只在方法里读写字段 |
| 方法逃逸 | 被方法外部引用 | 作为返回值返回、作为参数传给别的方法 |
| 线程逃逸 | 被其他线程访问 | 赋值给静态变量、放进共享容器、被其他线程引用 |

java
// 不逃逸：Point 只在方法内部使用
int sum() {
    Point p = new Point(1, 2);
    return p.x + p.y;
}

// 方法逃逸：返回了对象
Point create() {
    return new Point(1, 2);
}

// 线程逃逸：赋给了静态变量
static Point shared;
void init() {
    shared = new Point(1, 2);
}

开启参数：-XX:+DoEscapeAnalysis（JDK 6u23 起默认开启，现代 JDK 默认就是开的）。

![逃逸分析判断：不逃逸→标量替换/锁消除；逃逸→堆上分配](assets/jvm-stack-01-escape-analysis.drawio.svg)

## 三、基于逃逸分析的三种优化

### 1. 标量替换（Scalar Replacement）：HotSpot 实际实现的"栈上分配"

标量：不能再拆分的数据，如 int、long、引用。
聚合量：能再拆分的，如对象。
做法：既然对象不会逃逸，就不创建这个对象，把它的字段拆成独立的局部变量，放在栈帧或寄存器里。
java
// 源码
int sum() {
    Point p = new Point(1, 2);
    return p.x + p.y;
}

// 标量替换后，相当于
int sum() {
    int x = 1;
    int y = 2;
    return x + y;
}

对象根本没有被创建，更不会进入堆，自然也不用 GC。开启参数：-XX:+EliminateAllocations（默认开启）。

![标量替换：对象拆成字段，放在栈帧或寄存器，不进堆](assets/jvm-stack-02-scalar-replace.drawio.svg)

### 2. 锁消除（Lock Elision）

对象不会逃逸到其他线程，就不存在竞争，对它的 synchronized 可以直接去掉：

java
void foo() {
    Object lock = new Object();     // 只在本方法内使用，不逃逸
    synchronized (lock) {           // 这把锁没有意义，JIT 会消除
        // ...
    }
}

典型例子：局部使用的 StringBuffer，它的方法是同步的，但对象不逃逸时同步可以被消除。开启参数：-XX:+EliminateLocks（默认开启）。

### 3. 栈上分配（理论上的第三种）

直接在栈帧里分配整个对象。HotSpot 没有这样实现，原因是：栈上的对象需要特殊的 GC 处理（GC 要扫描栈来找引用，对象在栈上又要更新内部引用）；以及实现复杂度和收益不成正比。所以 HotSpot 选择了更简单有效的标量替换。一些其他 JVM（如早期的 JRockit，部分资料提到 Azul 等）实现过真正的栈上分配，这里不展开，以各 JVM 文档为准。

![栈 vs 堆分配对比：HotSpot 用标量替换替代栈上分配](assets/jvm-stack-03-stack-vs-heap.drawio.svg)

## 四、什么情况下标量替换会失败

| 情况 | 原因 |
|------|------|
| 对象逃逸了（返回、传参、赋给成员变量或静态变量） | 外部需要拿到完整对象 |
| 对象太大，或者数组长度太大 | JIT 有大小限制（比如 -XX:EliminateAllocationArraySizeLimit，默认 64） |
| 对象在方法内的分支里，部分路径逃逸 | 保守起见不优化（新版本 JIT 对部分逃逸有一定处理，但不稳定） |
| 方法未被内联 | 逃逸分析主要针对内联之后的代码，调用别的方法时，如果无法内联，对象会被认为逃逸 |
| 方法没被 JIT 编译（解释执行阶段，调用次数少） | 逃逸分析是 C2 编译器做的，只对热点代码生效 |
| 对象被用在 synchronized、放入集合、做 == 比较引用等 | 可能让对象被视为需要保留完整身份 |
| 开启了某些调试选项 | 如 -Xint（纯解释）、关闭了 C2 |

## 五、验证方式

java
public class EscapeTest {
    static class Point { int x, y; Point(int x, int y) { this.x = x; this.y = y; } }

    static int sum(int a, int b) {
        Point p = new Point(a, b);       // 不逃逸
        return p.x + p.y;
    }

    public static void main(String[] args) {
        long s = 0;
        for (int i = 0; i < 100_000_000; i++) {
            s += sum(i, i);
        }
        System.out.println(s);
    }
}

对比两种运行方式：

bash
# 开启（默认）
java -Xmx20m -XX:+PrintGC EscapeTest

# 关闭逃逸分析
java -Xmx20m -XX:-DoEscapeAnalysis -XX:+PrintGC EscapeTest

关闭逃逸分析后，会看到大量 GC 日志（每个 Point 都在堆上分配）；开启后基本没有 GC，因为对象被标量替换掉了。这也是验证"栈上分配"效果的经典实验。

注意：JDK 9 起用统一日志参数 -Xlog:gc，具体参数以所用版本为准；实验结果受 JIT 预热、JDK 版本影响，需要循环足够多次让方法被编译。

## 六、对写代码的启示

不要为了"触发栈上分配"而刻意改写代码，JIT 会自动处理。
写小而短的方法：容易被内联，逃逸分析才有效。
避免不必要地让对象逃逸：比如能用局部变量就别存成成员变量。
不要依赖它做性能保证：逃逸分析是一种尽力而为的优化，是否生效取决于 JIT 的判断、代码路径、JDK 版本；性能敏感的地方要用 JMH 实测，而不是靠推测。
并发场景下，局部创建的 StringBuffer、Vector 不一定比 StringBuilder、ArrayList 慢，因为锁可能被消除（但依然不建议这样写，没有必要）。

## 七、常见误区

| 误区 | 事实 |
|------|------|
| "HotSpot 把对象分配在栈上" | 不是，HotSpot 通过标量替换让对象根本不创建，字段拆成局部变量 |
| "只要是局部变量，对象就在栈上" | 不是，局部变量只是引用在栈上，对象默认在堆上 |
| "逃逸分析一定生效" | 取决于 JIT、代码热度、内联、逃逸状态，要实测 |
| "所有 JVM 都一样" | 以上是 HotSpot 的情况，其他 JVM 实现可能不同 |

## 八、一句话总结

HotSpot 里所谓"栈上分配"，实际是 JIT（C2）通过逃逸分析判断对象不会逃出方法或线程之后，用标量替换把对象拆成局部变量，使对象根本不在堆上创建，从而减轻 GC 压力；同时还能借助逃逸分析做锁消除；它只对热点、已内联、不逃逸的小对象生效，是尽力而为的优化，而不是真正把完整对象放进栈帧，写代码时不必刻意迎合，性能判断要靠 JMH 实测。
