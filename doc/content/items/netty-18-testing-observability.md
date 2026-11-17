# 测试与可观测性：怎么证明这条 pipeline 是对的

> 标签：Netty、测试、可观测性

如果你的单测是 `writeInbound(一整条报文)` 一次喂完，那它永远发现不了半包问题——真机上这条报文会被 TCP 切成两段，第一段进来时解码器什么都不产出，第二段进来才拼出消息。`EmbeddedChannel` 能测的东西比大多数人用的多，前提是别把"一整条"当成输入的基本单位。

这篇文章分两半：怎么在进程内把编解码和处理器测到可复现，以及上线之后靠哪几个数判断它是不是还正常。所有代码都在这台机器上编译运行过（Netty 4.1.135、JDK 17、JUnit 5.12），不是照着文档拼的。

## 一、EmbeddedChannel：按字节喂，而不是按报文喂

先记住几个方法的真实行为，很多坑都出在对它们的预期上：

| 方法 | 做什么 | 容易误解的地方 |
| --- | --- | --- |
| `writeInbound(Object...)` | 模拟入站字节流入 pipeline | 参数是 `Object`，你传 `ByteBuf` 还是 `MqttMessage` 决定了测的是哪一层 |
| `readInbound()` | 取下游产出的消息 | 取出的是引用计数对象，谁取谁 `release` |
| `writeOutbound` / `readOutbound` | 反方向的写入与观察 | pipeline 里挂了编码器时，`readOutbound` 拿到的是 `ByteBuf`，不是消息对象 |
| `finishAndReleaseAll()` | 关闭并释放残留 | 返回 `true` 表示还有没读走的消息 |
| `runPendingTasks()` | 跑完事件循环队列里的任务 | 异步回调什么时候生效，靠它推进 |
| `advanceTimeBy(long, TimeUnit)` | 推进虚拟时钟 | 对 `IdleStateHandler` 不生效，见本节末尾 |

下面这四条用例放在同一个类里，跑起来是 4/4 绿：

```java
class MqttCodecTest {

    /** 用编码器造真实字节，避免手写十六进制 */
    private static ByteBuf wire(MqttMessage msg) {
        EmbeddedChannel enc = new EmbeddedChannel(MqttEncoder.INSTANCE);   // 构造器私有，只有 INSTANCE
        assertTrue(enc.writeOutbound(msg));
        ByteBuf out = enc.readOutbound();
        enc.finishAndReleaseAll();
        return out;
    }

    @Test
    void publishSplitAcrossThreeReads() {
        ByteBuf src = wire(MqttMessageBuilders.publish()
                .topicName("dev/1024/up").qos(MqttQoS.AT_LEAST_ONCE).messageId(7)
                .payload(Unpooled.copiedBuffer("{\"t\":26.5}", StandardCharsets.UTF_8)).build());
        int total = src.readableBytes();
        EmbeddedChannel ch = new EmbeddedChannel(new MqttDecoder());

        ch.writeInbound(src.readRetainedSlice(1));                 // 只有固定头
        assertNull(ch.readInbound(), "固定头不完整时不能产出消息");

        ch.writeInbound(src.readRetainedSlice(total / 2));          // 头 + 半个包体
        assertNull(ch.readInbound());

        ch.writeInbound(src.readRetainedSlice(src.readableBytes()));
        MqttPublishMessage msg = ch.readInbound();
        assertEquals("dev/1024/up", msg.variableHeader().topicName());
        assertEquals(7, msg.variableHeader().packetId());
        assertEquals("{\"t\":26.5}", msg.payload().toString(StandardCharsets.UTF_8));

        msg.release();
        src.release();
        assertFalse(ch.finishAndReleaseAll(), "还有未消费的消息，说明用例没断干净");
    }

    @Test
    void twoPublishesInOneRead() {                                 // 粘包
        EmbeddedChannel ch = new EmbeddedChannel(new MqttDecoder());
        ch.writeInbound(Unpooled.wrappedBuffer(
                wire(publishQos1("t/a", 1, "A")),
                wire(publishQos1("t/b", 2, "BB"))));
        assertEquals("t/a", ((MqttPublishMessage) ch.readInbound()).variableHeader().topicName());
        assertEquals("t/b", ((MqttPublishMessage) ch.readInbound()).variableHeader().topicName());
        ch.finishAndReleaseAll();
    }

    @Test
    void oversizedPublishYieldsInvalidMessage() {
        byte[] body = new byte[9000];                               // 超过默认 maxBytesInMessage = 8092
        EmbeddedChannel ch = new EmbeddedChannel(new MqttDecoder());
        ch.writeInbound(wire(MqttMessageBuilders.publish()
                .topicName("dev/1024/up").qos(MqttQoS.AT_MOST_ONCE).messageId(0)
                .payload(Unpooled.wrappedBuffer(body)).build()));    // 不抛异常

        MqttMessage bad = ch.readInbound();
        assertTrue(bad.decoderResult().isFailure());
        assertTrue(bad.decoderResult().cause() instanceof TooLongFrameException);

        ch.writeInbound(wire(publishQos1("t/c", 3, "C")));           // 解码器已进 BAD_MESSAGE
        assertNull(ch.readInbound());
        ch.finishAndReleaseAll();
    }

    @Test
    void pubAckOnlyAfterPersist() {
        CompletableFuture<Void> persisted = new CompletableFuture<>();
        // 不挂 MqttEncoder：直接断言 handler 写出的 MqttMessage
        EmbeddedChannel ch = new EmbeddedChannel(
                new MqttDecoder(), new PersistThenAckHandler((topic, payload) -> persisted));

        ch.writeInbound(wire(publishQos1("dev/1024/up", 9, "{\"t\":1}")));
        assertNull(ch.readOutbound(), "落库没完成就不该有 PUBACK");

        persisted.complete(null);
        ch.runPendingTasks();
        MqttMessage ack = ch.readOutbound();
        assertEquals(MqttMessageType.PUBACK, ack.fixedHeader().messageType());
        assertEquals(9, ((MqttMessageIdVariableHeader) ack.variableHeader()).messageId());
        ch.finishAndReleaseAll();
    }

    private static MqttMessage publishQos1(String topic, int packetId, String payload) {
        return MqttMessageBuilders.publish()
                .topicName(topic).qos(MqttQoS.AT_LEAST_ONCE).messageId(packetId)
                .payload(Unpooled.copiedBuffer(payload, StandardCharsets.UTF_8)).build();
    }
}
```

`PersistThenAckHandler` 就是被测的那个处理器，它做两件互相牵连的事：把 payload 拷成 `byte[]`（不把 `ByteBuf` 带出 EventLoop），以及**落库成功之后**才回 PUBACK。

```java
interface Persister {
    CompletableFuture<Void> persist(String topic, byte[] payload);
}

static final class PersistThenAckHandler extends ChannelInboundHandlerAdapter {
    private final Persister persister;

    PersistThenAckHandler(Persister persister) {
        this.persister = persister;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        if (!(msg instanceof MqttPublishMessage pub)) {
            ctx.fireChannelRead(msg);
            return;
        }
        try {
            if (pub.decoderResult().isFailure()) {
                ctx.close();                       // 解不出来的连接留着只会更糟
                return;
            }
            int packetId = pub.variableHeader().packetId();
            MqttQoS qos = pub.fixedHeader().qosLevel();
            byte[] bytes = ByteBufUtil.getBytes(pub.payload());
            persister.persist(pub.variableHeader().topicName(), bytes).whenComplete((v, err) -> {
                if (err != null) { ctx.close(); return; }
                if (qos == MqttQoS.AT_LEAST_ONCE) {
                    ctx.writeAndFlush(MqttMessageBuilders.pubAck().packetId(packetId).build());
                }
            });
        } finally {
            pub.release();                         // MqttPublishMessage 是引用计数的
        }
    }
}
```

三个我实际踩到的坑，写在这里省你半小时：

1. **`MqttEncoder` new 不出来。** 构造函数是私有的，只能 `MqttEncoder.INSTANCE`；它是 `@Sharable`，放进所有测试的 pipeline 都没问题。第一版我写 `new MqttEncoder()`，编译期就报 `has private access`。
2. **pipeline 里有编码器时，`readOutbound()` 返回的是 `ByteBuf`。** 我一开始断言 `MqttMessage ack = ch.readOutbound()`，运行期 `ClassCastException: PooledUnsafeDirectByteBuf cannot be cast to MqttMessage`。要么把编码器从测试 pipeline 里拿掉、断言消息对象，要么留着它、断言字节（第一个字节 `0x40` 就是 PUBACK）。
3. **`finishAndReleaseAll()` 的返回值是断言，不是收尾动作。** 它返回 `true` 意味着还有消息躺在队列里没人读——多产出了一条，或者断言的条数少了一个。把它写进 `assertFalse`，比事后靠 LEAK 日志发现"少读了一条"便宜得多。

最后说时序。`advanceTimeBy(long, TimeUnit)` 看上去就是给 `IdleStateHandler` 准备的，我在 4.1.135 上试了：推进 20 秒、再 `runScheduledPendingTasks()`，`IdleStateEvent` 就是不出现（换成真实 `Thread.sleep(1300)` 配 1 秒的空闲阈值也一样不出现）。与其跟框架的时钟较劲，不如把这个判定从 handler 里抽出来：

```java
static boolean isReadIdle(long lastReadNanos, long nowNanos, int keepAliveSeconds) {
    return keepAliveSeconds > 0 && nowNanos - lastReadNanos > keepAliveSeconds * 1_500_000_000L;
}
```

handler 只负责在 `channelRead` 里更新 `lastReadNanos`，判定逻辑变成纯函数，边界（恰好 1.5 倍、keepAlive=0 表示不检测）都能用普通单测覆盖。时序类逻辑最值得这样拆——它们的 bug 几乎全在边界上，而边界不需要真等 90 秒。

也得说清 `EmbeddedChannel` 测不了什么，免得把信心放错地方。它没有真实的 socket：没有 TCP 窗口、没有 `ChannelOutboundBuffer` 攒够多少字节才真正 write 的时序、没有对端读得慢带来的水位线行为。`writeOutbound` 只是把对象交给链尾然后记下来，所以"压测时写缓冲爆了"这类问题在它里面永远复现不了。`SslHandler` 在里面也只能跑加解密，拿不到真实的握手往返。至于 `FileRegion` 那条零拷贝路径，它的收益本身就在内核态，`EmbeddedChannel` 里根本没有那个"态"。

所以边界大概是：**编解码、路由、状态机、ack 时机，用 `EmbeddedChannel`；吞吐、延迟、背压、连接数，只能压测或线上观察。** 把这两类混在一起，最容易出现的后果是用单测的绿色去证明上线没问题。

## 二、四个指标：连接、堆外、积压、延迟

`EmbeddedChannel` 管的是"逻辑对不对"，线上管的是"现在正常吗"。四个量够用了：

| 指标 | 从哪拿 | 正常形状 | 异常形状 |
| --- | --- | --- | --- |
| 连接数 | `ChannelGroup.size()` | 白天缓升、夜间回落，锯齿平滑 | 直角拉升后长时间不掉；或锯齿状反复上下（重连风暴） |
| 堆外占用 | `PooledByteBufAllocator.metric().usedDirectMemory()` | 随连接数同向变化，有平台期 | 与连接数脱钩、单调上涨 |
| 未释放分配数 | `directArenas()` 的 `numActiveAllocations` 求和 | 波动，均值稳定 | 只增不减，或阶梯式上台阶 |
| 每 EventLoop 延迟 | 自己排一个 100ms 定时任务量偏差 | 亚毫秒到几毫秒 | 尖峰到几百毫秒，且和 P99 上升同步 |

采集代码可以直接挂到 Spring Boot 的 `MeterRegistry` 上（Micrometer 1.15 实测可用）：

```java
public final class NettyGatewayMetrics implements MeterBinder {
    private final ChannelGroup channels;
    private final Iterable<EventExecutor> loops;

    public NettyGatewayMetrics(ChannelGroup channels, Iterable<EventExecutor> loops) {
        this.channels = channels;
        this.loops = loops;
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder("mqtt.connections", channels, g -> g.size()).register(registry);

        Gauge.builder("netty.direct.used.bytes", PlatformDependent::usedDirectMemory)
                .description("PlatformDependent.usedDirectMemory()；-1 表示该 JVM 下 Netty 不记账")
                .register(registry);

        PooledByteBufAllocatorMetric alloc = PooledByteBufAllocator.DEFAULT.metric();
        Gauge.builder("netty.pool.used.direct.bytes", alloc, m -> m.usedDirectMemory()).register(registry);
        Gauge.builder("netty.pool.active.allocations", alloc,
                m -> m.directArenas().stream().mapToLong(PoolArenaMetric::numActiveAllocations).sum())
                .register(registry);

        int index = 0;
        for (EventExecutor loop : loops) {
            String id = String.valueOf(index++);
            Gauge.builder("netty.eventloop.pending.tasks", loop, NettyGatewayMetrics::pendingTasks)
                    .tag("loop", id).register(registry);

            EventLoopLagProbe probe = new EventLoopLagProbe(loop, 100);
            Gauge.builder("netty.eventloop.lag.ms", probe, EventLoopLagProbe::lagMillis)
                    .tag("loop", id).register(registry);
            Gauge.builder("netty.eventloop.lag.max.ms", probe, EventLoopLagProbe::windowMaxMillis)
                    .tag("loop", id).description("最近 10 秒的最大延迟").register(registry);
        }
    }

    private static double pendingTasks(EventExecutor loop) {
        // pendingTasks() 在 SingleThreadEventExecutor 上，EventExecutor 接口里没有
        return loop instanceof SingleThreadEventExecutor e ? e.pendingTasks() : Double.NaN;
    }
}
```

`EventLoopLagProbe` 就是一个自排队的定时任务，量"我应该几点跑"和"实际几点跑"的差：

```java
static final class EventLoopLagProbe implements Runnable {
    private final long intervalNanos;
    private final AtomicLong lagNanos = new AtomicLong();
    private final AtomicLong windowMaxNanos = new AtomicLong();
    private final AtomicLong ticks = new AtomicLong();
    private volatile long lastNanos;

    EventLoopLagProbe(EventExecutor loop, long intervalMillis) {
        this.intervalNanos = TimeUnit.MILLISECONDS.toNanos(intervalMillis);
        loop.execute(() -> {
            lastNanos = System.nanoTime();
            loop.scheduleAtFixedRate(this, intervalMillis, intervalMillis, TimeUnit.MILLISECONDS);
        });
    }

    @Override
    public void run() {
        long now = System.nanoTime();
        long lag = Math.max(now - lastNanos - intervalNanos, 0L);
        lastNanos = now;
        lagNanos.set(lag);
        windowMaxNanos.accumulateAndGet(lag, Math::max);
        if (ticks.incrementAndGet() % 100 == 0) {
            windowMaxNanos.set(lag);           // 100 个 tick，重置一次窗口
        }
    }

    double lagMillis() { return lagNanos.get() / 1_000_000.0; }
    double windowMaxMillis() { return windowMaxNanos.get() / 1_000_000.0; }
}
```

![四个必须能看到的量：连接、内存、线程、业务](assets/netty-18-metrics.svg)

三个实测出来的注意点，都会直接影响你信不信这个面板：

- **`PlatformDependent.usedDirectMemory()` 可能是 `-1`。** 这台机器上（JDK 17，`useDirectBufferNoCleaner=false`）它一直返回 `-1`，分配了 1MB 也不变。第 05 篇建议监控这个量，这是对的，但有个前提：Netty 走了自己管理的、不用 cleaner 的分配路径。走不到这条路时，把它换成 `metric().usedDirectMemory()`，或者用 `-XX:NativeMemoryTracking=summary` 加 `jcmd <pid> VM.native_memory` 看 `Other` 段。
- **`chunkSize()` 在 4.1.135 上是 4194304（4MB）。** 第 05 篇按 16MB 讲 chunk，那是 `pageSize 8KB × 2^11` 的算法；这一版 `maxOrder` 默认是 9，`8KB × 2^9` 就是 4MB。默认值随小版本和 `pageSize/maxOrder` 变，别拿文章里的数当基准，`metric().chunkSize()` 打一个出来最省事。这个数不大，但它决定了"多占了一个 chunk"是多大的事。
- **只留当前 lag 会漏掉尖峰。** 我故意在一个 EventLoop 上跑了 300ms 忙循环：下一个 tick 的当前值已经落回 0.3ms，窗口最大值留住了 253.8ms。如果面板只有当前值，你会在事后复盘时看到一条平线，然后开始怀疑监控本身。

还有个口径问题值得提前定下来：连接数这类"此刻有多少"用 Gauge，accept 次数这类"发生了什么"用 Counter，两者不要互相换算。用 Gauge 一秒钟采一次再去差分算速率，看起来省事，实际上漏采一次就会算出一个负增长或者翻倍的速率，报警会跟着抖。要不要"每秒新建连接数"，就在 accept 的地方加个 `counter.increment()`，成本比事后补偿低得多。

## 三、五类故障的定位路径

排查的第一步不是猜原因，是确定"哪一层"。下面五类是长连接网关里最有代表性的：

| 现象 | 在哪一层 | 为什么 | 先看什么 |
| --- | --- | --- | --- |
| RSS 涨、堆 dump 正常、没到 `MaxDirectMemorySize` | 内存层（ByteBuf 引用计数） | 某个 handler 少一次 `release`，或把 `ByteBuf` 存进业务对象长期持有 | LEAK 日志的 `Created at`；`numActiveAllocations` 曲线 |
| 所有连接的延迟一起变差、心跳批量掉线 | 线程层（EventLoop） | `channelRead` 里做了同步 JDBC、读文件、大 JSON、同步刷盘日志 | lag 尖峰；`jstack` 里 `nioEventLoop` 的栈 |
| 连接数直角拉升、fd 打满 | 接入层 / 内核 | 客户端没有重连退避，或半开连接堆积、backlog 溢出 | `ss -s`；`ss -ltn` 的 `Send-Q`；`SYN_RECV` 计数 |
| `TIME_WAIT` 几万条、本地端口不够用 | 内核层 | 我们主动关连接，而且是短连接 | `ss -tan state time-wait \| wc -l`；谁在主动 close |
| 第一条报文正常，之后全部错位或报错 | 解码层 | `lengthAdjustment` / `initialBytesToStrip` 配错，或解码器进了 `BAD_MESSAGE` 还在用 | 按字节喂的 `EmbeddedChannel` 用例；`tcpdump` 原始字节 |

![先定层，再定原因：现象 → 在哪一层 → 证据](assets/netty-18-fault-layers.svg)

每条再补一句"怎么验证"，因为现象只说明方向，验证才定案：

**堆外泄漏。** `numActiveAllocations` 只增不减是强信号，但定案要看 LEAK 日志：`LEAK: ByteBuf.release() was not called before it's garbage-collected`，往下找 `Created at` 里第一个出现在你自己包名下的栈，那就是漏点。生产开 `simple`（默认，约 1% 采样），预发开 `advanced`，`paranoid` 只在本机——它每个 buffer 都追，吞吐掉一个量级。如果连 LEAK 都没有，而 RSS 还是涨，那就先别急着怪 Netty：用 NMT 的 `Internal` / `Other` 段和线程栈数对一下，可能是线程或 `MappedByteBuffer`。

**EventLoop 阻塞。** 特征是"所有连接同时变差"，而不是某几个。验证：`jstack` 连打三次，看同一个 `nioEventLoopGroup-*-*` 线程是不是每次都停在你的某个方法里；同时看 lag 的窗口最大值有没有和业务延迟的 P99 同起同落。常见触发点比想象的朴素——一条慢 SQL、一次 `Files.readAllBytes`、一个 `synchronized` 的本地缓存、甚至同步 appender 写满磁盘。这类问题不需要压测就能复现：在 handler 里 `Thread.sleep` 200ms，然后看 P99 会不会从 5ms 变成 200ms。

**连接暴涨。** 先分清是"新设备"还是"老设备在重连"。`ss -s` 看 `TCP: inuse` 和 `orphaned`；`ss -ltn` 里监听 socket 的 `Send-Q` 是 accept 队列长度，它逼近 `SO_BACKLOG` 说明 accept 跟不上（worker 被别的事占住了，不是连接太多）。如果是重连，检查设备侧有没有退避：断了立刻重连、几百台一起重连，会让峰值比稳态高一个量级，而且会持续到你把某个共享资源（比如鉴权服务）打挂为止。

**TIME_WAIT。** 它不是 bug，是主动关闭方正常停留的 2×MSL。有问题的是数量：`ss -tan state time-wait | wc -l` 上万，且 `ss -tan` 里本地端口集中在一个区间，说明短连接太多。验证"谁在主动关"用抓包看谁先发 FIN。解决方向是改设计（长连接、连接池），不是先调 `tcp_tw_reuse`——后者只在特定条件下可用，把问题挪到别处而已。

**半包错乱。** 这类最有欺骗性：第一条对，第二条开始错，看起来像"对端发错了"。第 06 篇讲过的 `lengthAdjustment` 是一类原因，另一类更隐蔽——解码器已经进了 `BAD_MESSAGE`（比如某条报文超了 `maxBytesInMessage`），后续所有报文都解不出来，而你的 handler 只是"没收到消息"。验证方法就是本文第一节那四个用例：把真实报文按 1 字节、一半、全部三次喂进去，错位会在单测里立刻暴露，不用等联调。

这五类的排查顺序其实是一样的：先确认"是我这一侧还是对端"，再确认"是应用层还是内核层"，最后才去猜代码。跳过前两步直接看代码，最常见的结局是在一个完全正确的 handler 里改了半天。而区分应用层和内核层有一个很便宜的办法：`ss` 看队列。`Recv-Q` 不为 0 是应用没在读（EventLoop 堵了），`Send-Q` 不为 0 是对端没在读（背压），两个都是 0 而业务还是慢，才轮到代码。

## 四、工具：什么时候该用哪个

工具不是越多越好，是"证据链"要完整：内核看到了什么、应用看到了什么、字节流里到底是什么。

- **`tcpdump` + Wireshark**：只在应用层日志和对端说法冲突时用，别当成常规手段。`tcpdump -i any -nn -s0 -w /tmp/mqtt.pcap 'tcp port 1883'`，`-s0` 别省（默认 snaplen 会截断，截断后 Wireshark 会告诉你"packet size limited"，你就得重抓）。Wireshark 的 MQTT 解析器只对 1883 端口自动生效，自定义端口要 `Decode As`。真正救命的功能是 Follow TCP Stream——它把字节按方向拼回去，能直接看到"对端是不是真的发了完整的 CONNECT"。
- **`ss`**：比 `netstat` 快，而且能看到队列。`ss -s` 看总量，`ss -ltn` 看 accept 队列，`ss -tan state time-wait` 看 TIME_WAIT，`ss -tnp 'sport = :1883'` 看每条连接的收发队列。`Recv-Q` 长期不为 0 说明应用没在读（EventLoop 被堵了），`Send-Q` 长期不为 0 说明对端没在读。
- **arthas**：线上不方便重启时用它。`thread -n 3` 找出最忙的三个线程（阻塞问题通常一眼就能看到），`thread <id>` 看完整栈，`trace com.example.GatewayHandler channelRead` 看单次调用耗时，`watch` 看入参。注意 `trace` 有开销，抓几十次就 `stop`，别挂着过夜。
- **LEAK 日志**：它不是"开了就有用"，得能被检索。默认输出到 Netty 自己的 logger，很多项目的日志配置把 `io.netty` 设成 WARN 以上就把它滤掉了——恰好 LEAK 是 ERROR 级别，还不至于丢；但如果你的日志采样/限流把同名日志合并了，就真丢了。上线前确认一条 LEAK 能在日志平台里搜到。

还有一个不属于工具、但比工具更省时间的习惯：给每一条设备报文带上可追踪的 id（第 16 篇那个 `correlationId`），在 `channelRead` 入口、入队、落库、回 ack 四个位置各打一条带同一个 id 的日志。设备厂商说"我发了你没回"的时候，你不需要抓包，只要按 id 搜四条日志，就能确定断在哪一段：入口没有说明报文没到，入队有而落库没有说明卡在队列或 DB，四条都有说明 ack 发出去后丢在链路上。抓包是最后手段，日志顺序能定位的不要上抓包。

## 五、最低配置

如果一个网关只允许配五项，我会选这五个：

1. 连接数，和"每 EventLoop 的窗口最大延迟"放在同一块面板上——两者的关系能解释大部分"变慢"。
2. 堆外占用，`usedDirectMemory` 是 `-1` 时自动退到 `pool.used.direct` + `active.allocations`，别让面板显示空白。
3. 落库队列深度和拒绝次数（第 16 篇那条链路），它们是"下游跟不上"最早出现的信号。
4. 随时能在一台机器上抓 60 秒包的能力，包括磁盘空间和权限。
5. 一组按字节喂的编解码用例，在 CI 里跑，不依赖网络。

这五项没有一个需要新组件，全是现有东西的开关。它们不能保证不出问题，但能保证出问题时你有证据，而不是只有一句"刚才好像卡了一下"。

---

_Netty 系列 18｜基于 Netty 4.1.x_
