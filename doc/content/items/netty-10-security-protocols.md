# TLS、HTTP/2 与 WebSocket：协议栈在 pipeline 里的摆放顺序

> 标签：Netty、TLS、HTTP/2

一个跑得好好的 HTTP/1.1 服务，加上 TLS 之后所有请求都超时，日志里什么都没有。原因很简单：`SslHandler` 被加在了 `HttpServerCodec` 后面。入站的密文先经过 HTTP 解码器，它当然解不出一行合法的请求头，字节被丢掉；`SslHandler` 压根没见到 `ClientHello`，握手永远完不成。Netty 不会报错，因为从每个 handler 的角度看，它都在正常处理自己收到的字节。

这篇按"从 socket 往上"的顺序讲：TLS 怎么放、什么时候该上双向认证、HTTP/1.1 的聚合器省了什么、WebSocket 的握手和帧、HTTP/2 的两级流控卡在哪，最后是两个非 TCP 的传输。

## 一、先确定方向：入站向上解码，出站向下加密

pipeline 的入站事件从 head 走到 tail，出站事件从 tail 走回 head。`addFirst(sslHandler)` 的意思是：入站时它第一个看到字节（先解密），出站时它最后一个处理（最后加密）。判断顺序的方法只有一句——**问这个 handler 拿到的字节是不是明文**。

![SslHandler 与协议编解码器的顺序](assets/netty-10-tls-pipeline.svg)

症状很有迷惑性：不抛异常，只是"握手超时"或"什么也不发生"。默认 `handshakeTimeoutMillis` 是 10 秒，所以典型表现是连接建立十秒后统一断开，日志里一条 `SslHandshakeTimeoutException`。

握手是异步的。`channelActive` 触发时 TLS 往往还没协商完，`SslHandler` 把握手期间的 `write` 缓存进 `pendingUnencryptedWrites`，握手成功后才加密发出——所以"连上就发认证包"看起来能用，但**握手失败时这些包被静默丢弃**。认证逻辑应该挂在 `ctx.pipeline().get(SslHandler.class).handshakeFuture()` 上。

```java
SslContext sslCtx = SslContextBuilder.forServer(certChainFile, keyFile)
        .sslProvider(SslProvider.OPENSSL)          // 或 SslProvider.JDK
        .clientAuth(ClientAuth.REQUIRE)            // 双向 TLS；单向用 NONE
        .trustManager(caFile)                      // 校验客户端证书链
        .applicationProtocolConfig(new ApplicationProtocolConfig(
                ApplicationProtocolConfig.Protocol.ALPN,
                ApplicationProtocolConfig.SelectedListenerFailureBehavior.ACCEPT,
                ApplicationProtocolConfig.SelectorFailureBehavior.NO_ADVERTISE,
                ApplicationProtocolNames.HTTP_2, ApplicationProtocolNames.HTTP_1_1))
        .build();
pipeline.addFirst(sslCtx.newHandler(ch.alloc()));
```

关连接时 `SslHandler` 先发 `close_notify` 再关 TCP，`closeNotifyFlushTimeoutMillis` 默认 3000ms，`closeNotifyReadTimeoutMillis` 默认 0——不等对端回包，对端看到的可能是 RST 而不是干净的 FIN。

## 二、单向与双向 TLS：多出来的握手值不值

单向只验服务端证书，客户端用 `SslContextBuilder.forClient().trustManager(...)`，不给就落到 JDK 默认 truststore。双向要 `clientAuth(ClientAuth.REQUIRE)`，服务端在握手中间发 `CertificateRequest`，客户端回自己的证书链。

代价分三块。**握手**：TLS 1.2 下多一个往返，TLS 1.3 把这一步并进了已有往返、不增加 RTT，但客户端要多做一次签名。**CPU**：每次握手都要验一条证书链，可能还要查 OCSP 或 CRL，连接复用率低的服务会在这里卡住。**运维**：客户端证书会过期，一次过期就是全量握手失败，而且失败在 TLS 层，业务日志里看不到。

所以双向认证适合内网服务之间（service mesh 的 mTLS 是典型）、需要"连接级身份"而不是"请求级 token"的场景。对外部客户端，token 更灵活，证书轮换的代价往往付不起。

`ClientAuth.OPTIONAL` 常被误解成"随便"：它的语义是"可以不提供，提供了就必须验过"。客户端带一张过期证书过来，握手照样失败——很多人配 OPTIONAL 是为了兼容老客户端，结果被老客户端打挂。

## 三、OpenSSL（netty-tcnative）还是 JDK SSL

`SslProvider.OPENSSL` 依赖 netty-tcnative，通常是 `netty-tcnative-boringssl-static`，一个 jar 里带各平台的 `.so`。用它之前先探一下：

```java
SslProvider provider = SslProvider.isAlpnSupported(SslProvider.OPENSSL)
        ? SslProvider.OPENSSL : SslProvider.JDK;
```

差异集中在三点。**ALPN**：JDK 8 完全没有，JDK 9+ 才有，要在 JDK 8 上跑 HTTP/2 只能选 OpenSSL。**性能**：native 实现的握手和加解密通常更快，但差距取决于 CPU 有没有 AES-NI、有没有开 kTLS、密钥交换用 ECDSA 还是 RSA，没有同机对比数据我不给倍数。**功能**：OCSP stapling、更多 cipher suite、TLS 1.3 的 0-RTT，OpenSSL provider 覆盖得更全。

代价也实在：多一个 native 依赖，glibc 不匹配直接 `UnsatisfiedLinkError`，基于 musl 的镜像（alpine）通常加载不了官方发布的 `.so`；native 的 SSL 缓冲区不在 JVM 堆里，`-XX:MaxDirectMemorySize` 管不到它，排查内存时要多看一层。

选择很朴素：JDK 11+ 且只需要常规 TLS，用 JDK provider 省事；需要 JDK 8 上的 h2、或者握手确实是瓶颈，再上 OpenSSL。降级要一起降——provider 退回 JDK 时 ALPN 不可用，h2 必须同步关掉，否则只会静默退回 HTTP/1.1。

## 四、HTTP/1.1：HttpObjectAggregator 到底省了什么

`HttpServerCodec` 是 `HttpRequestDecoder` + `HttpResponseEncoder` 的组合，输出的是 `HttpRequest`、若干个 `HttpContent`、最后一个 `LastHttpContent`。业务 handler 要么自己拼，要么加一个 `HttpObjectAggregator(maxContentLength)` 拿 `FullHttpRequest`。

省掉的是拼 body、处理 chunked、处理 `Expect: 100-continue`。`HttpObjectAggregator(max, closeOnExpectationFailed)` 的第二个参数就是控制"100-continue 失败时是否直接关连接"。

**`maxContentLength` 是内存闸门，不是形式参数。** 一个 `Content-Length: 2GB` 的请求会让聚合器一直缓冲，直到堆外 OOM。超限时它回 `413 Request Entity Too Large` 然后关连接，比抛一个裸异常友善。随手写 `Integer.MAX_VALUE` 等于把闸门拆了。

什么时候不该用：大文件上传、流式响应。聚合意味着整个 body 在内存里，十个并发的 100MB 上传就是一个 GB 的堆外占用，这种场景应该自己处理 `HttpContent`，边收边写盘或转发。

引用计数上还有一个坑：`FullHttpRequest.content()` 是 `ByteBuf`，交给别的线程前要 `retain()`——`SimpleChannelInboundHandler` 会在方法返回后自动释放它。

## 五、WebSocket：握手就是一次 HTTP 升级

握手是普通 HTTP 请求：`Upgrade: websocket`、`Connection: Upgrade`、`Sec-WebSocket-Key`（16 字节随机数的 Base64）、`Sec-WebSocket-Version: 13`。服务端回 `101 Switching Protocols`，`Sec-WebSocket-Accept` 是 `base64(sha1(key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"))`。

`WebSocketServerProtocolHandler` 把这套全做了：校验头、回 101、把 HTTP 编解码器换掉、装上帧编解码器、fire 一个 `HandshakeComplete` 事件。前提是 pipeline 里已有 `HttpServerCodec` 和 `HttpObjectAggregator`——握手需要一个完整的 `FullHttpRequest`，少了聚合器它拿不到。

```java
pipeline.addLast(new HttpServerCodec(),
                 new HttpObjectAggregator(64 * 1024),
                 new WebSocketServerProtocolHandler("/ws", null, true, 65536),
                 new WsFrameHandler());
```

帧就六个类：`TextWebSocketFrame`、`BinaryWebSocketFrame`、`PingWebSocketFrame`、`PongWebSocketFrame`、`CloseWebSocketFrame`、`ContinuationWebSocketFrame`。控制帧 payload 上限 125 字节且不能分片；一条消息可以拆成首帧加若干 `Continuation`，`WebSocketFrameAggregator` 负责拼回来，`maxFrameSize`（上面写的 65536）是闸门，超了抛 `CorruptedWebSocketFrameException`。掩码是单向的：客户端到服务端必须掩码，反过来必须不掩码。

心跳这里有个绕不开的限制：协议自带 ping/pong，**但浏览器的 JS API 不能主动发 ping**——`WebSocket` 对象没有这个方法。所以"客户端每 30 秒发一次 ping"在浏览器里根本写不出来。可行的只有两种：服务端定时发 ping（浏览器自动回 pong），或者应用层自己发一条业务心跳。

## 六、HTTP/2：一条连接、多条流、两级窗口

服务端装配是两层：`Http2FrameCodecBuilder.forServer().build()` 管连接级的帧（SETTINGS、PING、GOAWAY、WINDOW_UPDATE），`Http2MultiplexHandler` 给每个 stream 建一个 `Http2StreamChannel`。

stream channel 是虚拟的：有独立的 pipeline，但读写最终汇聚到父连接的 `Http2ConnectionHandler`。所有 stream 共享同一个 EventLoop，没有跨线程问题，但"EventLoop 被阻塞"的风险也是共享的。

![HTTP/2 的多路复用与两级流控](assets/netty-10-http2-streams.svg)

流控分两级：连接级窗口（所有 stream 共享）和 stream 级窗口，初始值都是 65535 字节（`SETTINGS_INITIAL_WINDOW_SIZE` 默认值），收数据消耗窗口，回 `WINDOW_UPDATE` 才恢复。

关键在于**窗口是字节数，不是帧数**。接收端如果 `AUTO_READ=false` 且不主动 `read()`，Netty 就不回 WINDOW_UPDATE，发送端 `isWritable()` 变成 false，写卡住。这就是 HTTP/2 的背压，也是"接一个大响应之后连接再也不动"的常见原因——窗口耗尽，双方互等。

```java
Http2FrameCodec codec = Http2FrameCodecBuilder.forServer()
        .initialSettings(new Http2Settings()
                .initialWindowSize(1024 * 1024)
                .maxConcurrentStreams(1000)
                .maxHeaderListSize(8 * 1024))
        .build();
pipeline.addLast(codec, new Http2MultiplexHandler(streamInitializer));
```

窗口调大能改善高 BDP 链路的吞吐（64KB 在高延迟下塞不满管道），代价是接收端预留更多内存。`maxHeaderListSize` 是防 HPACK 头部膨胀的闸门，不设的话一个构造过的请求头就能把内存吃光。

常见错误还有两个：在 HTTP/2 上继续挂 `HttpObjectAggregator`（不需要，用 `Http2StreamFrameToHttpObjectCodec` 把 headers 帧和 data 帧转成 `HttpRequest` / `HttpContent` 就够了）；TLS 上漏配 ALPN，协商不出 h2，客户端静默降级到 HTTP/1.1，不抓包根本发现不了。

另外别误会：HTTP/2 只解决了 HTTP 层的队头阻塞，TCP 层的还在。一个丢包会让这条连接上所有 stream 一起等重传——这是 QUIC 存在的理由。

## 七、UDP 与 Unix Domain Socket

UDP 用 `Bootstrap` + `NioDatagramChannel`（或 `EpollDatagramChannel`），消息是 `DatagramPacket`，靠 `recipient()` 标明对端。没有连接、没有重传、没有流控、没有顺序保证。`SO_RCVBUF` 满了内核直接丢包，**不通知任何人**——这是 UDP 服务"看起来在跑、实际丢两成"的根源，序号、去重、重传或 FEC 都得自己写在应用层。另外，超过 MTU 的包会被 IP 层分片，任一分片丢失整个包作废，单包 payload 最好控制在 1200 字节以内。

Unix Domain Socket 只有 native transport 支持：`EpollDomainSocketChannel` + `DomainSocketAddress`，NIO 没有对应实现。它省掉整个 TCP 栈——校验和、拥塞控制、端口分配、TIME_WAIT 全都没有了，本机 RPC 的延迟和吞吐都更好。代价是不能跨主机；访问控制靠文件权限；路径上限 108 字节；进程重启要 `unlink` 残留的 socket 文件，`SO_REUSEADDR` 对它无效。

## 八、验收清单

1. `SslHandler` 是 `addFirst`，且 `handshakeFuture()` 上挂了 listener；
2. ALPN 配了并用 `SslProvider.isAlpnSupported` 检查过，provider 降级时 h2 一起降；
3. 双向 TLS 的客户端证书有轮换方案，不是一次性文件；
4. `HttpObjectAggregator` 的 `maxContentLength` 算过，不是 `Integer.MAX_VALUE`；
5. HTTP/2 的 `initialWindowSize`、`maxHeaderListSize` 显式设了，WebSocket 的 `maxFrameSize` 与聚合器配套，UDP 的 `SO_RCVBUF` 与峰值匹配。

这一系列到这里，从 reactor 讲到协议栈。真正难的不是这些 API，而是它们叠起来之后，出问题时你该先看哪一层。

---

_Netty 系列 10｜基于 Netty 4.1.x_
