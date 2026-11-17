# HTTP 服务器与 API 网关：编解码、路由与转发的代价

> 标签：Netty、HTTP、API 网关

一个自己写的网关，压到 8k QPS 时 P99 从 12ms 跳到 900ms，CPU 只有三成，GC 日志干净，线程数没变。这类曲线的成因通常只有一个：EventLoop 上有东西阻塞了。而 HTTP 网关恰恰最容易把阻塞代码塞进 EventLoop——它长得像 Spring MVC，每个 handler 都让人想顺手调一次数据库或鉴权服务。

## 一、先划边界：多数情况不该自己写

Netty 自带的 http 示例，注释第一句是「只支持 GET 和 HEAD」。这不是谦虚：超时、限流、连接管理、header 清洗一样没有。

「路由 + 鉴权 + 限流 + 转发 + 指标」这套需求，Spring Cloud Gateway 已经做完了（它本身就在 Reactor Netty 之上）；纯 L7 转发上 Nginx、Envoy 更成熟。值得自己写的，我认为只有四类：同一端口按首字节分流多种协议；网关必须和业务进程同栈，跨进程一跳的延迟不可接受；需要按帧改写报文，现成 filter 抽象表达不了；连接规模与每连接内存有硬预算。

自研的代价不是写不出来，而是没写的每一条兜底会在半年后以事故形式补上。超时、半开连接、慢客户端、超大 body、header 注入，这五件事在现成网关里是默认项，在自研代码里是待办项。

## 二、HttpServerCodec 与 HttpObjectAggregator

HTTP/1.1 在 Netty 里不是「一个请求对象」，而是一串消息：`HttpRequest`（起始行 + header）→ 0..n 个 `HttpContent`（body 分片）→ `LastHttpContent`（结束，可能带 trailer）。

`HttpServerCodec` 是 `HttpRequestDecoder` + `HttpResponseEncoder`，负责把字节流切成这串消息。它**有解码状态**（正在解析的 header、当前 body 边界），不能标 `@Sharable`——写成单例复用，症状是并发下解析错位。

`HttpObjectAggregator(maxContentLength)` 把它们合成 `FullHttpRequest`，顺带处理了 `Expect: 100-continue`（自动回 `100 Continue`，省掉客户端白传 body）、body 超限（回 `413`，按 keep-alive 决定是否关连接）和无法满足的 `Expect`（回 `417`）。代价是整个 body 进内存，所以 `maxContentLength` 不是配置项，是攻击面闸门——设成 512MB，200 个并发上传就能吃干净堆外。上传和大 JSON 导入应该**不聚合**，在 `HttpContent` 层流式转发。

顺序是 `HttpServerCodec` → `HttpServerKeepAliveHandler` → `HttpObjectAggregator`。`HttpServerKeepAliveHandler` 补的是 codec 不管的那段：codec 只编解码，**不会**因为 `Connection: close` 或 HTTP/1.0 没有 keep-alive 就关连接；不装它，就得自己判断 `HttpUtil.isKeepAlive(request)` 再 `close()`。漏掉的症状是 `ss -tn` 里 ESTABLISHED 只增不减。

![一次请求穿过的两段 pipeline](assets/netty-14-gateway-path.svg)

## 三、路由与过滤器链

`QueryStringDecoder` 拆 path 和参数，百分号编码、分号参数都处理了。路由匹配有三条经验：**路由表启动时编译，运行期只比较**（按第一段路径分桶；QPS 乘上每请求几十微秒的正则开销就是几个核）；**精确优先于通配，长前缀优先于短前缀**（否则 `/api/user/{id}` 和 `/api/user/me` 的归属取决于注册顺序）；**路径规范化在匹配之前做**（`//`、`/../`、`%2e%2e` 都要归一，让下游各写一遍必有漏，这是真实的越权入口）。

`ChannelPipeline` 是**每条连接一份**、建立时装配好的，这条事实决定了过滤器的写法。改 pipeline（`addBefore`/`addAfter`）只适合连接建立或协议升级时做：pipelining 下第二个请求到达时，第一个请求加的 handler 可能已被移除，事件顺序会乱；而且每次 `addLast` 都新建一个 `DefaultChannelHandlerContext`，是纯分配。

正确的做法是**每请求一条链**：过滤器做成无状态对象，启动时按路由预编译成数组，请求到达顺序执行——`GlobalFilter` 就是这个形状。顺序上分四段：全局（traceId → 访问日志 → 限流）→ 路由匹配 → 路由级（鉴权 → 校验）→ 转发 → 响应（header 改写 → CORS）。日志放最前，是为了后面任何一段抛异常时都有记录；限流放在鉴权前，因为令牌桶比验签便宜。

**阻塞调用必须离开 EventLoop**，这是开头那条曲线的答案。最省事的是 `pipeline.addLast(bizGroup, handler)`，事件保序，代价是每批多一次线程切换；但网关该有的形态是全链路异步——转发本来就是异步的，前面几段同步阻塞等于在快车道上设收费站。另一条硬约束是**响应必须按请求顺序返回**：要么每条连接只留一个 in-flight 请求，要么维护响应队列按序 flush，后者要处理「前一个卡住，后面全等着」的头阻塞。

## 四、异步转发与后端连接池

客户端按 upstream 建一个 `Bootstrap`，pipeline 是 `HttpClientCodec` 加可选的聚合器。复用靠 `FixedChannelPool(bootstrap, handler, ChannelHealthChecker.ACTIVE, FAIL, 200ms, 64, 256)`——每 upstream 64 条连接、256 个等待者，等不到连接就失败而不是无限等。

复用只有一个必须守住的条件：**响应体读完（收到 `LastHttpContent`）才能把 channel 还给池**。提前归还最隐蔽——剩余字节留在 socket 缓冲区，下一个借到它的请求会先读到上一个响应的尾巴，表现是偶发错位或 JSON 解析失败，只在并发高时出现。

另有两个真实竞态。一是**服务端刚好在你写入时关掉空闲连接**：idle timeout 是它配的，你的池不知道，写入时表现为 `Connection reset by peer` 或 RST；缓解靠借出前 `channel.isActive()`，加写失败时对**幂等请求**换连接重试一次——非幂等别重试，重试 `POST` 可能重复下单。二是**池里的连接被半关闭**：对端 `shutdownOutput` 但没关，`ChannelHealthChecker.ACTIVE` 只看 `isActive()`，只能靠读侧收到 FIN 就移出池，或客户端装 `IdleStateHandler` 主动淘汰。

响应侧聚合与否取决于要不要改 body：纯透传就逐块 `writeAndFlush(httpContent)`，别把 500MB 下载读进内存；要改 JSON 才聚合。

![后端连接池与 keep-alive 的复用条件](assets/netty-14-pool-lifecycle.svg)

## 五、限流、熔断、鉴权与 header

**限流**用 `AtomicLong` 存「上次补充时间 + 剩余令牌」，一次 CAS，不需要锁。但它是**单实例**的：N 个副本，集群总速率就是 N × 单机速率。要全局配额就得走 Redis，那是网络 IO，只能异步或预取一批配额摊薄，代价是实例间不均。

**熔断** Netty 没有自带，三个状态加一个滑动窗口：CLOSED →（失败率超阈值）OPEN →（等待期到）HALF_OPEN →（试探成功）CLOSED。OPEN 期间回 503 带 `Retry-After`，比让请求在超时里挂着有价值——快速失败让上游更早降级。窗口用环形数组按秒分桶。

**鉴权**的 CPU 账要算清。HMAC-SHA256 纯 CPU、微秒级，放 EventLoop 上问题不大；RSA-2048 验签是几十到上百微秒，10k QPS 下就是每秒好几秒 CPU，会实实在在吃掉 loop。缓解靠按 token hash 缓存验签结果，TTL 取「剩余有效期」与几分钟的较小值，并设容量上限。另一个常见错误是验签之外再同步调一次 auth 服务：这一跳在 EventLoop 上，等于把网关并发上限绑在它的 P99 上。

**header 卫生**最容易漏：剥掉 hop-by-hop header（`Connection`、`Keep-Alive`、`Transfer-Encoding`、`Upgrade`、`Proxy-*`）——`Transfer-Encoding: chunked` 原样透传会让下游再编一次码，响应体变双份；`X-Forwarded-For` 要重写而不是追加，客户端自带的必须丢掉，否则限流按伪造 IP 分组、审计里的来源 IP 全是假的。

## 六、和 Spring WebFlux / Gateway 的关系

同一套机制换了名字：`HttpServerCodec` ↔ Reactor Netty `HttpServer` 内部装配的同一个类；过滤器数组 ↔ `GlobalFilter`；`FixedChannelPool` ↔ `ConnectionProvider`。

名字能对上，因为 Reactor Netty 就在这层之上。所以「WebFlux 会不会慢」的答案通常是：慢的不是框架，是你在 `Mono` 里塞了阻塞调用——EventLoop 一样被卡，只是表现成「所有请求一起超时」。建议先量现成网关够不够用；只有第一节那四条成立才自研，且第一版只做转发，等 P99 稳了再加限流熔断，否则出问题时分不清是转发慢还是 filter 慢。

## 七、验收清单

1. `maxContentLength` 有明确取值，`HttpServerKeepAliveHandler` 在位，大 body 路径绕开聚合器；
2. 路由表启动期编译，路径规范化在匹配之前，请求路径上不改 pipeline；
3. 阻塞不在 EventLoop——用 BlockHound 或自建 watchdog，`channelRead` 到 `channelReadComplete` 超过 10ms 就打点；
4. 后端连接在 `LastHttpContent` 之后归还，池有 acquire 超时和 idle 淘汰；
5. hop-by-hop header 已剥离，`X-Forwarded-For` 是重写不是追加。

下一篇换个方向：不做协议解析，只搬字节。看着更简单，但两个 Channel 之间的背压方向和半关闭语义更容易写错，而且错了不报错，只在内存曲线上留一条斜线。

---

_Netty 系列 14｜基于 Netty 4.1.x_
