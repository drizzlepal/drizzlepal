# Future 与 CompletableFuture：结果出来之后怎么办

> 标签：JUC、CompletableFuture、异步编排

`Future` 只有五个方法，能表达的只有一句"以后会有结果"。真正写业务时遇到的问题都在后半句：结果出来之后接着做什么、失败了走哪条路、最多等多久、两个结果怎么合起来。这些它一个都答不了，于是就有了"提交完拿个 `Future`，然后 `get()` 阻塞"这种写法——异步提交，同步等待，线程数翻倍，延迟一点没降。

`CompletableFuture`（下称 CF）补的就是这一半。这篇按"能表达什么"组织：先看 `Future` 到底缺什么，再看 CF 的创建、串行、并行、异常、线程切换，最后是三个真正会咬人的坑。代码在本机 JDK 8u462 / 17.0.16 / 21.0.9 上都跑过，行为一致；`orTimeout` 这类 JDK 9 才有的方法单独标出来。

## 一、Future 缺的四件事

```java
public interface Future<V> {
    boolean cancel(boolean mayInterruptIfRunning);
    boolean isCancelled();
    boolean isDone();
    V get() throws InterruptedException, ExecutionException;
    V get(long timeout, TimeUnit unit) throws ...;
}
```

**一缺回调。** 想知道结果只能 `get()` 或者轮询 `isDone()`。轮询的代价被低估了：100ms 轮一次，平均多等 50ms，还多了一次次无意义的判断；轮太密就是空转。

**二缺组合。** 两个 `Future` 之间没有任何关系，要等两个都完成，只能 `get()` 两次——第二次 `get()` 期间第一个结果就在那儿放着。三个以上就要自己写计数。

**三缺手动完成。** 有些结果是"外部事件"给的（回调、消息、定时器），`Future` 没有 `complete()`，只能用 `FutureTask` 加一个线程硬等。

**四缺清晰的取消语义。** 实测 `cancel(true)` 之后：

```
cancel(true) 返回 true
任务收到中断，提前退出
get() 抛 CancellationException（不是 ExecutionException）
isCancelled=true isDone=true
```

取消抛的是 `CancellationException`，它继承 `IllegalStateException`，是个**非受检异常**——只 `catch (ExecutionException)` 的代码会直接漏掉它，异常一路冒到上层。这个设计上的不一致，是 `Future` 接口里最容易踩的一处。

超时也一样不彻底：

```
get(300ms) 抛出 java.util.concurrent.TimeoutException
到点后 isDone=false（超时不会取消这个 future）
```

`get(timeout)` 只是"我不等了"，任务还在跑、还会占线程、还会写数据库。要真的停，得自己 `cancel(true)`，而 `cancel` 能不能停取决于任务有没有检查中断——`Thread.sleep`、`BlockingQueue.take` 会响应，一个纯计算的 `for` 循环不会。

## 二、FutureTask 里有什么

`FutureTask` 是 `Future` 最常用的实现——`ExecutorService.submit` 返回的就是它——内部三样东西：

- `state`：`NEW → COMPLETING → NORMAL`，或者 `NEW → COMPLETING → EXCEPTIONAL`，取消走 `CANCELLED` / `INTERRUPTING` / `INTERRUPTED`。状态用 `volatile int`，迁移靠 CAS。
- `runner`：正在跑这个任务的线程，`cancel(true)` 时靠它发中断。
- `waiters`：一个 Treiber 栈，所有 `get()` 的线程挂在这上面，完成时 `LockSupport.unpark` 逐个唤醒。

`get()` 的本质是"检查 state，不在终态就入栈然后 park"。这个结构决定了它的两个性质：唤醒是一次性的（完成时全部 `unpark`），以及**没有回调**——线程只能被唤醒后自己再检查，没有"完成后执行某段代码"的位置。

CF 在这一层上换了两样东西：结果位用 `AltResult` 包异常（这样"正常值"和"异常"共用同一个字段，读一次就够），依赖关系用栈存（每个 stage 记录"我完成时要通知谁"）。所以 CF 的 `thenApply` 不是"注册一个监听器"那么简单，是"往当前 stage 的依赖栈里压一个节点"。

## 三、创建：谁提供线程

| 方法 | 线程 | 用在哪 |
| --- | --- | --- |
| `completedFuture(v)` | 无 | 已经算好的值，占位、mock、短路 |
| `runAsync(r)` | 公共池 | 无返回值的异步动作 |
| `supplyAsync(s)` | 公共池 | 有返回值的异步计算 |
| `runAsync(r, executor)` | 你给的池 | **业务代码应该用这个** |
| `new CompletableFuture<>()` | 无 | 等外部事件，之后手动 `complete()` |

"公共池"是 `ForkJoinPool.commonPool()`，并行度是核数减一（本机 16 核，实测 15）。第 14 篇讲过它为什么不能放阻塞任务，这里只补一句：`supplyAsync` 不传 executor，等于把任务交给了全进程共享的池，你的服务里任何一处阻塞都会影响别人。

`completedFuture` 看着最没用，实际是最常用的一个：它让"同步分支"和"异步分支"能返回同一个类型。参数校验失败时直接 `return CompletableFuture.completedFuture(Result.fail("参数错误"))`，调用方不需要"有时拿值、有时拿异常"两套处理——这比抛一个业务异常更省事，也比返回 `null` 更容易被读懂。`new CompletableFuture<>()` 则相反，它造出来就是未完成状态，等着别人来 `complete`，用在"结果由外部事件决定"的地方，比如把 MQ 的消费结果交回给一个正在等待的请求线程。

## 四、串行：thenApply 和 thenCompose 不是一回事

| 方法 | 签名 | 什么时候用 |
| --- | --- | --- |
| `thenApply` | `T → U` | 同步转换，不产生新的异步 |
| `thenCompose` | `T → CompletionStage<U>` | 下一步本身是异步的 |
| `thenAccept` | `T → void` | 消费结果，链在此结束 |
| `thenRun` | `() → void` | 不关心结果，只关心"完成了" |
| `thenCombine` | `(T, U) → V` | 两个独立结果合并 |

`thenApply` 的返回值会被包一层，所以如果 lambda 自己返回 `CompletableFuture`，你得到的是嵌套的：

```
thenApply 链上拿到的是 CompletableFuture，要再 join 一次才得到 7
thenCompose 直接得到 14
```

`CompletableFuture<CompletableFuture<Integer>>` 这种类型一旦出现在方法签名里，调用方就要写两次 `join()`，而且中间那层没人管的 CF 失败时不会传播到外层——这是"链断了但看不出来"的常见来源。规则很简单：**返回值是 CF 就用 `thenCompose`**。

## 五、并行与聚合

`thenCombine` 处理两个，`allOf` / `anyOf` 处理一批：

```java
CompletableFuture<A> a = CompletableFuture.supplyAsync(this::loadA, pool);
CompletableFuture<B> b = CompletableFuture.supplyAsync(this::loadB, pool);
CompletableFuture<C> c = a.thenCombine(b, this::merge);   // 两个都完成才 merge

CompletableFuture<Void> all = CompletableFuture.allOf(a, b);
```

`allOf` 返回 `CompletableFuture<Void>`，不携带结果，要自己从各个 future 里取；`anyOf` 返回 `CompletableFuture<Object>`，取到的是"最先完成的那个"的值，类型信息没了，得自己判断。这两个签名不好看，但没办法——Java 没有变长泛型。

`allOf` 的失败语义值得单独说。实测一个成功、一个失败：

```
allOf.join -> CompletionException: java.lang.IllegalStateException: 其中一个失败
  ok.isCompletedExceptionally=false fail.isCompletedExceptionally=true
```

`allOf` 在**任意一个**失败时就以异常完成，不会等其余的。所以"部分成功"的场景不能用 `allOf`——要么给每个 future 挂 `exceptionally` 先转成正常值，要么用 `handle` 收集结果，让失败变成一个可枚举的返回值而不是异常。

```java
List<CompletableFuture<Result>> futures = ...;
CompletableFuture<List<Result>> all = CompletableFuture
        .allOf(futures.toArray(new CompletableFuture[0]))
        .thenApply(v -> futures.stream().map(CompletableFuture::join).collect(toList()));
```

这里 `join()` 是安全的：`allOf` 已经保证全部完成（或有一个失败）。但注意上面那个写法在"有一个失败"时，`thenApply` 根本不会执行，整个链以异常结束——想让失败也进列表，就得在 `allOf` 之前给每个 future 加 `exceptionally`。

举个具体形状。一个商品详情页要查三个下游：商品、库存、价格，彼此独立，任何一个超时都不该拖垮整页。串行写法是三次 `get()` 加起来；CF 的写法是：

```java
CompletableFuture<Item>  item  = supplyAsync(() -> itemClient.get(id), ioPool);
CompletableFuture<Stock> stock = supplyAsync(() -> stockClient.get(id), ioPool);
CompletableFuture<Price> price = supplyAsync(() -> priceClient.get(id), ioPool);

CompletableFuture<Detail> detail = item
        .thenCombine(stock, this::mergeStock)      // 商品 + 库存
        .thenCombine(price, this::mergePrice)      // 再 + 价格
        .exceptionally(ex -> Detail.degraded(id, ex));   // 任一失败 → 降级页
```

三个查询同时在 `ioPool` 上跑，总耗时接近最慢的那个。`exceptionally` 放在最后而不是每个后面，是为了"任意一个失败就整页降级"——如果业务要求"价格失败就隐藏价格、其余照常"，那就得在每个 future 上单独兜底，`thenCombine` 拿到的就是已经兜过底的值。**兜底放在哪一层，决定了失败的影响范围**，这是设计 CF 链时唯一需要提前想清楚的事。

## 六、异常：三种处理方式的差别

![失败怎么往下传](assets/juc-15-cf-errors.svg)

```java
CompletableFuture.<Integer>supplyAsync(() -> { throw new IllegalStateException("下游挂了"); })
        .exceptionally(ex -> 0);                    // 失败 → 0
```

这段能跑，但有两处和直觉不同：

```
exceptionally 收到: CompletionException / java.lang.IllegalStateException: 下游挂了
join 结果 = 0  (失败被换成 0，调用方无感)
```

第一，`exceptionally` 收到的异常是 `CompletionException`，原始异常在 `getCause()` 里。原因是 CF 内部为了统一"异常也是结果"，把非 `CompletionException` 的异常包了一层。写日志时打 `ex.getCause()`，否则日志里会多一层无意义的类名。

第二，也是更要紧的：**失败被换成了 0，调用方什么都不知道**。这是 CF 最典型的坑——`exceptionally` 的语义是"把异常变成正常值"，一旦这么写，链上再也看不到失败。要么在 `exceptionally` 里记日志并返回一个明确的"失败值"（比如 `Result.fail(...)`），要么用 `handle` 把结果和异常都拿出来。

三种方式的对比，实测：

| 方法 | 收到什么 | 结果状态 | 适合 |
| --- | --- | --- | --- |
| `exceptionally` | 异常（包了 `CompletionException`） | 变成正常值 | 兜底默认值，**必须记日志** |
| `handle` | `(value, ex)` 二选一 | 由返回值决定 | 需要同时处理成功和失败 |
| `whenComplete` | `(value, ex)` | **不变**，仍失败 | 只观察（打日志、埋点），不改变结果 |

`whenComplete` 的"不改变结果"容易被忽略：

```
whenComplete 看到 ex=java.lang.IllegalStateException: 还是挂了
whenComplete 之后 isCompletedExceptionally=true
  join 依然抛: java.lang.IllegalStateException: 还是挂了
```

它是唯一一个"能看见异常又不吞掉"的方法，所以打日志、记指标应该用它，而不是 `exceptionally`。

## 七、Async 后缀改了什么

![回调跑在哪根线程](assets/juc-15-cf-threads.svg)

不带 `Async` 的方法**不提交任务**，只登记一个依赖。什么时候跑、在哪个线程跑，取决于 future 的状态：

- future 已完成 → 就在注册它的线程上直接跑（调用方线程）。
- future 未完成 → 由"完成它的那个线程"顺手跑。

实测两段，把这两种情况都看到了：

```
== 未完成时注册 ==
  supplyAsync 完成于 ForkJoinPool.commonPool-worker-1
  thenApply 跑在 ForkJoinPool.commonPool-worker-1

== 已完成时注册 ==
  supplyAsync 跑在 ForkJoinPool.commonPool-worker-1
  thenApply  跑在 main
```

第一种情况意味着：`thenApply` 里写的东西会占住 `commonPool` 的 worker。如果那段代码要读大文件、序列化一个大对象、调一次同步 HTTP，它就是在公共池里阻塞——第 14 篇说的那个问题。第二种情况意味着：`thenApply` 跑在调用方线程上，如果调用方是 Web 请求线程，那这段代码就是同步执行的，"异步"两个字白写了。

带 `Async` 就一定换线程（提交给 Executor），默认还是公共池：

```
默认 Async 线程 = ForkJoinPool.commonPool-worker-1  parallelism=15 是公共池=true
```

所以实践上的规则是：**要么所有 stage 都显式带 executor，要么全程不带 Async 且接受"谁完成谁执行"**。混着写最容易出现"某一段跑在了不该跑的线程上"，而这个问题在压测里表现为"偶发变慢"，很难定位。

一个具体的错误形态：RPC 客户端的回调线程里挂了 `thenApply`，里面做 JSON 序列化和写日志。看起来是"顺手处理一下结果"，实际是把序列化放到了 Netty 的 IO 线程上——第 03 篇那套东西，一根线程上挂着几百个连接，一次 5ms 的序列化会让这些连接的延迟全部加 5ms。这种代码在功能测试里完全正常，只有并发上来才暴露。判断方法很土但有效：在回调里打一行 `Thread.currentThread().getName()`，看它是不是你预期的那个池。`io.netty.channel.nio.NioEventLoop`、`ForkJoinPool.commonPool-worker` 这类名字出现在业务日志里，基本就是跑错了地方。

## 八、超时：JDK 9 之后才有

`orTimeout` 和 `completeOnTimeout` 是 JDK 9 加的。在 JDK 8 上编译，报的是最朴素的那种错：

```
TimeoutLab.java:11: error: cannot find symbol
        }).orTimeout(200, TimeUnit.MILLISECONDS);
          ^
  symbol:   method orTimeout(int,TimeUnit)
  location: class CompletableFuture<String>
```

JDK 17 和 21 上的行为（两边一致）：

```
java.version=17.0.16
orTimeout 到点: java.util.concurrent.TimeoutException / null
completeOnTimeout 返回: 兜底值
按时完成时 orTimeout 不影响结果: 很快
```

`orTimeout` 到点让 CF 以 `TimeoutException` 异常完成，`completeOnTimeout` 到点用兜底值正常完成。两个都**不会中断底层任务**——那个 `Thread.sleep(800)` 还在跑，只是结果被丢掉了。这一点必须清楚：CF 的超时是"不再等"，不是"停止执行"。真要停，得把底层任务做成可取消的（响应中断、或者自己检查标志位）。

JDK 8 上的替代写法不复杂，但丑：

```java
ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
CompletableFuture<T> withTimeout(CompletableFuture<T> f, long ms, T fallback) {
    timer.schedule(() -> f.complete(fallback), ms, TimeUnit.MILLISECONDS);
    return f;
}
```

`complete` 是幂等的：谁先完成谁生效，后到的被忽略。这也是 CF 比 `Future` 多出来的那半个能力——**可以从外部完成它**，于是"超时"、"收到消息"、"用户取消"这些事件都能接进来。

这个定时器线程本身也有讲究：`newSingleThreadScheduledExecutor` 建的是非守护线程，忘了 `shutdown()` 会让 JVM 挂着不退出；更好的做法是用一个共享的、daemon 的调度器，或者干脆用 `ScheduledThreadPoolExecutor` 加 `setRemoveOnCancelPolicy(true)`，避免超时没触发、任务已经完成时在堆里留一堆没用的定时任务——第 14 篇那个坑在这个场景里正好会撞上。

## 九、三个会咬人的坑

**坑一：吞异常。** 上面说过，`exceptionally(ex -> 0)` 之后失败就消失了。更隐蔽的是 `thenApply` 里返回了 `null`、`whenComplete` 里自己 `catch` 掉了异常——链照常往下走，最后拿到一个看起来正常的结果。防线只有一条：在链的末端（真正消费结果的地方）检查语义，而不是只检查"有没有抛异常"。

**坑二：线程池耗尽。** 在池内提交到同一个池并 `join()`：

```java
small.execute(() -> {
    CompletableFuture<Integer> inner = CompletableFuture.supplyAsync(() -> 42, small);
    int v = inner.join();      // 两个线程都在等，队列里没有线程来取
});
```

实测 2 秒内没完成，队列里还压着 2 个任务：

```
2 秒内完成？false  队列里还压着 2 个任务
```

两个线程都被外层任务占住，内层任务在队列里等线程——经典的线程池饥饿。修法有三种：内层用另一个池、外层不阻塞（用 `thenCompose` 接起来）、或者用 `ForkJoinPool` 的 managed block。第一种最省事，第三种最不直观。

**坑三：`join()` 不响应中断，而且没有超时版本。** 实测把一个阻塞在 `join()` 上的线程 `interrupt`：

```
joiner 还活着？true          ← join 无视中断
get 线程收到 InterruptedException，退出了
```

`join()` 捕获了中断之后继续等（它认为"中断与我无关"），只有 `get()` 会抛 `InterruptedException`。而且 `join(long, TimeUnit)` 这个方法不存在，JDK 17 和 21 上编译都会报：

```
error: method join in class CompletableFuture<T> cannot be applied to given types;
  required: no arguments
  found:    int,TimeUnit
```

所以要超时只能用 `get(timeout, unit)`，代价是要处理受检异常，而且超时后任务不会取消（第一节那个实测）。在 Web 请求线程里 `join()` 一个没有超时的 CF，等于把一个请求的生死交给下游——这是"偶发请求挂住 30 秒"最常见的原因。

## 十、怎么用才算用对了

几条我会写进 code review 的规则：

1. **线程池是调用方的责任。** 业务代码里的 `supplyAsync` / `thenApplyAsync` 都显式传 executor，不依赖公共池。
2. **不在池内 `join()` 同池的任务。** 要串联就用 `thenCompose`，要并行就用 `allOf`，别用阻塞去等异步。
3. **末端必须有超时。** 对外接口的整条链用一个总超时（`orTimeout`，或 `get(timeout)`），中间每个 stage 不各设一个。
4. **异常要么记日志，要么变成显式的失败值。** `exceptionally(ex -> 0)` 是最容易通过 review、也最容易埋雷的写法。
5. **`whenComplete` 用来观察，`handle` 用来转换。** 混用会导致"日志打了但结果还是失败"或者"结果正常了但没人知道曾经失败"。

CF 的表达力确实够用，代价是类型和方法太多（40 多个），而且大部分方法的差别只在"有没有 Async"和"返回不返回值"。记住两条轴就够了：**串行还是并行**、**要不要换线程**。其余的组合都是这两条轴的排列。

如果手上是一堆 `Future` + `get()` 的旧代码，迁移不用一次做完，按收益排序：先改"提交了却没人 `get()`"的地方（那些失败完全不可见），再改"连续 `get()` 三个下游"的地方（几个串行等待能压成一个），最后才动"回调里做重活"的地方（风险最高，收益也最不明显）。每改一处，保留原来的超时数字，不要顺手放宽——`get(500ms)` 改成 `orTimeout(5, SECONDS)` 这种事，review 时很难被发现，出事时也很难归因。

---

_JUC 系列 15｜基于 JDK 8 基线，标注 JDK 17 / 21 差异_
