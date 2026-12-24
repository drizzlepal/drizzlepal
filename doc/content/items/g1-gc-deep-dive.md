# G1 收集器深度解析：Region 模型、Mixed GC 与停顿可控

> 归档自 `drizzlepal-tech-blog` | 标签：Java、JVM、G1、GC、垃圾回收

G1 对每个 Region 的回收，做法是"复制"（也叫 Evacuation，转移）：把要回收的 Region 里的存活对象复制到空闲 Region，原 Region 整个清空归还。从整个堆看，因为存活对象被复制后紧凑排列，效果等同于"标记-整理"，所以说 G1 整体是标记-整理，局部（Region 之间）是复制。

## 一、先认识 Region

堆被切成大小相等的 Region（1MB 到 32MB，必须是 2 的幂，默认让堆约有 2048 个 Region），逻辑上仍有分代，物理上不连续：

| Region 类型 | 说明 |
|------|------|
| Eden | 新对象分配的地方 |
| Survivor | Young GC 后存活的对象 |
| Old | 晋升到老年代的对象 |
| Humongous | 存放大对象（大小 ≥ Region 一半），大对象可占用多个连续 Region |
| Free | 空闲，等待被使用 |

角色是动态的，一个 Region 这次是 Eden，回收后可能变成 Old。

![G1 堆划分为大小相等的 Region，逻辑分代、物理不连续](assets/g1-01-region-model.drawio.svg)

## 二、不同回收阶段怎么处理

![G1 四个回收阶段：Young GC → 并发标记 → Mixed GC → Full GC（兜底）](assets/g1-02-recovery-stages.drawio.svg)

### 1. Young GC：复制算法（STW，多线程并行）

回收集合（CSet）是所有 Eden 和 Survivor Region。把存活对象复制到新的 Survivor Region；年龄达到阈值的，复制到 Old Region。复制完，原来的 Eden 和 Survivor Region 整个释放，没有碎片。

### 2. 并发标记周期：标记（三色标记 + SATB）

当堆占用达到 InitiatingHeapOccupancyPercent（默认 45%）时启动，目的是算出每个 Region 里有多少存活对象，找出垃圾多的老年代 Region：

初始标记（STW，搭在一次 Young GC 上，很短）：标记 GC Roots 直接可达的对象。
根区域扫描（并发）：扫描 Survivor Region 指向老年代的引用。
并发标记（并发）：遍历整个对象图，用 SATB 避免漏标。
最终标记（STW）：处理 SATB 缓冲区里的残余记录。
清理（STW 加并发）：统计每个 Region 的存活字节数，直接回收完全没有存活对象的 Region，并按"回收收益"给其余 Region 排序。

注意：这一步只标记，基本不回收，只有"全空"的 Region 被立刻释放。

### 3. Mixed GC：复制算法（STW，并行）

回收集合 = 所有年轻代 Region + 挑选出来的一部分老年代 Region。

挑选依据：每个老年代 Region 的回收价值（能释放多少空间 / 复制要花多久），在 MaxGCPauseMillis（默认 200ms）的预算内，优先选垃圾最多、最划算的，这就是 Garbage First 名字的由来。

同样用复制：存活对象搬到空闲 Region，原 Region 整个清空。一轮并发标记后，通常会连续执行多次 Mixed GC（G1MixedGCCountTarget 默认 8），每次清一部分，直到可回收空间低于 G1HeapWastePercent（默认 5%）才停止。存活率太高的老年代 Region 会被跳过（G1MixedGCLiveThresholdPercent，默认 85%），因为复制它们收益太小。

### 4. Humongous Region：不复制

大对象搬运代价太高，G1 不移动它们。回收时机：并发标记清理阶段发现无人引用就回收；JDK 8u40 起还支持在 Young GC 里"急切回收"没有被引用的大对象。大对象太多会造成碎片和频繁的并发周期，要避免。

### 5. Full GC：兜底（STW）

并发回收赶不上分配速度，或者找不到足够的空闲 Region 来复制（转移失败，Evacuation Failure）时触发。算法是标记-整理，JDK 8 是单线程，JDK 10 起改为并行，代价很高，出现要重点排查。

## 三、为什么能只回收部分 Region：RSet

![回收部分 Region 时只需扫描它的 RSet，不必扫描整个堆](assets/g1-03-rset.drawio.svg)

只回收几个 Region 时，怎么知道别的 Region 有没有引用它们里面的对象？总不能扫整个堆。

每个 Region 有一个记忆集（RSet），记录"谁指向了我"，也就是其他 Region 指向本 Region 的引用位置。靠写屏障在引用被修改时维护 RSet，底层用卡表记录。回收某些 Region 时，只需把它们的 RSet 当作额外的 GC Roots，不必扫描整个堆。

代价：RSet 占用内存（通常是堆的 5% 到 20%），写屏障也带来额外开销。

## 四、整体对比

| 阶段 | 回收范围 | 算法 | 是否 STW |
|------|----------|------|----------|
| Young GC | Eden + Survivor | 复制 | 是（并行） |
| 并发标记 | 整个堆（只标记） | 三色标记 + SATB | 大部分并发，初始和最终标记 STW |
| Mixed GC | 年轻代 + 部分老年代 Region | 复制 | 是（并行） |
| Full GC（兜底） | 整个堆 | 标记-整理 | 是 |

## 五、为什么选"复制"

![G1 复制无碎片 vs CMS 标记-清除越用越碎](assets/g1-04-why-copy.drawio.svg)

复制天然消除碎片，存活对象紧凑排列在新 Region 里。

复制成本与存活对象数量成正比，和垃圾多少无关，所以优先选垃圾多（存活少）的 Region，复制得少，收益大。

以 Region 为单位，每次只处理一小块，停顿时间可控，这正是 G1 能设置停顿目标的根本原因。

对比 CMS 的"标记-清除"：清除不整理，会越用越碎，最终要靠 Full GC 收拾。

## 六、一句话总结

G1 以 Region 为单位回收：Young GC 和 Mixed GC 都是复制算法，把回收集合里的存活对象复制到空闲 Region 后整块释放，所以没有碎片；老年代靠并发标记（三色标记加 SATB）算出各 Region 的垃圾量，再在停顿目标内优先回收收益最大的；大对象存在 Humongous Region 里不被复制；兜底的 Full GC 才是标记-整理；RSet 让它只回收部分 Region 时不必扫描整个堆。
