# 心跳与断线重连：怎么判断对端已经死了

> 标签：Netty、心跳、断线重连

连接数满着，业务请求却全线超时——长连接服务最典型的故障就长这样。登上去 `ss -tn` 一看，几十万条连接全是 `ESTABLISHED`，`Send-Q` 在缓慢上涨。对端可能早就不在了：中间设备重启、会话表被清空、链路被切断，本地内核都不知道，它守着一条看起来完全正常的 TCP 连接，一直重传，一直失败，一直不放弃。

这就是半开连接。它的麻烦之处在于：**没有任何一层会主动告诉你对端没了**。这篇讲三件事：怎么判断对端还活着、心跳该由谁来发、断了之后怎么重连才不会把刚恢复的对端再打死。

## 一、三层存活判定，各自能证明什么

| 层 | 手段 | 时间尺度 | 能发现什么 | 发现不了什么 |
| --- | --- | --- | --- | --- |
| 网络 | `SO_KEEPALIVE` | Linux 默认 7200s 起探，9 次失败，合计 2h11m | 对端主机彻底不可达 | 进程假死、中间设备清表 |
| 传输 | `IdleStateHandler` | 秒级，自己定 | 链路上多久没有字节 | 字节是不是有效 |
| 应用 | 心跳请求 + 响应校验 | 秒级 | 对端还能不能处理请求 | 处理得对不对 |

`ChannelOption.SO_KEEPALIVE` 在 Netty 里默认不开（继承 JDK 默认值 false），就算开了，2 小时 11 分的判定周期对线上也没有意义。更要紧的是它探测的只是"对端内核回不回 ACK"——对方进程死在一次 Full GC 里、或者线程池打满不再处理任何请求，内核照样秒回 ACK，keepalive 认为一切正常。

`IdleStateHandler` 快得多，但它只数"多久没读到字节"。对端如果还在发垃圾数据，或者在发心跳但业务已经卡死，它同样判不出来。

只有第三层能回答"对端还能不能干活"。三层是叠加关系，不是替代关系：keepalive 基本可以不管，空闲检测负责清理静默连接，业务心跳负责发现假死。

![三层存活判定各自能证明什么](assets/netty-09-liveness.svg)

## 二、IdleStateHandler 到底在数什么

它继承 `ChannelDuplexHandler`，三个构造参数分别是读空闲、写空闲、全空闲，单位秒；全空闲要求读写都没有发生，一般用不上。带 `TimeUnit` 的重载和 `observeOutput` 的版本在 4.1 里也有。

```java
// 客户端 pipeline：30s 没往外写过，就该发心跳了
pipeline.addLast(new IdleStateHandler(0, 30, 0, TimeUnit.SECONDS));

// 服务端 pipeline：90s 一个字节都没读到，直接断
pipeline.addLast(new IdleStateHandler(90, 0, 0, TimeUnit.SECONDS));
```

几个必须知道的机制：

**定时任务跑在 Channel 自己的 EventLoop 上。** `handlerAdded` 时通过 `ctx.executor().schedule(...)` 提交，不是全局线程池。这带来两个后果：一是精度受这个 EventLoop 的负载影响，EventLoop 里有一个阻塞调用，心跳检测就跟着迟到；二是十万条连接就是十万个定时任务，但都散在各自的 EventLoop 里，不会挤在一个线程上。

**读空闲的计时点在 `channelReadComplete`。** 不是每条消息都重置，而是"这一批读完"时更新 `lastReadTime`。所以它量的是两次读事件之间的间隔，跟消息条数无关。

**它自己会补偿。** 每次检查算 `nextDelay = readerIdleTimeNanos - (now - lastReadTime)` 再重新调度，不会因为调度延迟累积漂移。

**事件是用户事件。** 触发时走 `ctx.fireUserEventTriggered(IdleStateEvent)`，`IdleStateEvent.state()` 给出 `READER_IDLE` / `WRITER_IDLE` / `ALL_IDLE`，还有一个 `first` 标记区分"第一次触发"。

```java
@Override
public void userEventTriggered(ChannelHandlerContext ctx, Object evt) {
    if (evt instanceof IdleStateEvent e) {
        if (e.state() == IdleState.WRITER_IDLE) {
            ctx.writeAndFlush(Heartbeat.ping())
               .addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
        } else if (e.state() == IdleState.READER_IDLE) {
            ctx.close();          // 90s 一个字节都没有，不再等
        }
    }
    ctx.fireUserEventTriggered(evt);
}
```

写空闲在服务端几乎没有用：服务端可能几个小时没有主动数据要发，写空闲会一直误报。它的正确用法在客户端——把"该发心跳了"这件事交给 `WRITER_IDLE`，比自己在业务里起一个 `ScheduledExecutorService` 干净得多，连接关了任务也跟着没了。

还有一处容易踩：`ReadTimeoutHandler` 是 `IdleStateHandler` 的子类，超时后它会 fire `ReadTimeoutException` 然后**自己调 `close()`**。所以用它就别指望在 `exceptionCaught` 里做优雅告别，通道已经关了。

## 三、心跳包本身怎么设计

间隔的硬约束不是"业务能忍多久"，而是**链路上最小的空闲超时**。NAT 网关、负载均衡、防火墙都维护会话表，空闲一段时间就回收，这个值各家不同，多在 60 秒到 350 秒之间。心跳间隔必须明显小于它，否则映射被删掉之后，你发的包进不来，对端回的包也找不到路。

30 秒是常见折中。算一下代价：10 万连接、30 秒一次，就是 3333 包/秒；包本身很小，带宽可以忽略，真正的成本是定时器唤醒和每包一次的上下文切换。改成 10 秒就是 1 万包/秒，翻三倍而收益几乎没有。

内容上建议带序号和时间戳：序号能识别"回的是不是刚才那个 ping"，时间戳能算 RTT。RTT 的 P99 突然抬升，往往比对端彻底断开更早暴露问题。

方向上有两种做法。一种是双向都发心跳，流量翻倍；另一种是客户端定时 ping、服务端只做读空闲判定，服务端不需要主动发任何东西。后者更省，也更符合"服务端只关心连接还在不在"的语义。

**最容易出事的不是心跳参数，是心跳排在哪个线程上。** 如果心跳消息和业务请求进同一个业务线程池，业务一忙——一条慢 SQL 把池打满——心跳处理被推迟，对端读空闲超时，全部连接在同一秒断开，然后一起重连。这就是雪崩式断连的标准剧本。心跳必须在 IO 线程里直接应答，不进业务池。

服务端的判定阈值要留余量：客户端 30 秒发一次，服务端就等 90 秒，允许丢两个包。阈值贴着心跳间隔设，一次网络抖动就是一次全量重连。

## 四、HashedWheelTimer：什么时候需要它

心跳用 `IdleStateHandler` 就够了。但有些超时任务不属于任何 Channel：连接已经关了，没有 `ctx.executor()` 可用；客户端连接池要同时管理几万个"5 秒后重连"的任务。这时候用 `HashedWheelTimer`。

结构是一圈时间槽：`HashedWheelBucket[]` 数组，每个槽挂一条双向链表，一个 worker 线程按 `tickDuration` 推进 tick，每次处理 `wheel[tick & mask]` 上的任务。

```java
Timer timer = new HashedWheelTimer(100, TimeUnit.MILLISECONDS, 512);
timer.newTimeout(t -> eventLoop.execute(this::reconnect), 5, TimeUnit.SECONDS);
```

三个参数的含义和默认值：`tickDuration` 默认 100ms，`ticksPerWheel` 默认 512（内部向上取整到 2 的幂），`maxPendingTimeouts` 默认 -1 即不限。512 × 100ms 正好是一圈 51.2 秒，超过一圈的延迟靠 `remainingRounds` 记圈数，每过一圈减一，减到零才执行。

精度就是一格。延迟小于 `tickDuration` 的任务要等到下一格，实际触发时间总是大于等于期望时间，误差最多一个 tick。秒级心跳和连接超时完全够用，100ms 级别的超时就不该用它。

代价在单线程：`TimerTask.run` 在 worker 线程上执行，**任何一个任务阻塞，整个轮子停转，所有其他超时一起延后**。所以任务里只能做投递——扔给 EventLoop 或者业务池，不能在里面等锁、做 IO。

还有一个不直观的点：`Timeout.cancel()` 是惰性的。任务留在槽里，等 tick 走到才真正摘除。所以"大量短任务 + 高频取消"这种用法，内存和 CPU 都不划算。另外 `HashedWheelTimer` 实例应该全局复用（每个实例一个线程），`stop()` 之后再 `newTimeout` 会抛 `IllegalStateException`。

跟 `ScheduledThreadPoolExecutor` 比，后者的插入是 O(log n) 加锁竞争，多线程并行；前者插入 O(1)、单线程无锁。选择依据是"任务量大、精度要求不高、任务本身很轻"这三条同时成立。

## 五、重连：退避解决"太密"，抖动解决"太齐"

触发点有三个：`channelInactive`、`connect` 失败、心跳超时后主动 close。三个都要收敛到同一条重连逻辑，否则会出现两条并行的重连链。

**不要在 IO 线程里阻塞。** `channelInactive` 跑在 EventLoop 上，如果在这里写 `bootstrap.connect(host, port).sync()`，Netty 会直接抛 `BlockingOperationException`，提示不能在 EventLoop 线程上 await。正确做法是 `addListener`，异步接。

```java
void onDisconnected(long now) {
    if (now - connectedAt < STABLE_MS) attempt++; else attempt = 0;   // 稳定过才归零
    long base  = Math.min(MAX_MS, BASE_MS << Math.min(attempt, 6));   // 1s,2s,4s…60s
    long delay = base / 2 + ThreadLocalRandom.current().nextLong(base / 2 + 1);
    loop.schedule(this::connect, delay, TimeUnit.MILLISECONDS);
}
```

从 1 秒翻倍到 60 秒需要 6 次，累计等待 183 秒。上限的意义是给运维留一个观察窗口，不是"最多等 60 秒一定能连上"。

抖动解决的是另一个问题：服务端重启后，所有客户端同时进入退避阶梯，第 n 次重试落在**同一时刻**。10 万条连接一起握手，SYN 队列、TLS 握手、认证查询会同时被打穿，服务端刚起来又被压死一轮。所以延迟要乘一个随机系数，上面的写法是 50%~100%，也可以做 full jitter（`random(0, base)`），期望等待只有一半、恢复更快，代价是最早那批可能立刻重试。

`attempt` 的归零条件值得单独说：**连上不算，稳定运行一段时间才算**。否则一个"连上就被踢"的循环永远停在 1 秒，变成每秒一次的无效重连，日志里全是噪音。

有些失败根本不该重连：认证失败（token 过期）、协议版本不匹配、对端明确要求下线。重连一万次也不会成功，应该上报并停止。

最后一条，也是最容易被忽略的：**连上不等于可用**。TCP 通了、TLS 握手完了、认证过了、订阅恢复了，四步走完才算恢复。很多实现只做到第一步，结果"连接状态是绿的，但收不到任何推送"。

![重连的退避阶梯与抖动](assets/netty-09-backoff.svg)

## 六、几个能直接看的观察点

1. **心跳 RTT 的 P99**：抬升说明链路抖动或对端在 GC，通常比连接彻底断开更早出现。
2. **单位时间 `channelInactive` 数量**：成批出现就是雪崩断连，先看业务线程池和 EventLoop 的待处理任务数，别先怀疑网络。
3. **重连次数分布**：只涨不落，说明退避参数或服务端容量有问题；一直停在 1 秒，说明归零条件写错了。
4. **每条连接的最后读时间**：大量连接长时间只写不读，说明心跳只做了单向。

下一篇换个方向：加密和协议。`SslHandler` 放错位置不会报错，只会让握手永远完不成；HTTP/2 的流控窗口是字节级的，不 read 就永远不动。

---

_Netty 系列 09｜基于 Netty 4.1.x_
