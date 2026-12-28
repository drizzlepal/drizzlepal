# Java 异步编排全解：CompletableFuture 的组合、线程模型与场景实战

> 归档自 `drizzlepal-tech-blog` | 标签：Java、并发、CompletableFuture、异步编排、线程池

---

把多个串行的远程调用改成并行调度再汇聚结果，是后端接口提速最直接的手段，CompletableFuture 就是 JUC 里承担这件事的工具。它真正的难点不在 API 数量，而集中在两处：线程模型不清楚，不知道任务与回调在哪个线程执行、默认线程池被阻塞任务拖垮；异常处理不完整，异常被静默吞掉或一个失败拖垮整批任务。

系列：Java 并发（JUC）系列 · 第 8 篇

这篇是《Java 线程池全解》的续篇：线程池回答「任务由谁执行」，这篇文章回答「任务之间怎么组织」。

这篇文章回答六个问题：

1. **Future 接口差在哪？** 阻塞取结果、无法组合、异常处理粗糙。
2. **CompletableFuture 的 API 怎么分类记忆？** 创建、转换、组合、汇聚、异常、超时六类。
3. **任务和回调到底在哪个线程执行？** 默认线程池 ForkJoinPool.commonPool 的风险与正确姿势。
4. **异常如何沿编排链传播？** exceptionally、handle、whenComplete 三个拦截点的分工。
5. **超时与降级怎么写？** orTimeout、completeOnTimeout，以及超时之后任务还在跑的真相。
6. **典型场景怎么落地？** 并行聚合、依赖瀑布、最快响应、批量限流，以及虚拟线程时代的取舍。

> 阅读建议：第一、二章解决「怎么组织任务」，三到五章是线程模型与异常两个高危区，第六章按场景套用，第七章是问答速查。文中 6 张图可以直接用来复习。

---

## 一、从 Future 到 CompletableFuture

### 1.1 Future 的三个局限

`ExecutorService.submit()` 返回 Future，它能把任务交给线程池并在未来某个时刻拿到结果，但只到此为止：

| 需求 | Future 的表现 |
|------|--------------|
| 拿结果 | 只能 `get()` 阻塞等待，或 `isDone()` 轮询，调用线程在等待期间做不了别的事 |
| 任务组合 | 「A 完成后接 B」「A 与 B 合并成 C」都没有对应方法，只能自己写等待逻辑 |
| 异常 | 任务抛出的异常被装进 Future，只有 `get()` 时才以 `ExecutionException` 抛出，忘了 `get()` 就永远看不到 |

三个局限指向同一件事：Future 是「结果的占位符」，不是「任务的编排器」。CompletableFuture 在 Future 之上补了回调、组合、异常与超时，编排能力才齐。

### 1.2 串行与并行的差距

三个接口调用，分别耗时 200ms、300ms、500ms。串行执行时总耗时是三段相加的 1000ms；用 CompletableFuture 并行发起，耗时接近最慢的一路，约 500ms。

![串行调用与并行编排的耗时对比](assets/cfa-01-serial-vs-parallel.drawio.svg)

提速的前提是三个调用互不依赖。如果 C 需要 A 的返回值，并行就不成立，这时要用 6.2 节的依赖瀑布写法。

---

## 二、核心 API：按依赖关系分类记忆

CompletableFuture 的方法有几十个，按「任务之间是什么关系」分六类就够了。

### 2.1 创建与单阶段转换

```java
// 创建：带返回值的任务用 supplyAsync，无返回值用 runAsync
CompletableFuture<Item> itemCf = CompletableFuture.supplyAsync(() -> itemClient.get(id), bizPool);

// 转换与消费：thenApply 同步映射，thenAccept 只消费，thenRun 不关心结果
CompletableFuture<String> nameCf = itemCf.thenApply(item -> item.getName());
CompletableFuture<Void> logCf = itemCf.thenAccept(item -> log.debug("{}", item));
```

### 2.2 组合：thenApply 与 thenCompose

回调本身要返回一个新的异步任务时，用 thenApply 会得到嵌套的结果：

```java
// thenApply：同步转换，回调返回「值」
CompletableFuture<String> name1 = idCf.thenApply(id -> queryName(id));        // CF<String>

// 回调返回「新的异步任务」时用 thenCompose 拍平
CompletableFuture<String> name2 = idCf.thenCompose(
        id -> CompletableFuture.supplyAsync(() -> queryName(id), bizPool));   // 还是 CF<String>
```

区分口诀：回调返回值用 thenApply，回调返回新的异步任务用 thenCompose。看到 `CompletableFuture<CompletableFuture<T>>` 这样的嵌套泛型，就该换成 thenCompose。

### 2.3 合并与汇聚

- `thenCombine`：两个独立的 future 各出一个值，合成一个结果。
- `allOf`：等全部完成，返回 `CompletableFuture<Void>`，结果要回到各个成员 future 上取。
- `anyOf`：任一完成即完成，适合多数据源取最快。

```java
CompletableFuture<StockView> viewCf =
        priceCf.thenCombine(stockCf, (price, stock) -> render(price, stock));

CompletableFuture<Void> all = CompletableFuture.allOf(infoCf, priceCf, stockCf);
```

### 2.4 一张分类图

![CompletableFuture 核心 API 按依赖关系分类](assets/cfa-02-api-taxonomy.drawio.svg)

---

## 三、线程模型：任务和回调在哪个线程执行

### 3.1 默认线程池：ForkJoinPool.commonPool

`supplyAsync(task)` 不传第二个参数时，任务进入 `ForkJoinPool.commonPool()`。它是整个 JVM 共享的一个池，并行度默认是 CPU 核心数减一（单核 JVM 会退化为每个任务新起一个线程），设计目标是跑 CPU 密集的分治任务，`parallelStream` 底层用的也是它。

把远程调用、数据库查询这类阻塞任务扔进 commonPool，会出现两个问题：

1. 阻塞任务占住 worker。池的并行度本来就低，几个慢调用就能把它占满。
2. commonPool 全局共享。它被占满后，应用里所有 parallelStream 和未指定线程池的异步任务一起排队，故障面从「这个接口慢」扩大到「整个进程都在抖」。

生产代码的规则很简单：IO 任务显式传业务线程池（参数怎么定见上一篇线程池文章），让 commonPool 留给真正的 CPU 密集计算。

### 3.2 回调在哪个线程执行

非 Async 后缀的回调（thenApply、thenAccept 等）不提交线程池，执行线程取决于注册时机：

![异步任务的执行线程与回调线程规则](assets/cfa-03-thread-model.drawio.svg)

这个规则带来的典型现象：偶尔有日志显示 thenApply 里的代码跑在 Tomcat 工作线程上，因为注册回调时上游刚好已经完成。要固定回调的执行线程，用 `thenApplyAsync(fn, executor)`。

### 3.3 阻塞调用不要写在回调里

在回调里直接写阻塞调用（同步 HTTP 客户端、JDBC 查询），执行线程就是回调所在线程：要么是 commonPool 的 worker，要么是 Tomcat 线程，前者拖垮全局池，后者占用容器工作线程。回调里需要 IO 时，把这一步改成 `supplyAsync(task, bizPool)` 再用 thenCompose 接回来，而不是在回调里同步等待。

---

## 四、异常传播与拦截

### 4.1 异常怎么走

某个阶段抛出异常后，该阶段以异常完成，后续不处理异常的普通回调（thenApply、thenAccept、thenRun）全部跳过，异常一路传到终点：`get()` 抛 `ExecutionException`（受检异常），`join()` 抛 `CompletionException`（运行时异常），两者的 cause 都是原始异常。

![异常沿编排链传播与三个拦截点](assets/cfa-04-exception-propagation.drawio.svg)

### 4.2 三个拦截点

| 方法 | 触发条件 | 能否改写结果 |
|------|---------|------------|
| `exceptionally(e → 兜底)` | 仅异常时执行 | 异常时给兜底值，正常时透传 |
| `handle((v, e) → r)` | 正常与异常都执行 | 都能改写 |
| `whenComplete((v, e) → …)` | 正常与异常都执行 | 只观察、不改结果，适合打日志 |

### 4.3 allOf 的异常：保住部分结果

allOf 的语义是「等全部完成，任何一个成员异常完成，整体就异常完成」。整批任务里一个失败，对整体 `join()` 只能看到那个异常，其余成功任务的结果也拿不到了。要保住部分结果，先给每个成员包一层 handle 再进 allOf：

```java
record Result<T>(T value, Throwable error) {
    static <T> Result<T> of(CompletableFuture<T> cf) {
        try {
            return new Result<>(cf.join(), null);
        } catch (CompletionException e) {
            return new Result<>(null, e.getCause());
        }
    }
}

// 每个成员先兜住异常，allOf 之后拿 List<Result>，成败都在里面
CompletableFuture<List<Result<Detail>>> all = CompletableFuture
        .allOf(tasks.toArray(new CompletableFuture[0]))
        .thenApply(ignored -> tasks.stream().map(Result::of).toList());
```

---

## 五、超时与降级

### 5.1 两个超时方法（JDK 9+）

```java
// 超时未完成：以 TimeoutException 异常完成
CompletableFuture<Detail> c1 = fetchCf.orTimeout(500, TimeUnit.MILLISECONDS);

// 超时未完成：直接以给定的默认值完成，不抛异常
CompletableFuture<Detail> c2 = fetchCf.completeOnTimeout(Detail.empty(), 500, TimeUnit.MILLISECONDS);
```

### 5.2 超时之后任务还在跑

orTimeout 只是让 future 以异常完成，底层任务线程并不知道发生了超时，还在继续执行并占用线程池资源。`CompletableFuture` 的 `cancel(true)` 也一样：`mayInterruptIfRunning` 参数在这个实现里没有效果，不会中断正在执行的任务。

所以要真正止损，靠三件事：给这类任务单独的线程池做资源隔离；任务内部对可中断的阻塞调用响应中断；对明显超限的批量入口直接限制并发。超时方法解决「调用方等多久」，线程池隔离解决「慢任务拖不垮别人」，两者要一起用。

![超时、降级与兜底的执行路径](assets/cfa-05-timeout-fallback.drawio.svg)

---

## 六、场景化实战

### 6.1 并行聚合：商品详情页

四个下游调用互不依赖，全部并行发起，allOf 之后统一取结果组装：

```java
CompletableFuture<Item> infoCf =
        CompletableFuture.supplyAsync(() -> itemClient.info(id), bizPool);
CompletableFuture<Price> priceCf =
        CompletableFuture.supplyAsync(() -> priceClient.price(id), bizPool);
CompletableFuture<Stock> stockCf =
        CompletableFuture.supplyAsync(() -> stockClient.stock(id), bizPool);
CompletableFuture<List<Comment>> commentCf = CompletableFuture
        .supplyAsync(() -> commentClient.comments(id), bizPool)
        .completeOnTimeout(List.of(), 300, TimeUnit.MILLISECONDS);  // 评论超时给空列表

DetailDTO dto = CompletableFuture.allOf(infoCf, priceCf, stockCf, commentCf)
        .orTimeout(500, TimeUnit.MILLISECONDS)                       // 整体限时
        .thenApply(ignored -> new DetailDTO(
                infoCf.join(), priceCf.join(), stockCf.join(), commentCf.join()))
        .exceptionally(e -> DetailDTO.degraded(id))                  // 超时与业务异常都落到同一份兜底
        .join();
```

顺序上的细节：orTimeout 放在 allOf 之后对整体限时；exceptionally 接在超时后面，超时和业务异常都能落到同一份降级上；评论一路单独 completeOnTimeout，慢了不影响其他三路。

![商品详情页并行聚合的编排拓扑](assets/cfa-06-detail-page-aggregation.drawio.svg)

### 6.2 依赖瀑布：thenCompose

后面的调用依赖前面的返回值，改不出并行，但可以把「同步等待」换成「异步接续」，调用方线程全程不被阻塞：

```java
CompletableFuture<OrderDetail> detailCf = CompletableFuture
        .supplyAsync(() -> authClient.login(user, pwd), bizPool)            // 1. 登录换 token
        .thenCompose(token -> CompletableFuture.supplyAsync(
                () -> orderClient.get(token, orderId), bizPool))            // 2. 用 token 查订单
        .thenCompose(order -> CompletableFuture.supplyAsync(
                () -> userClient.get(order.userId()), bizPool)               // 3. 补充用户信息
                .thenApply(user -> order.withUserName(user.name())));
```

### 6.3 最快响应：anyOf

多副本、多地缓存取最快一路，anyOf 完成即返回：

```java
CompletableFuture<String> node1 =
        CompletableFuture.supplyAsync(() -> cacheClient.node1(key), bizPool);
CompletableFuture<String> node2 =
        CompletableFuture.supplyAsync(() -> cacheClient.node2(key), bizPool);

String value = (String) CompletableFuture.anyOf(node1, node2).join();
```

anyOf 返回 `CompletableFuture<Object>`，需要自己转型；输掉的那一路还在跑，如果它有副作用（写操作）就不适合这个模式。

### 6.4 批量并行：容量与批量大小

批量任务（给 1000 个用户逐个调接口）一次全 supplyAsync，1000 个任务同时打向下游。控制并发要靠线程池本身：核心与最大线程数就是并发上限，用有界队列暂存、拒绝策略兜住超出部分。批量大小还要看下游承受能力，一次并行 1000 个 HTTP 调用，先扛不住的往往不是自己。

### 6.5 与 Spring、虚拟线程的关系

- Spring 的 `@Async` 方法可以直接返回 `CompletableFuture<T>`，任务跑在 Spring 自动配置的 `ThreadPoolTaskExecutor` 上（`spring.task.execution.*` 可调）。需要精细控制时，注入自己的线程池再 supplyAsync。
- 虚拟线程（JDK 21 正式发布）让「阻塞写法」变便宜：`Executors.newVirtualThreadPerTaskExecutor()` 传给 supplyAsync，每个任务一个虚拟线程，阻塞时载体线程会被释放。编排关系本身（组合、超时、汇聚）仍由 CompletableFuture 表达，两者是配合关系，不是替代关系。注意 JDK 21 里虚拟线程在 `synchronized` 块内阻塞会钉住载体线程，JDK 24（JEP 491）已解决。
- 结构化并发（`StructuredTaskScope`）截至 JDK 25 仍是预览特性（JEP 505），思路是父子任务同生共死，适合持续关注，暂不建议生产使用。

---

## 七、常见问题与场景化问答

### Q1：thenApply 和 thenCompose 怎么选？

**问题/场景**：回调里要再发起一次异步调用，两个方法看起来都能用。

**分析**：thenApply 期望同步映射，回调返回 CompletableFuture 会得到嵌套的结果；thenCompose 专门接「返回新异步任务」的回调并把结果拍平。

**解决思路**：回调返回值用 thenApply；回调返回 CompletableFuture 用 thenCompose。看到嵌套的泛型就换 thenCompose。

### Q2：不给 supplyAsync 传线程池有什么风险？

**问题/场景**：代码里全是 `supplyAsync(task)` 单参写法，本地测试正常。

**分析**：任务全部进入 JVM 共享的 ForkJoinPool.commonPool，并行度约为 CPU 核心数减一；阻塞任务占住 worker 后，parallelStream 和其他未指定线程池的异步任务一起排队，故障面扩大到整个进程。

**解决思路**：IO 任务显式传业务线程池；commonPool 留给 CPU 密集计算。

### Q3：回调为什么有时跑在 Tomcat 线程上？

**问题/场景**：日志显示 thenApply 里的代码出现在 `http-nio-8080-exec` 线程。

**分析**：非 Async 回调的规则是：上游未完成时由完成上游的线程执行；注册时上游已完成，则由注册线程（这里是 Tomcat 工作线程）立即执行。

**解决思路**：需要固定执行线程就用 `thenApplyAsync(fn, executor)`。

### Q4：allOf 之后怎么把每个结果都拿到？

**问题/场景**：allOf 返回 `CompletableFuture<Void>`，对它 join 什么都拿不到。

**分析**：allOf 只表达「全部完成」，结果仍在各个成员 future 上；某个成员异常完成时，对它 join 会抛异常，对整体 join 只会看到那个异常。

**解决思路**：allOf 完成后回到每个成员 future 上 join 取结果；需要部分成功时，先 handle 包一层再进 allOf（见 4.3 节）。

### Q5：exceptionally 为什么没接住异常？

**问题/场景**：链上写了 exceptionally，get() 还是抛了异常。

**分析**：常见三种：exceptionally 放在了异常点的下游（它只处理其上游的异常）；异常发生在它之后的阶段；它自己的回调里又抛了新异常。

**解决思路**：把兜底点放在需要兜底的位置，链尾再加一道总兜底；排查时先确认异常发生在哪个阶段。

### Q6：get() 和 join() 抛的异常有什么区别？

**问题/场景**：同一个失败的任务，两个方法抛的异常类型不一样。

**分析**：get() 抛受检的 `ExecutionException`，join() 抛运行时的 `CompletionException`，两者的 cause 都是原始异常。

**解决思路**：lambda 里不能直接抛受检异常，写 join() 更顺；取原始异常统一用 `getCause()`。

### Q7：orTimeout 超时后，任务线程停了吗？

**问题/场景**：配了 500ms 超时，接口按时返回了降级值，但线程池看起来越来越忙。

**分析**：超时只让 future 完成，任务线程继续执行并占用线程；`cancel` 的 `mayInterruptIfRunning` 在 CompletableFuture 实现里没有效果。

**解决思路**：慢任务放独立线程池做资源隔离，任务内对可中断的阻塞调用响应中断，批量入口做并发限制。

### Q8：编排会死锁吗？

**问题/场景**：任务 A 的回调里 join 了另一个还没执行的 future B。

**分析**：A 所在的 worker 阻塞等 B；B 排在队列里等空闲 worker；线程数固定且全部阻塞时，B 永远等不到 worker，形成死锁。

**解决思路**：回调里不 join 其他编排结果，改用 thenCompose 表达依赖；确需等待时确保被等待的任务已在执行，或池容量足以支撑。

### Q9：虚拟线程普及后，CompletableFuture 还要学吗？

**问题/场景**：JDK 21+ 的项目里，直接同步写法加虚拟线程似乎更简单。

**分析**：虚拟线程降低的是「阻塞的代价」，组合、超时、汇聚、异常传播这些编排语义仍然需要表达；依赖关系复杂时，回调式编排比裸线程加 join 清晰得多。

**解决思路**：简单并行用虚拟线程加同步代码；依赖关系复杂、需要超时降级时用 CompletableFuture，两者可组合（supplyAsync 加虚拟线程 executor）。

---

## 八、小结与自检清单

1. Future 只能「等结果」，CompletableFuture 能「组织任务」：创建、转换、组合、汇聚、异常、超时六类 API 按依赖关系记。
2. thenApply 与 thenCompose 的分界是回调返回值还是返回新的异步任务；thenCombine 合并两个独立结果，allOf / anyOf 汇聚多个。
3. IO 任务显式传业务线程池，把全局共享的 commonPool 留给 CPU 密集计算，避免一个接口拖垮整个进程。
4. 非 Async 回调的执行线程看注册时机：上游未完成由完成线程执行，注册时已完成则由注册线程执行；要固定线程用 Async 变体加 executor。
5. 异常沿链传播，拦截点按需选：exceptionally 只在异常时兜底，handle 全都能改写，whenComplete 只观察；allOf 想保部分结果，先逐个 handle。
6. orTimeout 与 completeOnTimeout 只作用于 future，不停任务；真正的止损靠线程池隔离与任务内响应中断。

自检清单：

- [ ] 所有 supplyAsync 与回调里的 IO 都显式指定了业务线程池。
- [ ] 依赖图里没有「回调中 join 其他 future」的写法。
- [ ] 编排链尾部有 exceptionally 或 handle 兜底，超时与业务异常都能落到降级。
- [ ] 需要部分成功的聚合先 handle 再 allOf。
- [ ] 慢任务所在线程池与其他业务隔离，超时任务不会长期占用全局资源。

---

## 附录：参考资料与工具箱

| 类别 | 推荐资源 |
|------|---------|
| **官方文档** | [CompletableFuture](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/CompletableFuture.html) / `ForkJoinPool.commonPool()` 说明 |
| **源码** | `java.util.concurrent.CompletableFuture` |
| **相关特性** | 虚拟线程（JEP 444）、`synchronized` 钉住问题修复（JEP 491）、结构化并发（JEP 505，预览） |
| **书籍** | 《Java 并发编程实战》（Brian Goetz 等） |
| **排查工具** | `jstack`（看 commonPool / 业务池线程状态）、Arthas `thread -b`（找阻塞点） |

---

*文档版本：v1.0 | 维护者：DrizzlePal 技术组 | 系列：Java 并发（JUC）系列 · 第 8 篇*
