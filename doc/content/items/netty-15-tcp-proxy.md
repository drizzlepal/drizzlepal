# TCP 代理与协议转换：两个 Channel 之间那条容易断的链路

> 标签：Netty、TCP 代理、协议转换

一个只做字节搬运的代理，压测时堆外内存一路涨到把进程吃光。代码只有十几行：`channelRead` 里 `other.writeAndFlush(msg)`。没有解码、没有队列、没有缓存——内存去哪了？

`writeAndFlush` 返回的 `ChannelFuture` 完成，只代表数据进了内核发送缓冲区。对端读得慢，内核缓冲区满了之后，数据留在 `ChannelOutboundBuffer` 里，那是堆外池化内存。代理不生产数据，但它把读得快的一侧和写得慢的一侧直接焊在一起，中间没有流量控制。

## 一、边界：什么时候需要自己写

纯 L4 转发用 iptables、HAProxy、Nginx `stream` 就够，健康检查、连接数限制它们都处理了；MySQL 读写分离有 ProxySQL，MQTT 有 EMQX。自己写只在三种情况下值得：要看见协议内容（按 SQL 审计脱敏、按 topic 授权、按点位白名单，L4 看不见）；要做协议转换（设备侧是私有二进制或 Modbus，平台侧只认 HTTP/JSON）；要跟业务共享连接元数据与配额。这三类的共同点是：代理不再「透明」，一旦开始解析就得承担协议的有状态性。

## 二、两个 Channel 怎么绑在一起

`accept` 之后连后端，然后把两条 channel 互相挂上：

```java
new Bootstrap().group(front.eventLoop())        // 共用 EventLoop，写变成同线程调用
        .option(ChannelOption.AUTO_READ, false)  // 连上之前不读，首批数据不丢
        .handler(new BackendInitializer(front))  // 后端 pipeline
        .connect(target).addListener((ChannelFutureListener) f -> {
            if (!f.isSuccess()) { front.close(); return; }
            front.attr(BACKEND).set(f.channel());     // 双向绑定
            f.channel().attr(FRONTEND).set(front);
            front.config().setAutoRead(true);
        });
```

三个决定。**共用 EventLoop** 让 `channelRead` 里的 `writeAndFlush(msg)` 变成同线程调用；代价是两个方向绑在同一个 loop 上，后端有重活会拖住前端读——代理路径本来不该有重活。

**连接建立前不读**：`connect` 异步，前端 `AUTO_READ` 若开着，客户端握手完成后立刻发的首批数据（很多协议第一包是认证）会在 `channelActive` 前到达，此时 `BACKEND` 还是 null：丢掉协议就坏，自己缓冲又多一份边界处理。

**引用计数**。`channelRead(msg)` 的 `ByteBuf` refCnt=1，责任在你；`writeAndFlush(msg)` 把所有权转给出站缓冲区，之后由它释放，**不要再 release**。要用 `ChannelInboundHandlerAdapter` 而非 `SimpleChannelInboundHandler`，后者返回后自动 release。

直通路径不要解码：`ByteBuf` 从入站直接进出站，不进堆、不拷贝，这是最高效的形态。

## 三、背压：闸门挂在哪一侧

这是最容易写反的地方。方向是：**后端写不动，就去关前端的读**。数据从前往后流，积压发生在后端的出站缓冲区，能减产的只有前端。

![背压的传递方向](assets/netty-15-backpressure.svg)

实现只有几行：在后端 channel 的 `channelWritabilityChanged` 里 `front.config().setAutoRead(back.isWritable())`，恢复可写时补一次 `front.read()`。

**不要在 `channelReadComplete` 里无条件 `ctx.read()`**——示例代码最常见的写法，它把闸门整个绕过。水位线按吞吐调：默认 32KB/64KB 适合 HTTP，200MB/s 的文件代理会小到频繁抖动。另外 `setAutoRead(false)` 只停后续读，pipeline 里的数据还会处理完，积压比你估的多一跳。

反方向也成立：后端写得极慢时前端闸门关了，客户端发送缓冲继续填，最终被自己的 TCP 窗口挡住。这是正确的背压传播，但**必须有超时**，否则卡死的连接会永久占着两端缓冲。

## 四、半关闭：FIN 只关一个方向

TCP 是全双工，`close()` 的语义是「我不再写」，读方向还能继续。很多协议依赖它：客户端发完请求只关写方向，等服务端把响应发完再关。代理若收到 FIN 就 `close()` 对端，会丢掉对端还在发的数据——响应被截断，或对端收到 RST 而不是 FIN，`curl` 报 `Empty reply from server`。

![半关闭：FIN 逐向传播](assets/netty-15-half-close.svg)

**1. 两端开 `ALLOW_HALF_CLOSURE`。** 读到 EOF 不再自动关 channel，而是触发 `ChannelInputShutdownEvent`，处理权交给你。

**2. 前端读到 EOF，对后端 `shutdownOutput()`：**

```java
if (evt == ChannelInputShutdownEvent.INSTANCE) {
    DuplexChannel back = (DuplexChannel) ctx.channel().attr(BACKEND).get();
    back.shutdownOutput()                    // 发 FIN，读方向仍然打开
            .addListener(ChannelFutureListener.CLOSE_ON_FAILURE);
}
```

`DuplexChannel` 是 `SocketChannel` 的接口，这个调用走 `shutdown(SHUT_WR)`：对端收到 FIN，读方向仍开。`CLOSE_ON_FAILURE` 的语义是「Future 失败时关闭该 channel」——连 FIN 都发不出去，说明连接已经坏了；`CLOSE` 则无条件关，会把还在读的方向也切掉。

反过来**不要**用 `writeAndFlush(Unpooled.EMPTY_BUFFER)` 加 `CLOSE` 监听器做「优雅关闭」：它做的是「刷干净然后 close」，关的是整条连接，不是写方向——在依赖半关闭的协议上直接制造上面那个截断。

**3. 两侧都关了写方向才 `close()`**（`isInputShutdown() && isOutputShutdown()`）。

**4. 半关闭必须有超时。** 对端发了 FIN 之后既不关也不再发数据，这条 channel 会挂在 loop 上，占着 fd 和两块 buffer。收到事件时记时间戳，`ScheduledFuture` 在 N 秒后强关；或装 `IdleStateHandler` 兜底。`closeFuture` 里关对端要防递归，用 `isActive()` 判一下。

## 五、协议转换：从字节流到语义

代理搬字节，转换要「看懂」。典型链路是 `LengthFieldBasedFrameDecoder` → 自定义 Decoder → 领域对象 → HTTP 请求 → 异步响应 → 编码回二进制帧。三个问题绕不过去。

**请求-响应关联。** 二进制协议通常没有 request id。有 seq 就直接回填；没有就由转换层生成 id，维护 `Map<id, 原始帧头>`，响应回来再还原。这个 Map 必须有 TTL 和容量上限——设备超时重发是常态，不清理就是只增不减的泄漏。

**有状态会话。** 设备协议多半是「登录 → 心跳 → 订阅/读写」，HTTP 是无状态的。每请求重新登录既慢又会被上游限流，所以转换层要维护 `Session`：上游 token、会话 id、订阅关系。过期要能感知并重登，重登期间请求排队而不是直接失败——这是转换层比代理复杂一个数量级的地方。

**语义损耗。** 16 位错误码映射不到几十个 HTTP 状态码。别把设备的「参数越界」映射成 500——500 的意思是「网关挂了」，下游看到会触发熔断告警。业务错误走 4xx 或统一 200 + 业务码，只有转换层自身异常才 5xx。

**背压在转换层还会被放大**：代理是 1:1 转发，转换是 1:N，设备慢、HTTP 快时队列堆在转换层。队列必须有界，满了是拒绝还是丢最旧按业务定。

## 六、数据库代理与设备接入：透明是假的

**MySQL 协议代理**看着只是转发字节，实际有三处不能透明。其一，prepared statement 的 `stmt_id` 是每连接独立的：前端 A 上 prepare 得到 id=1，代理转到后端 B 之后，A 后续的 `COM_STMT_EXECUTE id=1` 也必须落到 B；池化后端连接就得重写 id，或者让前端固定绑一个后端连接——后者让连接数线性放大，池化就白做了。其二，事务必须绑同一连接，池要支持「事务期间独占」，还要处理事务中连接断开（只能回滚）。其三，读写分离的判断会失真：按 `COM_QUERY` 第一个关键字猜读写，遇到存储过程、多语句、`SELECT ... FOR UPDATE` 就错，保守做法是解析不确定的一律走主库。

**IoT 接入**的代价在另一头：连接数。十万设备各一条长连接，每连接两块 `ByteBuf`，按 4KB 算是 800MB 堆外。关键不是「能不能连上」，而是每设备配额（连接数、每秒消息数，超了拒绝而不是排队）、僵尸连接清理（NAT 超时会把大量连接变成半开，第 09 篇那套 `IdleStateHandler` 是刚需）、以及 `maxFrameLength` 这类上限——设成 64MB，一个恶意帧就打穿进程。

## 七、观察点与清单

观察点：`ss -tnp` 看两端 `Recv-Q`/`Send-Q`，一端积压另一端空闲就是背压没传过去；堆外曲线与连接数同步增长说明是每连接 buffer，不同步则是某几条在积压；`CLOSE_WAIT` 持续增长说明 FIN 收到了没关；`TIME_WAIT` 堆积说明后端连接没复用。

清单：共用 EventLoop 或清楚跨线程代价；连上之前 `AUTO_READ=false`；背压方向正确，`channelReadComplete` 里没有无条件 `read()`；两端开 `ALLOW_HALF_CLOSURE`，FIN 用 `shutdownOutput()` 逐向传播而不是 `CLOSE` 模拟；半关闭有超时；转换层关联表有 TTL、队列有界；数据库代理明确 stmt_id 与事务绑定，否则别自研。

下一篇换形态：物联网接入网关，MQTT 的会话、QoS 与 ack 时机怎么落到 pipeline。

---

_Netty 系列 15｜基于 Netty 4.1.x_
