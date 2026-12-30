# Arthas JVM 调优实战：从问题定位到参数优化

> 归档自 `drizzlepal-tech-blog` | 标签：Java、JVM、Arthas、调优、诊断、性能

线上服务 CPU 突然飙高、旧版对象迟迟不回收、新部署的类加载失败，这些问题在本地很难复现，只能在生产环境里排查。打开几十 GB 的 GC 日志或堆转储文件又太慢，这时候需要一个能直接附着到运行中 JVM、实时查看线程、内存、类加载情况的工具。**Arthas** 正是 Alibaba 开源的 Java 诊断工具，基于 Attach 机制和增强字节码技术，无需重启应用即可在线诊断。

本文把 Arthas 在 JVM 调优里的使用按「发现问题 → 定位指标 → 分析根因 → 优化验证」的顺序串起来，重点讲 CPU 高、内存占用、类加载三类典型场景的定位方法和参数调优思路。

系列：Java 调优系列 · 第 2 篇

这篇文章回答四个问题：

1. **Arthas 怎么接到运行中的 JVM 上？** 讲 attach 机制、启动方式和常用入口命令。
2. **CPU 高怎么快速定位到具体方法？** 讲 dashboard、thread、perf 命令的组合用法。
3. **内存占用高、GC 频繁怎么分析？** 讲 heap、histogram、lgc、heapdump 命令和常见调优参数。
4. **类加载失败或类冲突怎么排查？** 讲 sc、jad、dump、redefine 命令和类加载器视图。

---

## 一、Arthas 基础：接入与常用命令

### 1.1 接入方式：attach 机制

Arthas 不需要在应用启动时就加 `-javaagent`，它可以在 JVM 运行后「贴上去」。原理是通过 JVM Attach API 向目标进程发送 attach 请求，目标 JVM 加载 arthas-core.jar，在目标进程里启动一个 Arthas 服务端，再通过 telnet 或 WebSocket 与客户端交互。

```bash
# 下载 arthas-boot.jar
curl -O https://arthas.aliyun.com/arthas-boot.jar

# 列出本机可 attach 的 Java 进程
java -jar arthas-boot.jar

# 指定 PID 接入
java -jar arthas-boot.jar <pid>
```

![Arthas 接入原理：attach 机制加载 arthas-core，启动服务端，客户端通过 telnet/WebSocket 交互](assets/arth-00-attach-arch.drawio.svg)

接入后会看到 Arthas 的交互式命令行，常用入口命令如下：

| 命令 | 作用 |
|------|------|
| `dashboard` | 实时监控线程、内存、GC、CPU 概览 |
| `thread` | 查看线程栈，定位 CPU 高或死锁 |
| `jvm` | 查看 JVM 信息、系统属性、命令行参数 |
| `perfcounter` | 查看 JVM 性能计数器 |
| `sc` | 查看已加载类的信息 |
| `jad` | 反编译已加载类的源码 |
| `heapdump` | 导出堆内存快照 |
| `lgc` | 查看 GC 日志 |

### 1.2 关闭与安全

诊断完记得退出，避免 Arthas 服务端长期占用目标 JVM 资源：

```bash
quit
```

生产环境建议限制 Arthas 的网络访问范围，默认只监听本地端口，不要直接暴露到公网。

---

## 二、CPU 高：从概览到具体方法

### 2.1 先看概览：dashboard

CPU 高时，先用 `dashboard` 看整体情况，确认到底是哪个线程在吃 CPU，而不是凭经验猜测：

```bash
dashboard
```

dashboard 的输出会实时刷新，显示线程总数、活跃线程、内存使用、GC 信息和 CPU 占用。如果 CPU 占用持续偏高，下一步用 `thread` 做定位。

### 2.2 定位线程：thread

`thread` 命令可以查看所有线程的状态和 CPU 占用：

```bash
# 查看所有线程
thread

# 查看最耗 CPU 的前 N 个线程
thread -n 5

# 查看阻塞线程（通常是死锁或锁竞争）
thread -b
```

`thread -n 5` 会列出 CPU 占用最高的 5 个线程，每行显示线程名、线程 ID、状态和 CPU 占用率。找到占用最高的线程后，记下它的线程 ID（tid），进一步查看它的堆栈：

```bash
thread <tid>
```

这样可以看到该线程正在执行哪个类的哪个方法，定位到具体代码行。

### 2.3 深入方法：perf

如果 `thread` 只能定位到忙碌线程，但不知道线程在循环做什么，用 `perf` 命令基于 perf_events 做 CPU 剖析：

```bash
perf --duration 100 -e cycles -n 10
```

这会在 100 秒内采集 CPU 周期，列出耗时最长的前 10 个方法。配合 `thread` 的结果，可以精确到「哪个方法在哪个循环里浪费了 CPU」。

![CPU 高定位路径：dashboard → thread → perf 定位到具体方法](assets/arth-01-thread-cpu.drawio.svg)

---

## 三、内存调优：堆、GC 与对象分布

### 3.1 堆内存概览：heap

`heap` 命令查看 JVM 堆内存使用情况，包括 Eden、Survivor、Old、Metaspace 等区域的已用和总容量：

```bash
heap
```

关注几个指标：

- Old 区占用持续上升，可能是内存泄漏或老年代对象过多，需调大老年代或优化对象生命周期。
- Eden 区频繁被填满，分配速度过快，可能是短生命周期对象太多。
- Metaspace 增长不停，可能是类加载泄漏，需检查动态代理、CGLIB 等场景。

### 3.2 对象分布：histogram

`histogram` 统计堆中各类对象的实例数和占用字节，找出占内存最多的类：

```bash
# 查看占内存前 20 的类
histogram --limit 20

# 按某个类名过滤
histogram java.util.HashMap
```

输出包含类名、实例数、占用字节。如果看到大量 `byte[]`、`char[]` 或某个业务对象实例数异常多，就是优化切入点。

### 3.3 GC 日志：lgc

`lgc` 命令查看 GC 日志，包括 Young GC、Full GC 的次数、耗时、前后内存变化：

```bash
lgc
```

关注 Full GC 次数和停顿时间。Full GC 过于频繁通常意味着老年代空间不足或大对象过多，需结合 `heap` 和 `histogram` 分析。

### 3.4 堆转储：heapdump

需要更深入分析时，导出堆快照到文件，再用 MAT（Eclipse Memory Analyzer）打开：

```bash
heapdump /tmp/heapdump.hprof
```

注意：生产环境执行 `heapdump` 会短暂暂停应用，且堆文件可能很大，建议在低峰期执行并确认磁盘空间充足。

### 3.5 常见调优参数

根据上面的诊断结果，调整 JVM 启动参数：

| 场景 | 常见参数 | 说明 |
|------|----------|------|
| 堆内存不够 | `-Xms4g -Xmx4g` | 初始和最大堆，生产环境建议两者相等，避免动态扩容 |
| 老年代过小 | `-XX:MaxMetaspaceSize=256m` | 限制元空间，防止类加载泄漏吃光内存 |
| GC 停顿长 | `-XX:+UseG1GC` | 启用 G1 收集器，适合大堆和低停顿需求 |
| 吞吐量优先 | `-XX:+UseParallelGC` | 并行回收，适合批处理或对停顿不敏感场景 |

调优不是一次性的，改一个参数后要观察一段时间，对比 GC 次数、停顿时间和吞吐量。

![内存调优路径：heap → histogram → lgc → heapdump → 参数调整](assets/arth-02-memory-tuning.drawio.svg)

---

## 四、类加载问题：sc、jad、dump、redefine

### 4.1 查看已加载类：sc

`sc`（Search Class）查看 JVM 已加载的类信息，包括类名、类加载器、代码源：

```bash
# 查看某个类
sc com.example.UserService

# 正则匹配
sc -d com.example.*Service
```

加 `-d` 会显示更详细信息，如类加载器、protected 方法等，有助于排查「同名类被多个类加载器加载」的冲突。

### 4.2 反编译源码：jad

线上找不到源码时，`jad` 可以反编译已加载类，查看实际运行的代码逻辑：

```bash
jad com.example.UserService
```

这对排查「代码和线上不一致」的问题很有用，比如发布时漏传了某个类，或者被旧版 jar 覆盖。

### 4.3 类字节码：dump

把某个类的字节码 dump 到文件，供进一步分析：

```bash
dump com.example.UserService /tmp/UserService.class
```

### 4.4 热替换：redefine（慎用）

`redefine` 可以在不重启的情况下替换某个类的字节码，适合紧急修复线上 Bug。但它有局限：

- 只能修改方法体，不能新增或删除字段和方法。
- 修改后只对新创建的对象生效，已有对象仍用旧逻辑。
- 频繁使用可能影响 JVM 稳定性。

```bash
redefine /tmp/UserService.class com.example.UserService
```

生产环境使用 `redefine` 前，建议先在预发环境验证，并做好回滚计划。

---

## 五、实战案例：一次线上 CPU 高的调优

某服务深夜 CPU 从 30% 升到 90%，响应时间随之变慢。排查步骤如下：

1. 监控告警 CPU 持续高位，发现问题。
2. 用 `java -jar arthas-boot.jar <pid>` 接入生产 JVM。
3. 用 `dashboard` 看概览，几个工作线程 CPU 占用接近 100%，GC 次数正常，排除内存问题。
4. 用 `thread -n 5` 定位线程，发现一个名为 `async-pool-3` 的线程 CPU 最高。
5. 用 `thread <tid>` 看堆栈，线程卡在 `com.example.CacheService.buildCache()` 的一个循环里。
6. 用 `jad com.example.CacheService` 看源码，循环里没有退出条件，缓存构建失败时会无限重试。
7. 修复代码并重新发布，`dashboard` 显示 CPU 回落到正常水平，验证修复效果。

这个案例说明，调优的第一步往往不是改 JVM 参数，而是先用 Arthas 把问题定位到具体代码，再决定是改代码还是改参数。

---

## 六、选型与边界

| 命令 | 擅长什么 | 注意事项 |
|------|----------|----------|
| `dashboard` | 整体概览，快速判断方向 | 实时刷新，适合现场观察 |
| `thread` | 线程定位，死锁和 CPU 高 | `-n` 取前 N 个，`-b` 看阻塞 |
| `perf` | CPU 剖析，定位热点方法 | 需 perf_events 支持，部分容器环境受限 |
| `heap` | 堆内存区域使用情况 | 只看概览，不看具体对象 |
| `histogram` | 对象分布，找大对象 | 输出可能很多，配合 `--limit` |
| `lgc` | GC 日志，看停顿和次数 | 结合 `heap` 判断是否需要调参 |
| `heapdump` | 堆快照，离线深度分析 | 短暂 STW，文件可能很大 |
| `sc` / `jad` / `dump` | 类信息和反编译 | 线上反编译要注意性能开销 |
| `redefine` | 热修复类 | 慎用，有局限性 |

安全提醒：Arthas 附着到生产 JVM 后会带来少量额外开销，诊断完及时 `quit` 退出；`heapdump` 和 `redefine` 在生产环境要谨慎，优先在低峰期执行。

---

## 小结与自检清单

**核心要点：**

- `dashboard` 先看整体，避免凭经验猜测问题在哪。
- CPU 高用 `thread -n` 定位线程，再用 `thread <tid>` 看堆栈，必要时用 `perf` 做 CPU 剖析。
- 内存问题用 `heap` 看区域，`histogram` 找大对象，`lgc` 看 GC 模式，`heapdump` 做离线分析。
- 类加载问题用 `sc` 看类加载器，`jad` 反编译源码，`dump` 看字节码。
- 调优的顺序是「先定位，再优化，最后验证」，改一个参数就观察一段时间。

**自检清单：**

- [ ] 能用 `java -jar arthas-boot.jar` 接入运行中的 Java 进程。
- [ ] 能用 `dashboard` 判断问题是 CPU 高、内存高还是 GC 频繁。
- [ ] 能用 `thread -n` 和 `thread <tid>` 定位 CPU 高的具体方法。
- [ ] 能用 `heap`、`histogram`、`lgc` 组合分析内存和 GC 问题。
- [ ] 能用 `sc`、`jad` 排查类加载冲突或源码不一致问题。

下一篇可以结合 JFR（Java Flight Recorder）和 JMC，讲「生产环境飞行记录器」的使用。
