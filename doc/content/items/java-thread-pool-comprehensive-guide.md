# Java 线程池全解：核心参数、工作机制、常见问题与场景化实践

> 归档自 `drizzlepal-tech-blog` | 标签：Java、并发、线程池、ThreadPoolExecutor、JUC

---

线程池是 Java 并发编程中最常用也最容易踩坑的组件之一。创建线程有开销、无限制创建会耗尽系统资源、任务积压会导致 OOM、线程池未关闭会导致进程无法退出。这些问题大多源于对线程池工作机制理解不足。**线程池不是简单的「线程集合」，它是一套任务缓冲、线程复用、拒绝保护和生命周期管理的组合机制。**

系列：Java 并发（JUC）系列 · 第 7 篇

这篇文章回答六个问题：

1. **为什么需要线程池？** 从线程创建开销、资源管控和复用角度讲起。
2. **ThreadPoolExecutor 的七大核心参数各控制什么？** corePoolSize、maximumPoolSize、keepAliveTime、工作队列、线程工厂、拒绝策略。
3. **任务提交后经历了什么？** execute() 的执行流程与线程复用逻辑。
4. **四种内置线程池各有什么坑？** FixedThreadPool、CachedThreadPool、SingleThreadExecutor、ScheduledThreadPool 的边界与风险。
5. **线程池如何配置与排查问题？** CPU 密集 / IO 密集的配置方法、常见问题定位思路。
6. **常见场景怎么选？** execute vs submit、优先级任务、异常处理、定时任务、关闭线程池。

> 阅读建议：前三章建立机制直觉，第四、五章是配置与排查重点，第六章是场景实践，第七章可作问答速查。文中 6 张图都可以直接用来复习。

---

## 一、为什么需要线程池

操作系统为每个线程分配栈空间，JVM 创建和销毁线程涉及内核态切换、虚拟机栈分配、线程注册等操作，开销不小。如果每个任务都新建一个线程，高并发场景下会出现：

- **创建开销大**：线程启动比任务执行还慢，响应延迟增加。
- **资源无节制**：线程数不受限，轻易耗尽内存或触发操作系统线程数上限。
- **缺乏复用**：任务执行完后线程销毁，下一个任务还要重新创建。

线程池通过「预先创建一定数量的线程、任务到达后复用已有线程、任务执行完线程不销毁」来解决这些问题。它把线程当作可复用的资源来管理，同时对并发度和任务缓冲做上限保护。

线程池的核心抽象是 `Executor` 接口，其实现类 `ThreadPoolExecutor` 是 JDK 内置线程池的基石，四种内置线程池（`Executors` 工厂方法创建的）最终都通过 `ThreadPoolExecutor` 或其子类 `ScheduledThreadPoolExecutor` 实现。

![线程池整体架构：Executor 接口与 ThreadPoolExecutor 内部结构](assets/jtp-01-thread-pool-architecture.drawio.svg)

---

## 二、ThreadPoolExecutor 的七大核心参数

创建线程池最常用的构造方法包含七个参数，它们共同决定「多少线程工作、任务排在哪、超时不做什么、满了拒绝谁」：

```java
public ThreadPoolExecutor(
    int corePoolSize,
    int maximumPoolSize,
    long keepAliveTime,
    TimeUnit unit,
    BlockingQueue<Runnable> workQueue,
    ThreadFactory threadFactory,
    RejectedExecutionHandler handler
)
```

| 参数 | 含义 |
|------|------|
| **corePoolSize** | 核心线程数。即使线程空闲，只要小于此值且池未关闭，线程会一直保留（除非 `allowCoreThreadTimeOut` 设为 true）。 |
| **maximumPoolSize** | 线程池允许的最大线程数，包括核心线程和非核心线程。 |
| **keepAliveTime** | 非核心线程空闲存活时间；超过此时间且线程数大于 corePoolSize，线程会被回收。 |
| **unit** | keepAliveTime 的时间单位。 |
| **workQueue** | 任务缓冲队列，新任务在核心线程都忙时先进入队列排队。 |
| **threadFactory** | 创建线程的工厂，可用于设置线程名称、是否守护线程、异常处理器等。 |
| **handler** | 任务无法执行时的拒绝策略，线程池和工作队列都满了时触发。 |

### 2.1 任务提交的执行流程

任务通过 `execute(Runnable)` 提交时，ThreadPoolExecutor 按如下顺序处理：

1. 如果当前运行线程数小于 **corePoolSize**，直接创建核心线程执行任务。
2. 否则，尝试将任务加入 **workQueue** 排队。
3. 如果队列已满，且当前线程数小于 **maximumPoolSize**，创建非核心线程执行任务。
4. 如果线程数已达 maximumPoolSize 且队列也满，触发 **handler** 拒绝策略。

这个流程决定了「先用核心线程、再排队、再扩容到最大线程，最后拒绝」的优先级，也是配置线程池时必须记住的先后顺序。

![任务提交与执行流程：execute() 方法的四步判断逻辑](assets/jtp-02-task-execution-flow.drawio.svg)

### 2.2 工作线程的生命周期

线程池内部用 `Worker` 封装线程。`Worker` 首先执行首个任务，然后循环从工作队列中取任务执行，直到队列取不到任务且满足回收条件，线程才退出。非核心线程空闲超过 keepAliveTime 就会被回收；核心线程默认不回收，除非开启 `allowCoreThreadTimeOut(true)`。

![线程池内工作线程 Worker 的生命周期与任务获取循环](assets/jtp-03-worker-lifecycle.drawio.svg)

---

## 三、四种内置线程池及各自的坑

JDK `Executors` 工具类提供四种常用线程池，但生产环境中不建议直接使用 `Executors` 创建，原因如下：

| 线程池 | 核心线程 | 最大线程 | 工作队列 | 主要风险 |
|--------|---------|---------|---------|---------|
| **FixedThreadPool** | nThreads | nThreads | `LinkedBlockingQueue`（无界） | 任务积压无上限，可能导致 OOM |
| **CachedThreadPool** | 0 | `Integer.MAX_VALUE` | `SynchronousQueue` | 线程数无上限，高并发下可能创建过多线程 |
| **SingleThreadExecutor** | 1 | 1 | `LinkedBlockingQueue`（无界） | 单线程串行，任务积压同样可能 OOM |
| **ScheduledThreadPool** | corePoolSize | `Integer.MAX_VALUE` | `DelayedWorkQueue` | 定时任务积压无界，且最大线程无上限 |

共同的隐患是：**无界队列 + 无上限线程数**。`LinkedBlockingQueue` 默认容量为 `Integer.MAX_VALUE`，任务来得快、处理得慢时，队列会不断增长直到内存耗尽；`CachedThreadPool` 和 `ScheduledThreadPoolExecutor` 的最大线程数都是 `Integer.MAX_VALUE`，极端情况下也可能创建过多线程。

生产环境推荐直接使用 `ThreadPoolExecutor` 构造方法，显式指定有界队列、有上限的最大线程数和合适的拒绝策略。

![四种内置线程池的参数与风险对比](assets/jtp-04-builtin-pools-risks.drawio.svg)

---

## 四、如何正确配置线程池参数

没有放之四海而皆准的线程池大小，需要根据任务特性和系统资源决定。

### 4.1 按任务类型估算

- **CPU 密集型任务**（计算、加密、解压）：线程数建议设为 CPU 核心数或核心数 + 1。线程过多只会增加上下文切换开销，不提升吞吐量。
- **IO 密集型任务**（数据库查询、HTTP 接口调用、文件读写）：线程大量时间处于等待状态，可适当增大线程数。常用经验公式：

  ```
  线程数 = CPU 核心数 × (1 + 平均等待时间 / 平均计算时间)
  ```

  等待时间占比越高，线程数可设得越大，但仍应结合下游系统承受能力（数据库连接数、下游接口并发限制）一起考虑。

![线程数配置：CPU 密集与 IO 密集的不同决策路径](assets/jtp-05-sizing-guide.drawio.svg)

### 4.2 队列与拒绝策略的搭配

- 任务处理时间短、对响应延迟敏感：可用有界队列 + `CallerRunsPolicy`（调用者线程直接执行任务，起到天然限流）。
- 任务处理时间长、可容忍排队：用有界队列 + `AbortPolicy`（抛出 `RejectedExecutionException`，由业务层决定重试或降级）。
- 任务不重要、丢弃也可接受：用 `DiscardPolicy`（静默丢弃）或 `DiscardOldestPolicy`（丢弃队列最早的任务）。

拒绝策略不是兜底方案，而是保护线程池不被压垮的最后一道防线。出现频繁拒绝时，应优先调大队列或线程数，或优化任务处理速度，而不是单纯换拒绝策略。

---

## 五、线程池常见问题与排查思路

| 现象 | 可能原因 | 排查方向 |
|------|---------|---------|
| 任务迟迟不执行，响应变慢 | 工作队列积压，所有线程都在处理旧任务 | 查看 `getQueue().size()`、`getActiveCount()`、`getCompletedTaskCount()` |
| 进程无法退出 | 线程池未调用 `shutdown()`/`shutdownNow()`，非守护线程阻止 JVM 退出 | 检查应用退出流程是否关闭线程池 |
| 频繁抛出 `RejectedExecutionException` | 线程数达上限且队列已满 | 查看 `getLargestPoolSize()`、拒绝策略日志，评估是否需要扩容 |
| 内存占用异常高 | 无界队列积压大量任务对象 | 检查工作队列类型是否为 `LinkedBlockingQueue` 默认无界 |
| 任务异常后线程意外终止 | `execute()` 提交的任务抛出未捕获异常，该工作线程终止，线程池按需补建新线程；异常只交给 `UncaughtExceptionHandler`，默认打印到 stderr，容易看不到 | 使用 `submit()` 获取 `Future` 并调用 `get()`，或给线程工厂设置 `UncaughtExceptionHandler` |

获取线程池运行状态的常用方法：

```java
threadPoolExecutor.getPoolSize();            // 当前线程数
threadPoolExecutor.getActiveCount();         // 正在执行任务的线程数
threadPoolExecutor.getQueue().size();        // 队列中等待执行的任务数
threadPoolExecutor.getCompletedTaskCount();  // 已完成任务数
threadPoolExecutor.getLargestPoolSize();     // 历史峰值线程数
```

建议将这些指标暴露给监控系统，并在任务积压、拒绝次数超过阈值时报警。

![线程池常见问题的排查链路：现象、指标与原因](assets/jtp-06-troubleshooting.drawio.svg)

---

## 六、常见场景化实践

### 6.1 execute() vs submit()

- `execute(Runnable)`：无返回值，任务抛出异常会交给线程的 `UncaughtExceptionHandler` 处理（默认打印到控制台，看起来像被吞掉）。
- `submit(Callable/Runnable)`：返回 `Future`，可通过 `future.get()` 获取结果或捕获任务抛出的异常（`ExecutionException` 包裹原始异常）。

需要关心任务执行结果或异常时，优先用 `submit()`；只需异步执行、不关心返回值时用 `execute()`。

### 6.2 任务优先级

`ThreadPoolExecutor` 的工作队列是 `BlockingQueue`，默认按先进先出（FIFO）执行。如需优先级，可将工作队列换成 `PriorityBlockingQueue`，并让任务实现 `Comparable` 按优先级排序。注意两点：优先级队列不保证同优先级任务的严格顺序；`PriorityBlockingQueue` 按需扩容、容量无上限，积压风险与无界队列相同，需要监控队列大小。

### 6.3 定时与周期任务

用 `ScheduledThreadPoolExecutor`：

```java
ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

// 延迟 5 秒执行一次
scheduler.schedule(() -> { /* ... */ }, 5, TimeUnit.SECONDS);

// 每 10 秒执行一次（固定延迟：上一次结束后再计时）
scheduler.scheduleWithFixedDelay(() -> { /* ... */ }, 0, 10, TimeUnit.SECONDS);

// 每 10 秒执行一次（固定频率：无论上一次是否结束）
scheduler.scheduleAtFixedRate(() -> { /* ... */ }, 0, 10, TimeUnit.SECONDS);
```

`scheduleWithFixedDelay` 适合任务执行时间不固定、不希望任务重叠的场景；`scheduleAtFixedRate` 适合对执行时点要求严格的场景，若任务耗时超过周期，下一次执行会紧接上一次结束开始，不会并发，但整体会越拖越晚。示例用 `Executors` 创建便于演示，生产环境同样建议直接构造 `ScheduledThreadPoolExecutor` 并明确参数。

### 6.4 关闭线程池

- `shutdown()`：停止接收新任务，但已提交的任务会执行完毕；适合优雅下线。
- `shutdownNow()`：通过 `Thread.interrupt()` 尝试停止正在执行的任务，并返回未执行的任务列表；适合快速退出。
- 两者调用后只是「发起关闭」，要用 `awaitTermination(timeout)` 等待真正结束，`isTerminated()` 为 true 才表示所有任务都处理完且线程池已完全停止。

在 Spring Boot 等框架中，应将线程池交给容器管理，并在应用关闭时调用 `shutdown()`，避免非守护线程阻止进程退出。

---

## 七、常见问题与场景化问答

### Q1：任务为什么不先扩满线程再排队？

**问题/场景**：队列没满时线程数停在 corePoolSize，明明机器还有余量。

**分析**：execute() 的顺序是固定的：核心线程 → 队列 → 非核心线程 → 拒绝。队列能装下新任务时，线程数不会增长。这是刻意设计：线程创建有成本，复用比新建划算，队列先兜住短时抖动，持续过载才扩容。

**解决思路**：需要「先扩线程再排队」的效果时，把队列换成 `SynchronousQueue`（不排队，直接触发扩容或拒绝），或直接调大 corePoolSize。

### Q2：无界队列的风险到底是什么？

**问题/场景**：`Executors.newFixedThreadPool(n)` 用起来很省心，为什么大家都说不要用？

**分析**：它的工作队列是 `LinkedBlockingQueue`，默认容量 `Integer.MAX_VALUE`，等于没有上限。任务生产快于消费时队列无限增长，最终 OOM；而且队列永远不满，maximumPoolSize 和拒绝策略永远不会触发，这两个参数形同虚设。

**解决思路**：手动 `new ThreadPoolExecutor`，给有界队列（容量结合可接受的排队延迟估算）和明确的拒绝策略。

### Q3：任务里抛了异常，线程和线程池会怎样？

**问题/场景**：`execute()` 提交的任务抛出 RuntimeException，线程池里的线程会少一个吗？

**分析**：该工作线程会终止，线程池按需补建新线程，池本身继续工作。异常交给线程的 `UncaughtExceptionHandler`，默认只打印到 stderr。`submit()` 的异常被装进 `Future`，不调用 `get()` 就永远看不到。

**解决思路**：`execute()` 路径给线程工厂设置 `UncaughtExceptionHandler` 收集异常；需要结果与异常的路径用 `submit()` 并处理 `Future`；关键任务在内部 try-catch 收口。

### Q4：shutdown 和 shutdownNow 怎么配合？

**问题/场景**：应用下线时希望任务尽量跑完，又不能无限等。

**分析**：`shutdown()` 不再接收新任务，已提交的跑完；`shutdownNow()` 中断正在执行的任务并返回未执行的任务清单。两个方法都不等待完成，返回后要用 `awaitTermination(timeout)` 等待真正结束。

**解决思路**：先 `shutdown()`，`awaitTermination()` 等一段，超时再 `shutdownNow()`，最后再 `awaitTermination()` 收尾。任务内对阻塞调用响应中断，`shutdownNow()` 才真的快。

### Q5：CallerRunsPolicy 什么时候合适，什么时候有害？

**问题/场景**：拒绝策略选了 `CallerRunsPolicy`，图个「不丢任务」。

**分析**：它让提交任务的线程自己执行任务，天然形成反压：上游变慢，提交速率随之下降。副作用是该线程在任务执行完之前被占住；在 Web 容器里它可能是 Tomcat 工作线程，一个慢任务就占住一个容器线程。

**解决思路**：后台批处理、可接受提交方变慢的场景用它；在线接口慎用，更常见的选择是有界队列 + 抛异常拒绝，由业务层落库重试、发 MQ 或告警降级。

### Q6：核心线程能回收吗？

**问题/场景**：负载低谷时希望线程数也能缩回去。

**分析**：默认核心线程空闲不回收。开启 `allowCoreThreadTimeOut(true)` 后，核心线程同样按 keepAliveTime 回收，下次任务到来再新建，付出创建开销和冷启动延迟。

**解决思路**：低峰明显、线程占用可观时开启；延迟敏感的服务保持默认，并用 `prestartAllCoreThreads()` 在启动时预热，摊平冷启动成本。

### Q7：怎么知道线程池配置合不合理？

**问题/场景**：上线前拍了个核心线程数，心里没底。

**分析**：配置由任务类型（CPU 密集还是 IO 密集）和下游承受能力共同决定，拍脑袋不可靠。运行期指标才是最终裁判：活跃线程数长期贴着最大值、队列常年高水位，说明容量不足；活跃数长期低于核心数，说明配置过大。

**解决思路**：按第四章的公式起步，压测校准，运行期把 `getActiveCount()`、`getQueue().size()`、拒绝次数等指标接入监控，根据告警持续调整。

---

## 八、小结与自检清单

1. **线程池核心参数**按「先核心线程、再排队、再扩容、最后拒绝」的顺序生效，配置时要明确每个参数的边界。
2. **不要直接用 `Executors` 工厂方法**创建线程池，无界队列和无上限线程数是生产环境的隐患；直接用 `ThreadPoolExecutor` 并指定有界队列。
3. **线程数与任务类型匹配**：CPU 密集型取核心数，IO 密集型可按等待/计算比例适当增大，并结合下游系统承受能力。
4. **拒绝策略是保护机制**，出现拒绝时应先分析积压原因，而非单纯调整策略。
5. 应用退出前调用线程池的 `shutdown()`，确保非守护线程不阻止 JVM 退出。

自检清单：

- [ ] 线程池使用了有界队列，最大线程数有上限。
- [ ] 核心线程数、最大线程数、keepAliveTime 与任务类型匹配。
- [ ] 任务异常可通过 `submit()` + `Future.get()` 或 `UncaughtExceptionHandler` 感知。
- [ ] 应用关闭流程中调用了线程池的 `shutdown()`。
- [ ] 线程池核心指标（活跃线程数、队列大小、已完成任务数、拒绝次数）已纳入监控。

---

## 附录：参考资料与工具箱

| 类别 | 推荐资源 |
|------|---------|
| **官方文档** | [ThreadPoolExecutor](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ThreadPoolExecutor.html) / [Executor](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/Executor.html) |
| **源码** | OpenJDK `ThreadPoolExecutor`、`Worker`、`ScheduledThreadPoolExecutor`、`Executors` |
| **书籍** | 《Java 并发编程实战》（Brian Goetz 等） |
| **监控与排查** | `jstack`（查看线程状态）、`jconsole` / `jvisualvm`（线程池指标）、Arthas `thread` 命令 |

---

*文档版本：v1.0 | 维护者：DrizzlePal 技术组 | 系列：Java 并发（JUC）系列 · 第 7 篇*
