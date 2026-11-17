# 长连接推送系统：从 ChannelGroup 到百万连接的资源账

> 标签：Netty、IM、长连接

RPC 是"我问你答"，推送是"我想找你"。这两件事在 Netty 上的差别比听起来大得多：RPC 的调用方天然持有 `Channel` 引用，推送系统得先回答"这个人在哪台机器的哪条连接上"。而一旦连接数上了规模，问题会从"怎么找到他"变成三个更硬的账：

- 一条消息要发给十万个人，遍历十万个 `Channel` 需要多久，跑在哪个线程上；
- 客户端明明在线，消息却没收到——TCP 说字节到了，但你的业务处理了吗；
- 一百万条连接，光内核缓冲区要吃掉多少内存，`ulimit` 和 `somaxconn` 该调到多少。

下面按这三个问题走。第一、二个有明确的做法，第三个只有估算方法和调参清单——没有实测数字，因为每台机器的内核版本、网卡、流量模型都不一样，抄别人的数字比不抄更危险。

## 一、ChannelGroup 不是广播的终点

Netty 自带 `ChannelGroup`，它确实解决了最基础的问题：批量写、连接关闭后自动出组。

```java
ChannelGroup all = new DefaultChannelGroup(GlobalEventExecutor.INSTANCE);

// 新连接进来
all.add(ctx.channel());

// 广播：内部对每个 channel 做 retainedDuplicate，最后 release 原始 msg
ChannelGroupFuture f = all.writeAndFlush(frame);
```

两个机制值得知道，否则容易用错：

**引用计数是安全的。** `DefaultChannelGroup.write` 对每个 `Channel` 调 `safeDuplicate(message)`，`ByteBuf` 走 `retainedDuplicate()`，引用计数 +1；遍历结束后再 `release` 原始消息。所以把同一个 `ByteBuf` 广播给一万个连接不会 double free。但这意味着那一万个引用指向**同一块内存**，在所有 channel 都 flush 完之前这块内存不能回收——广播大包时，一个 1MB 的帧在内存里只占 1MB，这是它相对"给每个连接拷一份"的优势。

**遍历发生在调用线程上。** 这是它的天花板。`write` 内部是一个 `for` 循环，每个 channel 一次 `write` 调用（内部再投递到各自的 EventLoop），还要往 `LinkedHashMap` 里塞一万个 future。十万连接的一次广播，调用线程要在循环里待上几十毫秒，如果这个线程本身是某个 EventLoop，那个 loop 上挂着的所有连接一起卡住。

百万连接场景下的做法是**按 EventLoop 分片**：

```java
// 每个 EventLoop 一个子组，广播任务提交到各自的 loop 线程里遍历
public final class ShardedBroadcaster {
    private final Map<EventExecutor, ChannelGroup> shards = new ConcurrentHashMap<>();

    ChannelGroup shardOf(Channel ch) {
        return shards.computeIfAbsent(ch.eventLoop(),
                e -> new DefaultChannelGroup(e));   // 用自己的 executor，future 也在本 loop 上完成
    }

    public void broadcast(ByteBuf frame) {
        for (ChannelGroup g : shards.values()) {
            g.writeAndFlush(frame.retainedDuplicate());   // 每个分片一份引用
        }
        frame.release();
    }
}
```

这样每个 loop 只遍历自己那几千个连接，总耗时被摊到 N 个核上。调用方只做 N 次投递，不关心分片内部有多少连接。代价是**分片之间不保证顺序**——同一个用户如果有多端连在不同 loop 上，收到广播的先后可能不一致，需要客户端按 `seq` 重排。

`ChannelGroup` 之外还得有一张用户索引，因为大多数推送的目标是"某个人"而不是"所有人"：

```java
public final class SessionRegistry {
    private static final AttributeKey<String> UID = AttributeKey.valueOf("uid");
    private static final AttributeKey<String> DEV = AttributeKey.valueOf("device");

    // uid → 该用户的所有连接（多端）
    private final ConcurrentMap<String, Set<Channel>> byUser = new ConcurrentHashMap<>();

    public void bind(String uid, String device, Channel ch) {
        if (!ch.isActive()) {                     // 重连竞态：注册时连接可能已经关了
            return;
        }
        ch.attr(UID).set(uid);
        ch.attr(DEV).set(device);
        byUser.compute(uid, (k, set) -> {
            Set<Channel> s = set == null ? ConcurrentHashMap.newKeySet() : set;
            s.add(ch);
            return s;
        });
        ch.closeFuture().addListener(f -> unbind(uid, ch));   // 唯一可靠的解绑点
    }

    private void unbind(String uid, Channel ch) {
        byUser.computeIfPresent(uid, (k, s) -> {
            s.remove(ch);
            return s.isEmpty() ? null : s;         // 空集合顺手删掉，否则 map 只增不减
        });
    }

    public Set<Channel> of(String uid) {
        return byUser.getOrDefault(uid, Set.of());
    }
}
```

两个细节。一是 `closeFuture()` 的行为比想象中宽松：注册 listener 时如果连接已经关闭，未完成的 future 会立刻在调用线程上执行回调，所以不存在"晚注册一步就永远解绑不掉"的问题——`bind` 开头那个 `isActive()` 只是省掉一次无用功，不是正确性的保证。二是 `computeIfPresent` 里返回 `null` 删除整条记录：一百万个用户里大部分时间离线，空集合不清会慢慢吃满堆，而且这个泄漏没有任何报错，只在某天 OOM 时才暴露出来。

## 二、多端登录：踢人比登录难

同一个账号在三台设备上登录，策略无非三种：新登录踢掉旧连接、按设备类型共存（手机 + Web + Pad）、完全不踢。策略本身是产品决定，工程上难的是**踢得干净**。

```java
private void kick(Channel old, String reason) {
    old.writeAndFlush(new KickFrame(reason))
       .addListener(ChannelFutureListener.CLOSE);   // 先发帧，再关连接
}
```

顺序不能反。直接 `old.close()`，客户端只能看到 EOF，拿不到"你被顶号了"这个原因，于是它按网络异常处理——立刻重连、抢回会话、再被踢，形成两台设备互踢的死循环。这个故障在监控上表现为"某账号每分钟重连几十次"，非常好认。

正确做法是发一个带原因的踢下线帧，客户端收到后进"被动登出"状态，不做自动重连；如果业务要求自动重连（比如另一台设备只是短暂登录），就在帧里带一个 `retryAfterMs`，客户端按这个值退避。

顶号还有一个并发窗口：同一账号两台设备同时登录，两个线程都读到"当前没有连接"，然后都插入。用 `compute` 做原子替换：

```java
byUser.compute(uid, (k, set) -> {
    if (set != null) {
        set.forEach(c -> kick(c, "KICKED_BY_NEW_LOGIN"));
    }
    Set<Channel> s = ConcurrentHashMap.newKeySet();
    s.add(newChannel);
    return s;
});
```

注意 `kick` 里只是 `writeAndFlush`，真正的 `close` 在 listener 回调里发生——所以这个 `compute` 里还在改 `byUser` 的时候，被踢的连接可能刚好触发 `unbind`。`unbind` 用 `computeIfPresent` + `s.remove(ch)`，和这里的新集合是两个不同对象，不会误删新连接。**如果你把 `unbind` 写成 `byUser.remove(uid)`，就会在顶号瞬间把刚建好的新连接索引删掉**——用户明明连着，服务端认为他离线。这是这类系统里最经典的一个 bug。

## 三、消息不丢：seq、ACK、重发、去重

TCP 保证"字节按序到达"，不保证"你的业务处理过"。中间有四个断点：服务端写完但进程崩了、客户端收到但处理前崩了、连接假死（NAT 表项还在，实际链路已断）、客户端处理了但落库失败。

![一条下行消息的四道保险](assets/netty-13-reliable.svg)

所以要在应用层再造一遍可靠性。四个零件：

**seq**：每个用户一条下行序号，单调递增，服务端发消息时分配。它是"客户端收到哪儿了"的唯一进度表示。

**ACK**：客户端处理成功后回 `ACK(seq)`。用累积确认——回 `ACK(100)` 表示 100 及以前的都收到了，服务端可以把 100 之前的从待确认队列里一次性删掉。逐条确认在群消息场景下会把上行流量放大好几倍。

**重发**：未确认队列 + 定时扫描。

```java
// 每条连接一个待确认队列，或者按 uid 存（多端时取最小 ACK）
private final ConcurrentMap<String, Deque<Outbound>> unacked = new ConcurrentHashMap<>();

void onSent(String uid, long seq, RpcFrame f) {
    Deque<Outbound> q = unacked.computeIfAbsent(uid, k -> new ConcurrentLinkedDeque<>());
    if (counterOf(uid).incrementAndGet() >= MAX_UNACKED) {   // 别用 size()：CLD 的 size 是 O(n)
        kick(session, "TOO_SLOW");       // 和写水位线一个道理：宁可断开，也不无限缓冲
        return;
    }
    q.addLast(new Outbound(seq, f, System.currentTimeMillis()));
}

void onAck(String uid, long seq) {
    Deque<Outbound> q = unacked.get(uid);
    if (q == null) {
        return;
    }
    while (!q.isEmpty() && q.peekFirst().seq() <= seq) {
        q.pollFirst();                        // 累积确认，一次性清掉
    }
    if (q.isEmpty()) {
        unacked.remove(uid);                  // 空队列要删，否则 map 跟着用户数涨
    }
}
```

扫描线程每 1~2 秒跑一次，对超时未确认的条目按 `1s / 2s / 4s` 退避重发，三次还没 ACK 就转离线消息、断开连接。**重发必须复用同一个 `msgId`**，否则客户端没法去重。

**去重**：客户端按 `msgId` 去重，不是按 `seq`。`seq` 只在一条会话内单调，重连、换网关、走离线补投之后可能重新分配或跳号；`msgId` 是全局唯一且不变的，同一条消息不管是实时推送还是离线补拉到达，都是同一个值。实现上是最近 N 条的 LRU 集合，N 取"一个重发窗口内可能到达的消息数"再留几倍余量。上行方向（客户端发消息）服务端也要去重，用 `msgId` 做幂等键，Redis `SETNX + TTL` 就够，TTL 取重试窗口的两倍。

**离线**：消息落库时按 `uid + seq` 有序存（`HBase` 的 rowkey、或者 `Redis ZSET`），用户上线时带 `sinceSeq` 拉增量。这里有个顺序陷阱：

```text
错误：连上 → 拉离线(sinceSeq) → 注册路由开始收推送
        ↑ 拉取和注册之间到达的新消息，没有连接可投，也没进离线表

正确：连上 → 注册路由 → 开始收推送 → 拉离线(sinceSeq) → 按 msgId 去重合并
```

先注册再拉取，重复的部分靠 `msgId` 去重消掉。多花一次去重的成本，换掉一个必现的丢消息窗口。

还有一类"假死"连接要单独处理：手机切基站、NAT 表项过期、对端断电，都会留下一条 `isActive()` 仍为 true、实际已经收不到任何数据的连接。这种连接在服务端看起来完全正常，消息照发，`writeAndFlush` 也成功（进了内核缓冲区），但永远等不到 ACK——于是重发三次、转离线、断开，一个用户白占了几十秒的资源。更糟的是这类连接会一直留在 `byUser` 里，让"在线"这个判断长期失真。

发现它只能靠心跳：`IdleStateHandler(0, 0, 180)` 在 180 秒内没收到任何入站数据就触发 `userEventTriggered`，那里直接 `close()`。心跳间隔要小于 NAT 老化时间（常见 5~10 分钟），客户端侧 60 秒一次 ping 是个稳妥的取值。别指望 `SO_KEEPALIVE`——Linux 默认 7200 秒才探测第一次，对 IM 等于没有。

## 四、集群：网关只持连接，路由只记位置

单机跑通之后，第二个问题就是"用户连在别的机器上"。这里的架构选择很有限，主流就一种：**网关层 + 路由层**。

![网关层与路由层](assets/netty-13-cluster.svg)

**网关层**只做三件事：维持连接、编解码、把下行帧写到 `Channel`。它不查数据库、不调业务、不认识"会话"和"群"是什么。这样它才能随便重启、随便扩容——重启的代价只是这一批连接断开重连，不涉及任何数据迁移。

**路由层**记 `uid → gatewayId`，通常存 Redis，带 TTL 续期（比如 TTL 30s、网关每 10s 续一次）。网关崩溃后 TTL 到期，路由自动失效，业务推送时查不到就转离线消息，不会往一台死机器上重试。

也可以用一致性哈希（`hash(uid) % N`）代替 Redis，省一跳网络和一个依赖，但扩缩容时要迁移路由，且节点故障后要靠客户端重连到正确节点才能自愈。我的看法：**十万级以下用 Redis 更省心，百万级再考虑哈希**，因为 Redis 那一次查询在推送链路上是可观的。

推送路径是这样的：

```text
业务服务 --①查路由--> uid → gw-7
        --②RPC--> gateway-7.push(uids, frame)
                     └─ 本地 SessionRegistry 查 Channel → write
        <--③回执-- delivered / offline(uids)
```

关键优化在②：**同一批目标先按 `gatewayId` 分组，一次 RPC 带一批 uid**。

```java
Map<String, List<String>> byGw = new HashMap<>();
List<String> offline = new ArrayList<>();
for (String uid : targets) {
    String gw = routeTable.gatewayOf(uid);
    if (gw == null) {
        offline.add(uid);                                  // 查不到路由 = 离线
    } else {
        byGw.computeIfAbsent(gw, k -> new ArrayList<>()).add(uid);
    }
}
byGw.forEach((gw, batch) -> gatewayClient.push(gw, batch, frame));
```

群消息发一万人，如果按人调用就是一万次 RPC；按网关分组后通常只有几十次。这个差别不是线性的——每次 RPC 都有自己的序列化、网络往返、线程切换开销，一万次和几十次差的是数量级。

大群还有另一个选择：**读扩散**。把一个五千人的群消息，从"写五千份到五千个收件箱"改成"写一份到群时间线，成员上线时按 `seq` 拉"。写扩散的代价是存储和写入放大，读扩散的代价是拉取时的合并成本。分界线大致在群成员数：几百人以下写扩散延迟更低，几千人以上读扩散更省资源。这个数字取决于你的读写比，得自己量。

**重连风暴**是集群特有的故障。网关重启或网络抖动后，几万条连接同时重连：SYN 打满 `accept` 队列 → 内核丢 SYN → 客户端超时重试 → 更拥塞。缓解手段有三层：客户端退避必须带随机抖动（`base * 2^n + random`，不是整齐的 1s/2s/4s）；负载均衡对新起的节点做慢启动；发布时滚动进行，一次只摘一台，等连接数回到预期再动下一台。

## 五、百万连接：先算账，再调参

这一节只给方法。任何"我实测 X 万连接用了 Y GB"的数字，换个内核版本、换个流量模型就不成立，抄过来只会误导。

### 5.1 内存估算公式

```text
RSS ≈ N × (K + J) + 固定开销

K（内核每连接） ≈ socket 结构体 + 常驻 sk_buff + 接收缓冲初始值 + 发送缓冲初始值
J（用户态每连接）≈ Channel 对象 + pipeline 各 handler + 会话索引条目 + 平均在途 ByteBuf
```

`K` 里最大的一项是缓冲区。`tcp_rmem` / `tcp_wmem` 的**中间值**就是新连接的初始缓冲大小，开启自动调优后窗口从这里往上长。很多发行版的默认中间值是几十 KB——乘上一百万，就是几十 GB 的内核内存，还是不可回收的。这是长连接服务第一个要改的参数。

`J` 没法从代码里算准，只能量。方法是**两点测斜率**：

1. 起 1000 条空闲连接，`sleep` 到稳定，记录 RSS；
2. 起 10000 条，再记录 RSS；
3. `每连接字节 ≈ (RSS_10k - RSS_1k) / 9000`，乘目标连接数，加 30% 余量。

只用空闲连接量，得到的是空载基线；再叠一轮"每条连接每秒 N 条小消息"的压测，两点之差就是流量带来的增量。这两个数（空载基线 + 流量增量）才是可用于容量的估算值。要求是同一台机器、同一份配置、同一内核。

### 5.2 内核清单

```bash
# 以下写进 /etc/sysctl.conf；ulimit 那行在 shell 里单独执行
# 文件描述符：进程级和系统级都要开够，连接数 × 1.2 起步
fs.file-max = 2000000
# 进程级：/etc/security/limits.conf 里 nofile 也必须是这个量级
ulimit -n 1048576

# accept 队列：somaxconn 是 listen backlog 的上限，SYN 队列是另一个
net.core.somaxconn = 65535
net.ipv4.tcp_max_syn_backlog = 65535

# 网卡收包队列，突发流量时防止丢包
net.core.netdev_max_backlog = 65535

# 关键：把 socket 缓冲的默认值压下来，让自动调优在需要时才涨
net.ipv4.tcp_rmem = 4096 16384 4194304
net.ipv4.tcp_wmem = 4096 16384 4194304

# 端口范围：客户端侧才需要，服务端监听端口不受限
net.ipv4.ip_local_port_range = 10000 65000

# TIME_WAIT 复用（只对主动发起方有效）
net.ipv4.tcp_tw_reuse = 1
net.ipv4.tcp_fin_timeout = 15
```

三条容易搞错的：

- **`tcp_rmem` 的中间值是默认值，不是上限。** 压小它不会限制吞吐（自动调优会往上长到 `rmem_max`），但会把"每个空闲连接都占着大缓冲"这个浪费去掉。
- **服务端不需要担心端口耗尽。** 一条连接由四元组标识，服务端侧只有 `LISTEN` 端口在复用。耗尽端口的是客户端——所以网关之间的内部调用要做连接池，别每次新建。
- **`somaxconn` 改完要重启监听进程**，`listen()` 的 backlog 在启动时就传进去了。

### 5.3 JVM 与 Netty 层

```bash
-Xms12g -Xmx12g                    # 堆不用太大：连接对象很小，消息体走堆外
-XX:MaxDirectMemorySize=4g         # 显式设置，默认等于堆，OOM 时没有 dump 可看
-XX:+AlwaysPreTouch                # 启动时把页摸一遍，避免运行时缺页抖动
-XX:+UseG1GC -XX:MaxGCPauseMillis=100
```

堆不要开成 64G。百万连接的对象都在堆外（`ByteBuf` 和内核缓冲），堆里是 `Channel`、handler、索引条目这些小块。堆越大，GC 的扫描成本和停顿越难控制，而这些东西本来也不该靠 GC 回收——连接关闭时它们就该跟着释放。

Netty 层的清单：

| 项 | 做法 | 理由 |
| --- | --- | --- |
| 传输 | `Epoll.isAvailable()` 时用 `EpollEventLoopGroup` + `EpollServerSocketChannel` | 边缘触发、零拷贝路径更短 |
| 多队列 | `EpollChannelOption.SO_REUSEPORT` 配多个 worker 组 | 内核层面分散 accept 锁竞争 |
| backlog | `option(ChannelOption.SO_BACKLOG, 4096)` | 和 `somaxconn` 配套 |
| 心跳 | `IdleStateHandler(0, 0, 180)` + 客户端 60s 一次 ping | 必须小于 NAT 老化时间（常见 5~10 分钟） |
| keepalive | 不要指望 `SO_KEEPALIVE` | 默认 7200s 才探测，对 IM 等于没有 |
| 写缓冲 | `WRITE_BUFFER_WATER_MARK` + `isWritable()` | 慢客户端的唯一刹车 |
| handler 复用 | 无状态 handler 加 `@Sharable` 用单例 | 百万连接 × 5 个 handler 是五百万个对象 |
| 泄漏检测 | `-Dio.netty.leakDetection.level=simple` | 默认就是 simple，别在生产开 paranoid |

`@Sharable` 那条要补一句：**只有真正无状态的 handler 能共享**。自己写的 handler 只要带了成员变量（计数器、缓存、当前用户 id），共享出去就是串话，症状是"A 用户的数据出现在 B 用户的连接上"，极难排查。宁可多建对象，也别乱标 `@Sharable`。

### 5.4 观测什么

百万连接的系统，出事时最先看的不是日志，是这几个数：

- **连接数**：`accept` 计数减 `close` 计数，和 `ss -s` 对得上才算准；
- **fd 使用率**：`/proc/sys/fs/file-nr` 的第一列除以 `file-max`，超过 70% 就该告警——fd 耗尽的报错是 `Too many open files`，但它往往先在日志里表现为一堆莫名其妙的解码失败；
- **`PendingWriteBytes`**：分位数，不是均值。P99 长期偏高说明有一批慢客户端在拖着；
- **ACK 超时率**：这个比"消息发送成功数"有用得多，发送成功只代表写进了内核；
- **GC 停顿 + 堆外内存**：堆外曲线不随 GC 回落，是泄漏的信号。

## 六、这套系统的边界

写完这些，一个能支撑万级到十万级连接的推送系统基本成型。到百万级还要补的东西，我心里有数但没在这里展开：

- **连接迁移**。网关缩容时，能不能把一条连接"交给"另一台机器而不让客户端重连？Linux 上没有现成接口能做这件事——`SO_REUSEPORT` 只负责新连接的负载均衡，已经建立的连接搬不走；真要做得靠 `SCM_RIGHTS` 把 socket 句柄传给另一个进程，复杂度远超重连的代价，所以业界普遍选择让客户端重连。
- **多机房**。同一用户可能在两个机房各有一条连接，谁先收到消息、怎么去重，是另一个量级的问题。
- **消息顺序**。这里的 `seq` 是单用户单通道的，跨设备、跨机房没有全局序。要全局序就得引入单点分配器，代价是延迟。
- **协议演进**。`version` 字段留了，但没有灰度分流的机制。

这些不是待办清单，是这类系统真正的工作面。骨架——协议、连接索引、心跳、线程模型——写出来只要几天，剩下几年都在处理上面这些边界。而且每一条在出事之前都不会有存在感：连接迁移只在缩容那天暴露，多机房只在跨城故障时暴露，协议演进只在你想加一个字段却发现老客户端会崩时暴露。

---

_Netty 系列 13｜基于 Netty 4.1.x_
