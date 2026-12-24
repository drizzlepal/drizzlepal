# 垃圾回收器全景与选型：串行、并行、并发、CMS、G1、ZGC

> 归档自 `drizzlepal-tech-blog` | 标签：Java、JVM、GC、垃圾回收、GC收集器

串行、并行、并发描述的是 GC 的工作方式，不是具体的某个收集器。先分清这三个词，再看各收集器属于哪一类。

## 一、三个概念

| 概念 | 含义 | 用户线程 |
|------|------|----------|
| 串行（Serial） | 单个 GC 线程回收 | 暂停（STW） |
| 并行（Parallel） | 多个 GC 线程同时回收 | 暂停（STW） |
| 并发（Concurrent） | GC 线程和用户线程同时运行 | 基本不暂停，只有短暂的 STW |

注意这里和并发编程里的叫法有差异：

GC 里的并行指多个 GC 线程一起干活，但此时用户线程是停着的。

GC 里的并发指 GC 线程和用户线程交替或同时运行。

一个收集器可以同时具备并行和并发：并发阶段内部也可以用多个 GC 线程。

两个核心指标：

吞吐量 = 用户代码运行时间 / (用户代码运行时间 + GC 时间)。

停顿时间（STW）：GC 时用户线程暂停的时间。

![串行 / 并行 / 并发三种工作方式对比](assets/gc-01-serial-parallel-concurrent.drawio.svg)

## 二、按工作方式分类

### 1. 串行：Serial、Serial Old

单线程，回收时 STW。

Serial 用于新生代（复制算法），Serial Old 用于老年代（标记-整理）。

优点：简单，没有线程切换和同步开销，内存占用小。

适用：单核、小堆（几十到一两百 MB）、客户端程序、容器里分配 1 核的小服务。

开启：-XX:+UseSerialGC。

### 2. 并行：Parallel Scavenge、Parallel Old

多线程回收，回收时 STW，以吞吐量优先为目标。

Parallel Scavenge 用于新生代（复制），Parallel Old 用于老年代（标记-整理）。

支持自适应调节策略（-XX:+UseAdaptiveSizePolicy），自动调整新生代大小等参数。

适用：后台批处理、计算型任务，不太在乎单次停顿，追求总吞吐。

开启：-XX:+UseParallelGC，JDK 8 默认就是它。

常用参数：-XX:MaxGCPauseMillis（目标停顿时间）、-XX:GCTimeRatio（吞吐量目标）。

### 3. 并发：CMS、G1、ZGC、Shenandoah

这几个都尽量让 GC 线程和用户线程同时运行，缩短 STW，但程度不同。

#### CMS（Concurrent Mark Sweep）

老年代收集器，标记-清除算法，目标是最短停顿。

四个阶段：初始标记（STW，很短）、并发标记、重新标记（STW）、并发清除。

缺点：产生内存碎片；浮动垃圾；并发阶段占用 CPU；老年代空间不够时会发生 Concurrent Mode Failure，退化为 Serial Old 的 Full GC。

JDK 9 标记为废弃，JDK 14 已移除，新项目不再考虑。

#### G1（Garbage First）

把堆划分为大小相等的多个 Region（1MB 到 32MB），逻辑上保留分代，但物理上不连续。

整体上看是标记-整理，Region 之间是复制算法，不产生碎片。

核心思想：维护每个 Region 的回收价值（回收收益 / 耗时），在用户设定的停顿时间内，优先回收收益最大的 Region，所以叫 Garbage First。

回收类型：Young GC、Mixed GC（回收新生代加部分老年代 Region）、Full GC（兜底，退化为单线程或并行 STW）。

并发标记基于 SATB（原始快照），用写屏障记录引用变化。

JDK 9 起成为默认收集器。

常用参数：-XX:MaxGCPauseMillis（默认 200ms）、-XX:G1HeapRegionSize、-XX:InitiatingHeapOccupancyPercent（默认 45%，触发并发标记）。

适用：大多数服务端应用，堆在几 GB 到几十 GB。

#### ZGC

目标：停顿时间不超过毫秒级（通常 1ms 以内），且不随堆大小增长，支持 TB 级堆。

核心技术：着色指针（在指针里记录对象状态）和读屏障，实现并发的对象转移，标记和转移都是并发的。

JDK 15 正式可用；JDK 21 引入分代 ZGC；JDK 23 起分代模式成为默认；JDK 24 起只保留分代模式。

开启：-XX:+UseZGC。

适用：对延迟敏感、堆很大的场景。代价是吞吐量比 G1 略低，对 CPU 和内存有额外开销。

#### Shenandoah

RedHat 贡献，目标同样是低停顿，停顿时间和堆大小基本无关。

用转发指针（Brooks Pointer）或读屏障，实现并发的对象移动。

在 OpenJDK 中提供，Oracle JDK 不一定包含。开启：-XX:+UseShenandoahGC。

## 三、按分代与否分类

| 范围 | 收集器 |
|------|--------|
| 新生代 | Serial、ParNew、Parallel Scavenge |
| 老年代 | Serial Old、Parallel Old、CMS |
| 整堆（Region 化） | G1、ZGC、Shenandoah |

其中 ParNew 是 Serial 的多线程版本，专门配合 CMS 使用，JDK 9 起随 CMS 废弃，现已不再使用。

![收集器全景：分代 + Region 化，串行 / 并行 / 并发](assets/gc-02-collector-map.drawio.svg)

## 四、总对比

| 收集器 | 方式 | 算法 | 目标 | 适用 |
|--------|------|------|------|------|
| Serial / Serial Old | 串行 | 复制 / 标记-整理 | 简单、低内存占用 | 小堆、单核 |
| Parallel Scavenge / Old | 并行 | 复制 / 标记-整理 | 吞吐量 | 后台计算、批处理 |
| CMS（已移除） | 并发 | 标记-清除 | 低停顿 | 历史项目 |
| G1 | 并行 + 并发 | Region 复制 + 整理 | 停顿可控，兼顾吞吐 | 通用服务端，默认 |
| ZGC | 并发 | 并发整理 | 极低停顿（亚毫秒） | 超大堆、延迟敏感 |
| Shenandoah | 并发 | 并发整理 | 低停顿 | 低延迟场景 |
| Epsilon | 无回收 | - | 不回收，内存用完就崩 | 性能测试、极短生命周期程序 |

![三种回收算法：标记-清除 / 复制 / 标记-整理](assets/gc-03-mark-sweep-compact.drawio.svg)

## 五、几个关键概念

### 1. STW（Stop The World）

GC 需要暂停所有用户线程的阶段，因为要保证引用关系在 GC 期间不被修改。各收集器的差别，主要就是 STW 有多长、多频繁。

### 2. 三色标记与漏标

并发标记时，对象分为白（未访问）、灰（已访问，引用未扫描完）、黑（已访问，引用都扫描完）。并发修改引用会出现漏标（把存活对象当垃圾回收）：

CMS 用增量更新（记录新增的引用）。
G1 用 SATB（记录被删除的引用，按标记开始时的快照为准）。

### 3. 记忆集与卡表

跨代引用（老年代指向新生代）如果每次都扫描整个老年代会很慢，所以用卡表记录哪些内存块有跨代引用，Young GC 时只扫描这部分。

### 4. 屏障

写屏障（G1、CMS 用于维护引用变化）和读屏障（ZGC、Shenandoah 用于并发转移对象时重定向引用）都会带来额外开销，也是低延迟收集器吞吐量略低的原因。

## 六、选型建议

| 场景 | 建议 |
|------|------|
| 小堆（< 100MB）、单核、命令行小工具 | Serial |
| 批处理、离线计算，追求吞吐 | Parallel |
| 一般 Web 服务，堆几 GB 到几十 GB | G1（默认，优先考虑） |
| 对延迟敏感（金融交易、实时推荐），堆很大 | ZGC |
| 想要低停顿，使用的是 OpenJDK | Shenandoah 或 ZGC |
| 性能基准测试、验证 GC 影响 | Epsilon |

K8s 容器里要注意：内存和 CPU 限制会影响 JVM 对 GC 的自动选择。JVM 检测到少于 2 个 CPU 或小于约 1792MB 内存时，会判定为"非服务器级机器"，自动选 Serial 而不是 G1，可以用 -XX:+UseG1GC 显式指定。

## 七、常用参数

-XX:+UseSerialGC / -XX:+UseParallelGC / -XX:+UseG1GC / -XX:+UseZGC

-Xms / -Xmx                      # 堆初始和最大，生产建议设为相同，避免动态伸缩
-XX:MaxGCPauseMillis=200         # 期望的最大停顿
-Xlog:gc*:file=gc.log            # JDK 9+ 统一日志（JDK 8 用 -XX:+PrintGCDetails）
-XX:+HeapDumpOnOutOfMemoryError  # OOM 时 dump 堆

## 八、一句话总结

串行是单个 GC 线程、回收时 STW（Serial）；并行是多个 GC 线程但仍 STW，追求吞吐量（Parallel Scavenge/Old，JDK 8 默认）；并发是 GC 线程与用户线程同时运行以缩短停顿（CMS 已移除，G1 是 JDK 9 之后的默认，ZGC 和 Shenandoah 能做到毫秒级停顿）。选型上，小堆用 Serial，吞吐优先用 Parallel，通用场景用 G1，极致低延迟用 ZGC。
