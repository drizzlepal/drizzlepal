# 物联网接入网关：MQTT 的会话、QoS 与 ack 时机

> 标签：Netty、MQTT、物联网

QoS 1 的语义是"至少一次"。但如果你在落库之前就把 PUBACK 发出去，它对设备来说就变成了"最多一次"——设备收到 ack 就删掉了这条消息，而你这边还没写成。这个错位不会立刻暴露：设备侧一切正常，网关日志一切正常，只有对账的时候数据少了一截，而且集中在流量最大的那一段。

所以这篇不写"如何用 Netty 做一个 MQTT broker"，而是把一条连接进来之后必须做决定的地方过一遍：从哪里解码、ack 什么时候发、会话存在哪、下行指令怎么配对、批量落库时这些决定怎么互相牵制。

## 一、pipeline 里真正需要你自己决定的是四处

```java
ServerBootstrap b = new ServerBootstrap();
b.group(boss, worker)
 .channel(NioServerSocketChannel.class)
 .option(ChannelOption.SO_BACKLOG, 1024)
 .childOption(ChannelOption.TCP_NODELAY, true)
 .childHandler(new ChannelInitializer<SocketChannel>() {
     @Override
     protected void initChannel(SocketChannel ch) {
         ch.pipeline()
           .addLast(new MqttDecoder(256 * 1024))       // ① 定界与解析
           .addLast(MqttEncoder.INSTANCE)              // ② 编码
           .addLast(new ConnectHandler(sessions))      // ③ CONNECT 与会话
           .addLast(new PublishHandler(persister));    // ④ PUBLISH 与 QoS
     }
 });
```

三条我在 4.1.135 上跑出来的事实，和"照着文档写"的结果不太一样：

**`maxBytesInMessage` 默认 8092。** 一条 9KB 的 PUBLISH 进来，它不抛异常，而是产出一条 `decoderResult().isFailure()` 为 true 的 `MqttMessage`，cause 是 `TooLongFrameException: message length exceeds 8092: 9013`。更麻烦的是解码器会把自己置成 `BAD_MESSAGE` 状态：这条连接之后再喂合法报文，解出来是 null。所以 handler 的第一件事永远是查 `decoderResult()`，失败就关连接——不关就是留一条"活着但再也收不到数据"的连接。构造器还有第二个参数 `maxClientIdLength`（默认 23），但它只对 MQTT 3.1 生效，3.1.1 和 5 只校验 clientId 非 null，别指望它拦设备。

**它是 `ReplayingDecoder`，不是 `ByteToMessageDecoder`。** 半包处理靠抛异常回退重放，省掉手写 `readableBytes()` 判断，代价是每个报文可能被重放一次。解析开销小的时候无所谓，但别在 `decode` 里做业务。

**`MqttEncoder` 是单例。** 构造函数私有，只有 `MqttEncoder.INSTANCE` 一个实例，类上带 `@Sharable`。放进所有 pipeline 是安全的，也 new 不出来第二个。

还有两件不在 codec 里、但同样属于"接入"这一层的事。一是规范要求服务端必须先收到 CONNECT，之前的任何报文都要断开——`MqttDecoder` 只管语法，不管顺序，顺序得你自己守。二是没发 CONNECT 的连接会一直占着 fd 和 EventLoop 的注册项，这是最便宜的拒绝服务方式：谁都能开一万条连上不说话的连接。所以接入层要有一个短超时（十几秒量级），到点还没完成 CONNECT 就关，别等应用层的 keepAlive。

认证也一样在这里做。`MqttConnectPayload` 里的 `clientIdentifier()`、`userName()`、`passwordInBytes()` 都是明文字段，校验通过之前不要把它写进会话表——否则脏 clientId 会污染路由。校验失败回一个 `CONNACK`（`CONNECTION_REFUSED_BAD_USER_NAME_OR_PASSWORD`）再关，不要直接 reset：直接断的话设备侧只能看到"连接被重置"，重连策略会变得很盲目。

![网关的四个决策点：解码、会话、上行落库、下行配对](assets/netty-16-gateway-layers.svg)

## 二、ack 的时机就是语义

QoS 的保证是**逐跳**的。设备到网关这一段是 QoS 1，不代表网关到数据库这一段也是。协议只管"这一跳"，剩下的要你自己接起来。

| QoS | 报文序列 | 网关必须做的事 | 代价 |
| --- | --- | --- | --- |
| 0 | PUBLISH | 什么都不回 | 丢了双方都不知道 |
| 1 | PUBLISH → PUBACK | 落库或入队成功**之后**再回 PUBACK | 可能重复，消费侧要幂等 |
| 2 | PUBLISH → PUBREC → PUBREL → PUBCOMP | 按 packetId 记状态，重复的只落一次 | 两倍 RTT，加一份要持久化的状态 |

一句话概括：**PUBACK 发出去的那一刻，就是你替这条消息背书。** 发早了，QoS 1 退化成 QoS 0；发晚了，设备等不到 ack 会重发，你收到重复。中间没有"差不多"的位置。

QoS 2 的四个报文，固定头第一个字节我实测分别是 PUBREC `0x52`、PUBREL `0x62`、PUBCOMP `0x72`（PUBACK 是 `0x40`）。PUBREL 那个 `0x62` 不是笔误：规范要求它的固定头里 QoS 位置 1，Netty 的编码器也照这个来。自己拼字节的时候漏了这位，对端会直接断连——而且断得很干脆，连原因都不会给你。

![QoS 0/1/2 的报文往返，以及 ack 放在落库前后的差别](assets/netty-16-qos-ack.svg)

还有一个引用计数的坑，比配置错更难查：`MqttPublishMessage` 实现了 `ReferenceCounted`，`MqttEncoder` 又继承 `MessageToMessageEncoder`，**编码完会把入参 release 掉**。我实测 `writeOutbound(msg)` 之后 `msg.refCnt()` 直接是 0。所以想在 PUBACK 之前把 payload 留一份以备重发，必须在写之前 `retainedDuplicate()`，或者干脆 `ByteBufUtil.getBytes()` 拷出来。后者多一次拷贝，但省掉了"这个引用计数到底归谁"的推理——在一条会被反复改的链路上，这笔交易通常划算。

## 三、会话：sessionPresent 是一句承诺

`cleanSession`（MQTT 5 里叫 `cleanStart`）决定网关要不要替设备留状态：

- `cleanSession=1`：连接一断，订阅、离线消息、未完成的 QoS 1/2 状态全部清掉。这种情况下 CONNACK 的 `sessionPresent` **必须是 0**，规范写死的。
- `cleanSession=0`：网关保留订阅列表、离线消息队列、in-flight 的 packetId 状态。重连时如果这份状态确实还在，`sessionPresent=1`。

`sessionPresent` 不是"我还记得你"这么轻的一句，它是一句承诺：

- **说 1 但状态已经没了**：设备认为订阅还在，不会重发 SUBSCRIBE。上行照旧（PUBLISH 不看订阅），下行指令全部发不出去，而两边日志都干净。这种故障能活好几天，直到有人发现"某些设备收不到指令"。
- **说 0 但你还留着旧状态**：设备重订阅，你把攒的离线消息又推一遍，重复。

验证方式很直接：抓包看 CONNACK 的 variable header 第一个字节，bit0 就是 sessionPresent。我把 sessionPresent 设成 true 编出来的 CONNACK 是 `20 02 01 00`，第 4 个字节就是那一位；对应的，`cleanSession=1` 的会话这里必须是 `00`，写成 `01` 就是协议违规。然后对着设备侧日志确认它有没有重发 SUBSCRIBE——没有重发，就说明它信了那句 `01`。

状态放哪是纯工程取舍：

| 方案 | 重启能恢复 | 跨节点重连 | 代价 |
| --- | --- | --- | --- |
| 本机堆内存 + clientId 一致性路由 | 不能 | 靠路由，扩缩容要迁移 | 最省，节点挂了一切没 |
| Redis 之类的共享 KV | 能 | 天然支持 | 状态迁移要序列化，QoS 状态机这种高频小状态吃亏 |
| 本地嵌入式 KV（RocksDB 等） | 能 | 还是要靠路由 | 折中，写放大要自己控 |

选哪种取决于一件事：你的设备会不会在网关滚动发布时重连到另一台机器上。会，就必须共享或者迁移；不会，本机内存最快。

## 四、海量连接的成本不在 accept

`accept` 本身很便宜，贵的是每条连接背后的东西：pipeline 上的 handler 对象、`ChannelOutboundBuffer`、`AttributeMap`、解码器的 cumulation。单条是 KB 量级，乘上十万就不是小数了。

**这个数必须自己压。** 压 N 条连接（真发 CONNECT、真建会话，不是空连），用 `/proc/<pid>/status` 里 `VmRSS` 的差分除以 N，同时用 `ss -s` 确认连接数确实上去了。别人文章里的"每连接 2KB"没有参考意义——pipeline 里多一个 handler 就变了，`maxBytesInMessage` 调大也会变。

几个会咬人的参数：

- `ulimit -n`：十万连接要十万个 fd，容器里默认经常还是 1024。
- `SO_BACKLOG` 写进 `option()`（监听 socket），`TCP_NODELAY` 写进 `childOption()`（每条连接）。放错层不报错，只是不生效，第 07 篇讲过这一对。
- worker 线程数默认 `2 × CPU`。连接多而每条都闲（物联网的典型形态）时够用；但容器把 CPU 限成 2 核而 `nproc` 报 16 的话，线程会开多，`PoolArena` 也跟着开多，内存白花。

**心跳是这里最大的坑。** `keepAlive` 是每条连接在 CONNECT 里自己协商的，所以一个全局的 `IdleStateHandler(readerIdleTime, ...)` 一定不对——用最大值会让短周期的设备迟迟不被判死，用最小值会把长周期的设备误杀。三个做法：

1. CONNECT 处理完之后往 pipeline 里插 `IdleStateHandler(keepAlive * 3 / 2, 0, 0)`。改 pipeline 必须在 EventLoop 线程里做（`ch.eventLoop().execute(...)`），否则会撞上正在跑的 read。
2. 每条连接只记 `lastReadNanos`，一个全局定时任务扫全表。O(N)，但十万人一秒扫一遍也就几毫秒，比十万个定时任务好管。
3. `HashedWheelTimer` 按到期时间分桶，适合连接数再上一个量级的时候。

规范的要求是：`keepAlive` 非 0 时，服务端在 1.5 倍时间内没收到**任何**控制报文就必须断开。注意是任何报文，PINGREQ 也算——PINGRESP 只是回执，不是额外的活性信号。反过来说，一个只发 PINGREQ 不发数据的连接是合法的，别拿"没有业务数据"当超时依据。

还有个细节，出问题的时候很像"内存泄漏"但其实是心跳：设备往往在同一分钟批量上线（断电恢复、固件升级后统一重连），1.5 倍 keepAlive 之后的超时也会在同一秒集中爆发。那一秒里 `writeAndFlush` 的 PINGRESP 会堆出一波，事件循环延迟跳一下，然后恢复。给检测加一点按连接散列的偏移，能把这一秒摊成几秒。

连接注册表本身也要守规矩。`clientId → Channel` 的映射在三个地方会同时动：CONNECT 时写入、`channelInactive` 时删除、同 clientId 重连时替换。三个动作都在各自的 EventLoop 线程上，所以要 `putIfAbsent` / `remove(key, channel)` 这类带值的原子操作，不能用"先 get 再 remove"——老连接迟到的 `channelInactive` 会把新连接的注册项删掉，然后这台设备就"在线但收不到指令"了。清理时也要顺手关掉被替换的老 Channel，否则它会一直挂着直到下一次读写超时。

## 五、指令下发：correlationId 和 pending map

MQTT 本身没有请求/响应。下行指令的回执要自己配对。

`packetId` 不能拿来当业务 id：它每条连接独立、只有 16 位、会被复用。正确做法是网关生成一个 `correlationId` 塞进 payload，设备回复时原样带回来：

```java
final class CommandDispatcher {
    private final Map<String, PendingCommand> pending = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> byDevice = new ConcurrentHashMap<>();
    private final HashedWheelTimer timer = new HashedWheelTimer();
    private final AtomicLong seq = new AtomicLong();

    CompletableFuture<byte[]> send(MqttSession session, String deviceId, byte[] cmd, long timeoutMs) {
        String correlationId = Long.toString(seq.incrementAndGet(), 36);
        String key = deviceId + ':' + correlationId;      // 不能只用 correlationId
        PendingCommand p = new PendingCommand(correlationId);
        pending.put(key, p);
        byDevice.computeIfAbsent(deviceId, k -> ConcurrentHashMap.newKeySet()).add(key);

        session.channel().writeAndFlush(MqttMessageBuilders.publish()
                .topicName("cmd/" + deviceId)
                .qos(MqttQoS.AT_LEAST_ONCE)
                .messageId(session.nextPacketId())
                .payload(Unpooled.wrappedBuffer(withCorrelationId(cmd, correlationId)))
                .build());

        Timeout t = timer.newTimeout(to -> p.future.completeExceptionally(
                new TimeoutException("cmd timeout: " + correlationId)), timeoutMs, TimeUnit.MILLISECONDS);
        p.future.whenComplete((r, e) -> {
            t.cancel();
            pending.remove(key);
            Set<String> keys = byDevice.get(deviceId);
            if (keys != null) {
                keys.remove(key);
            }
        });
        return p.future;
    }
}
```

四个要点：

- **别一条指令一个 `ScheduledFuture`。** 十万条待回指令就是十万个定时任务，全压在 EventLoop 的调度队列里。一个 `HashedWheelTimer` 实例，或者按 100ms 一个槽位扫 pending map，成本都是常数级。
- **设备断开时批量失败。** `channelInactive` 里按 deviceId 清 pending，别让它们一个个等满超时。这就是上面那个 `byDevice` 二级索引的用处：`pending.entrySet().removeIf(...)` 是 O(全表)，十万条 pending 时每次断开都扫一遍会明显卡事件循环。
- **重复回复要显式忽略。** 设备超时重发、或者固件自己重试，会给你两次同样的 correlationId。第二次 `complete()` 返回 false，忽略即可——但要确保忽略发生在任何副作用之前，别在回调里又写一次库。
- **payload 的所有权。** `writeAndFlush` 之后那个 `MqttPublishMessage` 就被编码器释放了，正是第二节那个坑。要在超时后重发，写之前 `retainedDuplicate()`。

## 六、批量落库：把 ack 推到写成功之后

回到开头那个问题。三种 ack 时机的取舍：

| 方案 | ack 时机 | 延迟 | 丢数据窗口 |
| --- | --- | --- | --- |
| 逐条同步写库 | 写成功之后 | = DB 往返 | 无，DB 挂了就不 ack，设备重发 |
| 有界队列 + 批量 | 整批 flush 成功之后 | 加一个批量等待 | 无，但设备等得更久 |
| 先 ack 后落库 | 入队即 ack | 最短 | 进程崩溃就丢 |

第三种在"丢几条无所谓"的高频遥测场景是合理的工程选择，但它不该是默认值——默认值一旦是它，就没人再回来改。

第二种的骨架大概这样，关键在**队列有界**和**整批语义**：

```java
final class BatchingPersister {
    private final BlockingQueue<Row> queue = new ArrayBlockingQueue<>(50_000);

    CompletableFuture<Void> persist(String deviceId, byte[] payload) {
        CompletableFuture<Void> done = new CompletableFuture<>();
        if (!queue.offer(new Row(deviceId, payload, done))) {
            done.completeExceptionally(new RejectedExecutionException("buffer full"));
        }
        return done;
    }

    void start() {                        // 单线程消费，攒 500 条或 50ms 就 flush
        Thread t = new Thread(() -> {
            List<Row> batch = new ArrayList<>(500);
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Row first = queue.poll(50, TimeUnit.MILLISECONDS);
                    if (first != null) {
                        batch.add(first);
                        queue.drainTo(batch, 499);
                    }
                    if (!batch.isEmpty()) {
                        flush(batch);     // 整批成功才 complete；失败整批重试
                        batch.clear();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }, "mqtt-persist");
        t.setDaemon(true);
        t.start();
    }
}
```

三件事必须一起做，缺一个就不成立：

1. **队列有界，满了就拒绝。** 拒绝的后果是 `ctx.close()`——设备重连后重发。无界队列看起来"更稳"，实际是把 OOM 推迟到内存最紧张的那一刻，而且推迟期间所有连接的延迟一起变差。
2. **整批成功才 ack，整批失败整批重试。** 部分成功的话重试会重复写入，所以幂等键是必需的：`deviceId + 设备侧消息 id` 最稳；只用 `packetId` 不行，会话重启后它会重用。
3. **不要在 `channelRead` 里做 JDBC。** `whenComplete` 的回调跑在完成它的线程上——这里是持久化线程，`ctx.writeAndFlush` 会被 Netty 自动 marshal 回 EventLoop，安全；但如果你把 `jdbcTemplate.update()` 直接写进 `channelRead`，整条 EventLoop 就被一条 SQL 卡住了，同线程上另外几千条连接一起停摆。这件事的排查方法在第 18 篇展开，但设计上现在就得避开。

批量落库这条路自己也要有指标，否则"延迟涨了"你分不清是 DB 慢还是批次攒不起来：队列深度（`queue.size()`）、每批的条数与耗时、拒绝次数。拒绝次数是关键的一个——它一涨，说明下游已经跟不上了，接下来就是设备重连风暴；等 `ctx.close()` 的日志刷屏再去看就晚了。队列深度和批大小是那种"平时没人看，出事时唯一能解释因果"的量，值得跟连接数放在同一块面板上。

## 收尾

这条链路上没有哪一步是"配对了就完事"的：解码器的 `maxBytesInMessage` 决定什么报文会被静默丢弃，ack 的时机决定 QoS 1 到底是不是至少一次，`sessionPresent` 决定设备还会不会重订阅，队列的边界决定高峰期是关连接还是吃内存。四个决定互相牵制——把批量窗口拉长能提吞吐，但 ack 变慢会让设备重发变多，重复又压到幂等上。

所以这套东西上线前要能回答一个问题：**你怎么知道它现在是对的？** 不是"能连上"，是"半包解得出、堆外不涨、事件循环不堵、少掉的那几条到底丢在哪一段"。

---

_Netty 系列 16｜基于 Netty 4.1.x_
