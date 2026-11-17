# Java 并发：线程复用与内存共享，落在哪几行

> 归档自 `content-012`｜标签：后端开发、并发

并发题背多了会有一种错觉，好像它是一堆互不相干的坑。这个仓里真正踩到的只有一条：Tomcat 复用线程，而我们把令牌放在了线程上。那次之后我看并发题的方式变了——先问「哪个线程在复用、哪块内存在共享」，剩下的多半是推论。

## 一、两条公理，一张推论表

线程是复用的，内存是共享的。这两句话能推出来的东西比想象中多：

| 考点 | 由哪条推出 | 本仓锚点 |
| --- | --- | --- |
| ThreadLocal 为什么会泄漏 | 线程复用 | `TokenContext.java:13` |
| 请求之间为什么会串号 | 线程复用 | `TraceIdFilter.java:31-35` |
| volatile 与 happens-before | 内存共享 | 通用结论，非本仓特有 |
| 线程池参数顺序 | 两条合奏 | `AuditIngestAppDto.java:26` |
| 拒绝策略怎么选 | 内存共享 + 必须有界 | `AsyncLogAppender.java:256` |

背现象不如记公理：现象会记混，公理不会。

## 二、ThreadLocal 的那一行

```java
// TokenContext.java:13
private static final ThreadLocal<AccessToken> HOLDER = new ThreadLocal<>();
```

一行静态字段。所有线程共享同一个 ThreadLocal 对象，但每个线程 `get()` 拿到的值互不相同——因为 ThreadLocalMap 挂在 Thread 自己身上，key 是 ThreadLocal 的弱引用，value 是强引用。

它存在的理由是省一次解析：

```java
// TokenContextProvider.java:37-49
public Optional<AccessToken> get() {
    AccessToken cached = TokenContext.get();
    if (cached != null) {
        return Optional.of(cached);
    }
    String accessToken = currentAccessTokenProvider.getAccessToken();
    if (accessToken == null) {
        return Optional.empty();
    }
    AccessToken token = tokenCodec.decode(accessToken);
    TokenContext.put(token);
    return Optional.of(token);
}
```

一个请求里十几个地方要 userId，JWT 只解一次。这是线程级缓存的正当用途。

代价在 key 被回收之后：ThreadLocal 对象没了，Entry 的 key 变成 null，value 还挂在 Map 里，谁也够不到，GC 也回收不了（Map 自己被 Thread 引用着）。这是「内存泄漏」的标准说法。但在 Web 服务里这个说法低估了问题——线程池的线程几乎不死，所以泄漏的对象几乎不回收，更要紧的是下一个请求会读到它。

## 三、清理点只有一处，这是设计不是巧合

```java
// TraceIdFilter.java:29-36
try {
    chain.doFilter(request, response);
} finally {
    TraceId.clear();
    // 令牌载荷是线程级缓存，Tomcat 会复用工作线程；若不清理，下一个未认证
    // 请求会命中同一线程残留的令牌，造成越权。必须随请求结束一并清理。
    TokenContext.clear();
}
```

为什么放 Filter 而不是每个 controller 收尾：请求的边界只有容器知道，而 `finally` 是唯一能保证「异常路径也执行」的位置。业务代码抛不抛异常、有没有提前 return，都轮不到它决定。

那次事故的形态就是这一行缺失：TokenContext 有缓存、没有清理，Tomcat 复用线程，下一个匿名请求命中同线程残留的令牌——403 变 200，幽灵越权。补上这一行之后，规则也定下来：新增任何请求级 ThreadLocal，必须在同一个 `finally` 里清理，并且用单测覆盖「同线程二次请求」。

嵌套场景不能简单 clear，要恢复：

```java
// TokenContext.java:58-70
public static <T> T withToken(AccessToken token, Supplier<T> action) {
    AccessToken previous = get();
    put(token);
    try {
        return action.get();
    } finally {
        if (previous == null) {
            clear();
        } else {
            put(previous);
        }
    }
}
```

保存 previous、finally 还原，而不是一律清空——定时任务里借用某个用户身份跑一段逻辑，结束后外层的上下文还得在。单测按这个分：`get_shouldCachePayloadWithinThread`（TokenContextProviderTest:47）、`withTokenShouldExecuteAndRestorePrevious` 与 `withTokenShouldClearWhenPreviousIsNull`（TokenContextTest:50 / 69）。

网关是另一套：WebFlux 不走 servlet Filter，MDC 靠 `ContextRegistry` 注册的 `ThreadLocalAccessor`（`MdcMapAccessor`）跨线程传递，否则 Reactor 一切线程 traceId 就丢。同一件事——上下文跟着执行流走——两种实现。

![线程复用下的上下文残留：真正的问题不是内存，是下一个请求读到了它](assets/18-thread-reuse.svg)

## 四、线程池：先排队，再扩容

参数就那六个，容易记错的是顺序：core 满了进队列，队列满了才扩到 max，max 也满了才拒绝。不是「先开满 max 再排队」。

这个顺序有个直接推论：如果用无界队列（`LinkedBlockingQueue` 不传容量），`maximumPoolSize` 永远用不上。所以「线程池不扩容」的锅通常在队列，不在 max。

本仓的两种队列，两种满时姿态：

```java
// AuditIngestAppDto.java:26, 48-51
private static final int MAX_QUEUE_SIZE = 4096;

public void enqueueAudit(AuditAppDto event) {
    if (audits.size() >= MAX_QUEUE_SIZE || !audits.offer(event)) {
        droppedCount.incrementAndGet();
    }
}
```

审计允许丢，业务线程不许阻塞。丢多少是可观测的（`droppedSoFar()` 由定时冲刷任务打日志），不是静默失败。

日志那条路分得更细：

```java
// AsyncLogAppender.java:256-257，普通日志
if (!queue.offer(event)) {
    addWarn("日志队列已满，丢弃 1 条日志，累计丢弃: " + droppedCount.incrementAndGet());
}
```

```java
// AsyncLogAppender.java:265-273，审计/操作类日志（必达）
if (Thread.currentThread() == worker) {
    deliver(event);           // worker 自己写日志时不能阻塞等自己消费，否则死锁
    return;
}
// ...
if (queue.offer(event, 100, TimeUnit.MILLISECONDS)) {
    return;
}
```

所以「拒绝策略怎么选」在这套代码里不是一个 handler 类的选择，而是按事件等级分成两条路：可丢的 `offer` 失败即计数丢弃；必达的用 100ms 轮询直到成功、appender 停止时同步兜底。必达那条如果配成无界队列，就是拿内存换可靠性；现在的写法用超时轮询换，内存有界，代价是极端情况下调用线程会等。

![线程池的执行顺序：先排队，再扩容，最后才是拒绝](assets/18-pool-order.svg)

## 五、可见性：happens-before 是同一件事的两种写法

这一段没有本仓特有的锚点，只有通用结论，写短一点。

volatile 保证可见性、禁止重排，不保证原子性——`i++` 加了 volatile 照样丢更新。DCL 单例的第二次判空必须能看到第一次的写，所以实例字段得是 volatile。synchronized 的解锁 happens-before 后续对同一锁的加锁，所以它既保证可见性也保证原子性，代价是阻塞。

wait / notify 必须在 synchronized 内，是监视器语义；`LockSupport.park / unpark` 不需要持锁，permit 可以先发——先 unpark 再 park 不会丢。两者的区别不是「新旧」，是凭据模型不同：一个是「我在等这个对象上的通知」，一个是「我手里有一张票」。

## 六、三个动作

1. 新增请求级 ThreadLocal：字段、清理点、单测三件一起提交，缺一件就是下一次幽灵越权。
2. 队列先声明容量和满时行为，再谈调优。无界队列配大 max 是最常见的假配置。
3. 读任何并发题先问两句：哪个线程在复用，哪块内存在共享。答案往往就是解法。
