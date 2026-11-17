# 并发测试与性能评估：让偶发问题变成可复现

> 标签：JUC、并发测试、JCStress、JMH、性能评估

同一段非原子计数，8 条线程各加 20 万次，跑三次的结果是 `lost=1107786`、`lost=980701`、`lost=1030368`——每次都对不上，而且错得离谱。把线程降到 2 条、各加 5000 次，连跑 20 遍，只有 2 遍出错，其余 18 遍一个数都不差。

同一份代码，两种命运。这篇讲的就是怎么从"18 遍都对"走到"每遍都错"，以及错出来之后，怎么用一个可信的数字判断修复有没有生效。前半段是并发测试（窗口放大、JCStress），后半段是性能评估（JMH 的写法与坑、压测口径）。文中所有数字都来自本机实跑：JDK 17.0.16，AMD Ryzen 7 5800H / 16 vCPU 的 WSL2，JCStress 0.16，JMH 1.37。

## 一、为什么并发 bug 难复现

单测跑一万次绿、线上第一次就炸，原因不在"运气"，在四件事叠在一起：

- **窗口是纳秒级的。** 竞态发生在两条线程的指令之间，而这个间隙取决于 JIT 排出来的指令顺序、CPU 的乱序执行、缓存行的归属。改一行无关代码、换一个 JDK 小版本，间隙就变了。
- **失败常常不是异常，是数据。** 少加一次、覆盖一次、读到半初始化对象——程序继续跑，日志一切正常，只有对账时数字不对。后文那个 `lost=2774` 就是这种：没有异常栈，没有告警，只有一个不等于期望值的 `int`。
- **一次通过不构成证据。** "跑了一万次没出问题"只说明这一万次没撞上，和"没有 bug"是两件事。反过来，"跑了一次出问题"就是确凿的证据——所以并发测试的目标不是覆盖率，是**把窗口撑到必现**。
- **JDK 版本会改变结论。** 偏向锁在 JDK 15（JEP 374）默认关闭，8 上默认开启；同一段 `synchronized` 代码在 8 上可能因为偏向而看不到竞争，在 17 上就暴露出来。写"基线 8、标注 17/21"的系列，这一条必须自己跑一遍，不能照抄。

## 二、把窗口放大：从概率问题变成确定问题

![竞态窗口：放大只提高撞上的概率，给结论还得靠状态枚举](assets/juc-20-race-window.svg)

先看那组对照实验的代码，只有一个 `int` 和一个栅栏：

```java
public class BarrierRace {

    private static int counter;                 // 故意不加锁

    public static void main(String[] args) throws Exception {
        int threads = Integer.parseInt(args[0]);
        int rounds = Integer.parseInt(args[1]);
        CyclicBarrier start = new CyclicBarrier(threads);
        Thread[] ts = new Thread[threads];
        for (int i = 0; i < threads; i++) {
            ts[i] = new Thread(() -> {
                try {
                    start.await();              // 所有线程在同一条起跑线上
                } catch (Exception e) {
                    return;
                }
                for (int k = 0; k < rounds; k++) {
                    counter++;                  // 读-改-写三步，随时可被打断
                }
            }, "racer-" + i);
            ts[i].start();
        }
        for (Thread t : ts) {
            t.join();
        }
        System.out.println("expected=" + (threads * rounds) + " actual=" + counter
                + " lost=" + (threads * rounds - counter));
    }
}
```

`CyclicBarrier` 在这里的作用不是同步数据，是**对齐时间**。没有它，第一条线程可能已经把 5000 次加完了，第二条才启动，窗口根本不存在；有了它，八条线程在同一条起跑线上一起冲，碰撞概率被拉到最大。

实测的两组：

| 配置 | 运行次数 | 出错次数 | 典型输出 |
| --- | --- | --- | --- |
| 2 线程 × 5000 次 | 20 | 2 | `lost=2774`、`lost=3189` |
| 8 线程 × 200000 次 | 3 | 3 | `lost=1107786`、`lost=980701`、`lost=1030368` |

这组数字说明两件事。第一，**"偶发"是可以量化的**：2 线程 5000 次的失败率约 10%，这就是线上"几万次错一次"的缩小版。第二，**放大手段是单调的**：加线程、加迭代、对齐起点，每一样都只提高概率，不会改变问题的性质。所以顺序是——先用放大手段把它变成必现，确认根因、修掉，再把参数收回去验证。反过来做（先改代码再跑一次"看起来好了"）等于没验证。

放大手段按性价比排：

1. **对齐起点**：`CyclicBarrier`、`CountDownLatch`，或者 `Phaser`。成本最低，效果最直接。
2. **加线程与迭代**：碰撞概率随并发度上升，但要注意 CPU 核数——线程数远超核数时，调度器会把窗口拉长，反而更容易撞上，只是这时你测的已经不是"并发"而是"抢占"。
3. **人为插 `Thread.yield()` / `sleep`**：把窗口从纳秒拉到毫秒，用来**确认**某个顺序依赖确实存在。它不能留在生产代码里，但作为诊断手段非常好用——如果插了 `sleep` 之后 bug 必现，说明你对根因的判断是对的。
4. **改变 CPU 数量与绑定**：`-XX:ActiveProcessorCount=1` 让 JVM 以为只有一核（暴露代码里"并行"的假设），`taskset -c 0` 把线程压到单核上（并行变成时间片交替，暴露"依赖两条线程真同时跑"的假设，同时会让一部分跨核可见性问题消失），`taskset -c 0,1` 绑双核（跨核缓存不一致才有机会出现）。三种配置暴露的不是同一类 bug，值得都跑一遍。
5. **让 JIT 换一种排布**：`-XX:+StressLCM -XX:+StressGCM -XX:+StressIGVN -XX:+StressCCP`，JCStress 默认就会跑这几组。它改变的是编译器优化的随机性，能把"依赖某个特定指令顺序才不复现"的问题逼出来。
6. **关掉偏向锁**：`-XX:-UseBiasedLocking`。JDK 8 上默认开，很多"本地测不出竞争"的用例关掉之后就现形了。

## 三、JCStress：把"允不允许"写成断言

放大手段解决"撞上"，但撞上之后你怎么判断这次的结果是**允许的**还是**禁止的**？`counter++` 少了几个数当然是 bug，可"读到 0 还是 1"这种问题，光看输出没法下结论。JCStress 干的就是这件事：枚举所有可能的结果组合，让你给每个组合标注期望。

```java
@JCStressTest
@Outcome(id = "0, 0", expect = Expect.ACCEPTABLE_INTERESTING, desc = "两次读都没看到对方的写：store-load 被重排")
@Outcome(id = "1, 0", expect = Expect.ACCEPTABLE, desc = "只有 actor1 看到了 actor2 的写")
@Outcome(id = "0, 1", expect = Expect.ACCEPTABLE, desc = "只有 actor2 看到了 actor1 的写")
@Outcome(id = "1, 1", expect = Expect.ACCEPTABLE, desc = "两边都看到了")
@State
public class StoreLoad {

    int x;
    int y;

    @Actor
    public void actor1(II_Result r) {
        x = 1;
        r.r1 = y;
    }

    @Actor
    public void actor2(II_Result r) {
        y = 1;
        r.r2 = x;
    }
}
```

注解模型只有四个概念：`@JCStressTest` 标记用例，`@State` 是被两条线程共享的那块内存，`@Actor` 是每条线程执行的片段（一个用例最多四个 actor），`@Outcome` 给每个结果组合标上期望。`II_Result` 是"两个 int 结果"的容器，字段名就是 `r1`、`r2`，`@Outcome` 里的 `"0, 0"` 按这个顺序对应。

JDK 17.0.16、`-m quick` 下跑出来的结果：

```text
  RESULT      SAMPLES     FREQ       EXPECT  DESCRIPTION
    0, 0  136,723,608   28.43%  Interesting  两次读都没看到对方的写：store-load 被重排
    0, 1  179,292,831   37.29%   Acceptable  只有 actor2 看到了 actor1 的写
    1, 0  164,800,141   34.27%   Acceptable  只有 actor1 看到了 actor2 的写
    1, 1       23,435   <0.01%   Acceptable  两边都看到了
```

读这份结果有两个要点：

- **`0, 0` 出现了 28.43%**，意味着"两条线程各写一个变量、再读对方那个变量"在这台机器上确实会互相看不见。原因不神秘：x86 的写缓冲允许 store 之后的 load 先走，`x = 1` 还躺在缓冲区里，`r.r1 = y` 已经读到 0 了。这不是 JVM 的 bug，是内存模型允许的。
- **比例不是结论，出现与否才是。** 28% 还是 0.01% 说明的只是"这台机器上撞得多不多"，而 `FORBIDDEN` 只要出现一次就是 bug。反过来，一个 `FORBIDDEN` 状态 0 样本也不等于"永远不可能"，只等于"这轮没撞上"——所以 JCStress 的正式验证要跑完整模式（几分钟到几十分钟），CI 里用 `-m sanity` 或 `-m quick` 冒烟。

它还会自动跑多组 JVM 配置：带与不带 `-XX:+UseBiasedLocking`、带不同 `-XX:StressSeed` 的几组。上面那次 `-m quick` 一共跑了 28 个 fork（带与不带偏向锁、带与不带 Stress 选项、不同 `StressSeed`），合计约 4.8 亿个样本，我除了 `-m quick` 什么都没配。这是它比"自己写个 main 循环"强的地方：你写的循环只在一个 JVM 配置下跑，它替你把编译器的随机性也扫了一遍。

什么值得用 JCStress 验证：happens-before 关系（`volatile`、`final` 字段的发布安全）、无锁结构的正确性、双重检查锁、`ThreadLocal` 的跨线程传递。什么不值得：业务逻辑、吞吐、锁的公平性——那些不是"结果组合"能表达的。

接进 CI 我分三层：PR 里跑 `-m sanity`（几十秒，只看 `FORBIDDEN` 有没有出现）；每天定时跑 `-m default`；发版前跑完整模式并把 `results/index.html` 归档。它自带 HTML 报告，比翻日志舒服得多。普通 JUnit 想覆盖并发也不是不行，但要满足两个条件：断言的是**数据**（最终值、不变量），而不是"没抛异常"；以及必须带超时（`@Timeout` 或 `Future.get(5, SECONDS)`），否则一个死锁能把 CI 挂到天荒地老——上一篇那个转账程序就是现成的例子，它不抛异常，只是永远不结束。

## 四、JMH：写对了才叫基准

JCStress 管"对不对"，JMH 管"贵不贵"。先给结论：**微基准里最常见的错误不是测错东西，是测的东西被优化没了。**

我在同一台机器上跑了三组对照，配置统一：`@BenchmarkMode(Mode.AverageTime)`、纳秒、`@Warmup(2, 1s)`、`@Measurement(3, 1s)`、`@Fork(1)`。

```java
/** 上界是编译期常量，循环能被折叠 */
@Benchmark
public int sumConstantBound() {
    int sum = 0;
    for (int i = 0; i < 1000; i++) {
        sum += 42;
    }
    return sum;
}

/** 同一个循环，上界是 volatile 字段 */
@Benchmark
public int sumVolatileBound() {
    int sum = 0;
    for (int i = 0; i < volatileBound; i++) {   // volatileBound = 1000
        sum += 42;
    }
    return sum;
}
```

```text
Benchmark                    Mode  Cnt    Score      Error  Units
MicroBench.sumConstantBound  avgt    3    0.423 ±    0.587  ns/op
MicroBench.sumVolatileBound  avgt    3  397.977 ± 1416.002  ns/op
```

差 900 倍。差的不是"volatile 读很慢"，而是常量上界的那个循环被整段折掉了——1000 次加法在编译期就能算出结果，运行时什么都不用做，0.4ns 基本就是一次调用加返回的开销。**同一个方法体，只把上界从字面量换成字段，测出来的就不是同一件事。**

第二个对照更反直觉。我以为"算完不消费"会被 JIT 删掉，于是写了 `sumDead`（void，结果没人用）和 `sumConsumed`（结果交给 `Blackhole.consume`）：

```text
MicroBench.sumDead            avgt    3  363.728 ±  960.180  ns/op
MicroBench.sumConsumed        avgt    3  322.476 ±  475.600  ns/op
```

两者几乎一样——`sumDead` **没有**被消除。原因是它遍历的是实例字段里的 `int[]`：数组读取可能抛 NPE、可能越界，JIT 不能随便把这段删掉，于是边界检查和读都留着。所以"没消费就会被删"是个不可靠的假设：有时候会被删，有时候不会，取决于循环体里有没有可能抛异常的操作。正确做法不是赌，是**永远用 `Blackhole.consume` 明确消费**，然后在报告里写清你测的是什么。

第三个对照是我自己写错的口径，值得完整讲一遍。第一版我这么写的：

```java
@Benchmark
@Threads(4)
public long adderIncrement() {
    adder.increment();
    return adder.sum();          // ← 每次操作都把整个 sum 走一遍
}
```

结果 `adderIncrement` 162ns/op，`atomicIncrement` 54ns/op，看着像"LongAdder 在高竞争下反而更慢"。改成只做加法、`sum()` 留给事后统计：

```java
@Benchmark
@Threads(4)
public void adderAdd() {
    adder.increment();           // 每次操作只做加法
}
```

```text
Benchmark               Mode  Cnt   Score   Error  Units
CounterBench.adderAdd   avgt    3   4.153 ± 3.056  ns/op
CounterBench.atomicAdd  avgt    3  51.602 ± 27.408  ns/op
```

方向反过来了，差 12 倍。第一版测的不是"计数器加法"，是"加法 + 遍历所有 cell 求和"——`LongAdder.sum()` 会把每个 cell 扫一遍，四个线程各扫一次，代价全算进了单次操作里。这类错误在微基准里极其常见：**被测的操作里混进了本该只做一次的收尾工作**。

误差栏也要看。`397.977 ± 1416.002` 意味着 99.9% 置信区间比均值还宽，3 次迭代、1 个 fork、跑在 WSL2 上，噪音就是这么回事。所以这张表只能看数量级和方向，不能拿 322 和 363 说"Blackhole 快了 12%"——那 12% 在误差里。

JMH 还有两个用法值得单独说。一是 `Mode.Sample`：它采的是每次调用的耗时分布，能直接看到 P99，比 `AverageTime` 更适合"偶发慢"的场景——`avgt` 只给你一个均值，长尾被抹平了。二是 `@Param`：把变量提到参数维度，让 JMH 替你跑组合，而不是手改代码重跑；手改重跑最容易犯的错是忘了重新编译，于是两轮测的是同一份 class。

边界也要说清：JMH 适合量"纯 CPU 的方法"。一旦方法里含 IO、锁等待、线程池调度，它的分数会被环境噪声吃掉——那类问题交给压测和 `-e wall`，别硬套微基准。

JMH 的坑清单，按我踩到的频率排：

| 坑 | 症状 | 修法 |
| --- | --- | --- |
| 死代码消除 | 分数低到不合理（零点几纳秒） | `Blackhole.consume`，或用返回值 |
| 常量折叠 | 循环被折成常数，测的是空调用 | 上界/参数用 `volatile` 字段或 `@Param` |
| warmup 不足 | 第一轮特别慢，后面趋稳 | `@Warmup` 至少 1~2 轮，且看每轮输出 |
| fork 太少 | 同一个 JVM 里的 profile 污染后续 | `@Fork(2)` 起步，看两轮结果是否一致 |
| `@Setup` 里做重活 | 每轮都被计入或触发 GC | `@Setup(Level.Trial)`，别用 `Invocation` 做重活 |
| `@State` 作用域错 | 线程间意外共享/意外隔离 | `Scope.Benchmark` 共享，`Scope.Thread` 每线程一份 |
| 把 JMH 当压测 | 数字漂亮但线上不一样 | JMH 量单点成本，容量靠压测 |
| 只看均值 | 长尾被平均掉 | JMH 输出 `avgt` 时同时看 `max`，或换 `Mode.Sample` |
| 忽略 Error | 拿两个误差重叠的数比大小 | 误差重叠就判"无差异" |
| 环境不控 | 容器/WSL 里 CPU 配额、降频 | 记录机器、核数、是否绑核，别跨机器比 |

## 五、压测：口径比参数重要

JMH 回答"这个方法的成本是多少"，压测回答"这套系统能扛多少"。后者最容易错的地方不是参数，是**你怎么发的请求**：

- **闭环（固定并发）**：N 个线程，发一条、等响应、再发下一条。服务变慢时，单位时间发出的请求数自动变少——压力被服务自己的延迟"调小"了。报出来的吞吐只是压测端那一刻能压出来的量，不是服务上限。
- **开环（固定到达率）**：按目标速率匀速发，不管上一条回没回。服务变慢时请求堆积、超时、报错，延迟真实暴露。

闭环还有一个更隐蔽的偏差：一次慢请求会推迟后续请求的发出，于是那一段本该发生的慢请求根本没被发出来，统计里只剩"服务很快"的部分。这就是 coordinated omission，长尾被系统性低估，而且越慢的系统低估得越多。

![一轮压测的闭环：口径 → 指标 → 单变量 → 回归](assets/juc-20-bench-loop.svg)

指标至少要四类，缺一类就会得出相反结论：

| 类别 | 具体指标 | 为什么要它 |
| --- | --- | --- |
| 吞吐 | 成功请求/秒 | 必须排除失败，否则"快速失败"能把数字堆得很漂亮 |
| 延迟 | P50 / P99 / P999 + 直方图 | 均值会把长尾抹平，而超时和重试都来自长尾 |
| 错误 | 超时、连接拒绝、业务错误分开计 | 三类错误的处置完全不同，混在一起没法定位 |
| 饱和度 | 队列长度、活跃线程、GC 暂停、锁等待 | 解释"为什么到这里就到顶了" |

到顶之后先定位是哪一层饱和，顺序是：线程池（活跃线程是否等于 `maximumPoolSize`、队列是否在涨）→ 下游（连接池等待数、DB 慢查询、RPC 超时率）→ JVM（GC 暂停占比、分配速率）→ 锁（JFR 的 `JavaMonitorEnter` 或 async-profiler 的 `lock` 事件）。前两层先排掉，能省下大量无效的 JVM 调参——很多"调 GC 没用"的结论，其实是因为瓶颈本来就在下游。

回归判定也建议定一个固定口径的门槛：同一台机器、同一份数据、同一施压模型，P99 退化超过 10% 就算不通过，均值不参与判定。均值稳定，但它把"少数请求变慢"和"整体变慢"混成一件事，而线上超时只由前者触发。

一轮压测该记的东西，比参数表重要得多：施压模型（闭环还是开环、并发数或目标速率、压测端几台机器、连接是否复用）、延迟分位数加直方图、错误率分类、服务端代码版本与 JVM 参数、预热段是否丢弃、这一轮改了什么。

最后一条是纪律：**每轮只改一个变量**。两个一起改，事后永远说不清是哪个起了作用，或者两个互相抵消。调优真正的产出也不是某组参数值，而是"知道这套配置在什么条件下会失效"——那就必须知道每个变量的单独作用。

## 六、收束

这三件事的顺序不能颠倒：先能用测试证明"它错了"（放大窗口 + JCStress），再能用基准证明"它快了"（JMH + 压测口径），最后才是调优。跳过第一步直接调参，你会得到一个更快的错误实现；跳过第二步，你手里的"优化效果"就只是一个没有被证伪过的数字。

上一篇讲的是线上已经出事之后怎么读线程栈，这一篇讲的是让它别出事。两篇的共同点其实只有一句：**证据要能复查**——`jstack` 的输出能贴进工单，JCStress 的结果能标上期望，JMH 的分数能带着误差和配置一起报出来。剩下的都是手艺。

---

_JUC 系列 20｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
