# 内容中心重写稿

这里是内容管理域（content）归档出来的 18 篇文章，按 Gracker 的技术文章口径重写过：原稿的判断与结论都在，补的是机制、版本、参数、代价和失效条件，每篇配 1~2 张架构图或流程图。

- 原始归档（未改写）：[`../内容总集.md`](../内容总集.md)
- 配图源文件：`assets/*.svg`（纯手写 SVG，无外部依赖，可直接在编辑器里改）
- 事实口径：正文里标了行号、类名、版本的细节都对照当前代码核对过；语义变化、口径收窄、以及「原文有、代码没有」的地方在各篇里明说，没有补写不存在的测试与数据

## 目录

| # | 文章 | 原内容 |
| --- | --- | --- |
| 01 | [DevOps 工具链：Jenkins 三级流水线与制品治理](01-devops-pipeline.md) | content-011 |
| 02 | [前端工程实践：Next.js App Router 与 pnpm monorepo](02-nextjs-monorepo.md) | content-010 |
| 03 | [网络与安全：TCP、HTTPS、JWT 与状态码语义](03-network-security.md) | content-018 |
| 04 | [数据持久化：通用仓储基类与 Liquibase 追加式演进](04-persistence-liquibase.md) | content-009 |
| 05 | [分布式系统：CAP 取舍、限流、幂等与链路追踪](05-distributed-systems.md) | content-017 |
| 06 | [网关横切：接口日志、流量统计与限流](06-gateway-crosscutting.md) | content-008 |
| 07 | [数据库：B+ 树索引、回表与 MVCC 可见性](07-database-index-mvcc.md) | content-016 |
| 08 | [缓存体系：可丢弃的副本，可缺席的依赖](08-cache-system.md) | content-007 |
| 09 | [缓存与 Redis：穿透、击穿、雪崩，以及一致性的边界](09-cache-redis-consistency.md) | content-015 |
| 10 | [认证与令牌上下文：JWT 无状态主体与一次静默越权](10-auth-token-context.md) | content-006 |
| 11 | [Spring 的代理边界：Bean 生命周期、循环依赖与事务失效](11-spring-proxy-transaction.md) | content-014 |
| 12 | [commons 公共组件：十四个模块各自守什么边界](12-commons-modules.md) | content-005 |
| 13 | [JVM 的内存账：分代、收集器与双亲委派都是折衷](13-jvm-memory-gc.md) | content-013 |
| 14 | [系统日志体系：入口、缓冲与允许丢弃的诚实](14-logging-system.md) | content-001 |
| 15 | [风控域五层架构：名单先于规则，判定留痕](15-risk-architecture.md) | content-002 |
| 16 | [内容可见性：把「公开」从一句 if 挪到一行 RBAC 数据](16-content-visibility.md) | content-003 |
| 17 | [平台架构：五层六边形，和一条会让构建失败的规则](17-platform-architecture.md) | content-004 |
| 18 | [Java 并发：线程复用与内存共享，落在哪几行](18-java-concurrency.md) | content-012 |

## 读法

- 判断某篇值不值得读，先看开头两段和文末那节。代价与缺口一般放在那里，也是最该先确认的部分。
- 核对某句结论：正文给的类名、行号、参数名都能直接在仓库里 grep 到。
- 复用配图：`assets/` 下的 SVG 是独立文件，文本即节点，改文案不用重新导出。

## Netty 系列

基于 Netty 4.1.x 的系列文章，文件名统一带 `netty-` 前缀，配图在 `assets/netty-*.svg`。

| # | 文章 |
| --- | --- |
| 01 | [为什么是 Netty：从 BIO 到 Reactor](netty-01-bio-to-reactor.md) |
| 02 | [NIO 与 epoll 底层：Netty 的传输层](netty-02-nio-epoll.md) |
| 03 | [EventLoop 与线程模型：一根线程要照看多少连接](netty-03-eventloop.md) |
| 04 | [ChannelPipeline 与 ChannelHandler：一条双向链表…](netty-04-pipeline-handler.md) |
| 05 | [ByteBuf 与内存管理：谁负责把这块内存还回去](netty-05-bytebuf-memory.md) |
| 06 | [编解码与粘包拆包：把字节流切成消息](netty-06-codec-framing.md) |
| 07 | [Bootstrap 启动流程与参数配置：option 与 childOptio…](netty-07-bootstrap-options.md) |
| 08 | [零拷贝与写入流控：write 之后数据去了哪](netty-08-zero-copy-flow-control.md) |
| 09 | [心跳与断线重连：怎么判断对端已经死了](netty-09-heartbeat-reconnect.md) |
| 10 | [TLS、HTTP/2 与 WebSocket：协议栈在 pipeline 里的…](netty-10-security-protocols.md) |
| 11 | [性能调优与压测：先把口径定下来，再动线程数和分配器](netty-11-tuning-benchmark.md) |
| 12 | [手写一个 RPC：18 字节协议、请求关联与超时预算](netty-12-rpc-framework.md) |
| 13 | [长连接推送系统：从 ChannelGroup 到百万连接的资源账](netty-13-im-push.md) |
| 14 | [HTTP 服务器与 API 网关：编解码、路由与转发的代价](netty-14-http-gateway.md) |
| 15 | [TCP 代理与协议转换：两个 Channel 之间那条容易断的链路](netty-15-tcp-proxy.md) |
| 16 | [物联网接入网关：MQTT 的会话、QoS 与 ack 时机](netty-16-iot-gateway.md) |
| 17 | [源码解析：一次请求的完整生命周期，从 bind 到 doWrite](netty-17-source-lifecycle.md) |
| 18 | [测试与可观测性：怎么证明这条 pipeline 是对的](netty-18-testing-observability.md) |
| 专题 | [从 Netty 到 WebFlux：四层之间，线程、背压和内存各自归谁](netty-19-reactor-netty-webflux.md) |

## JUC 系列

基于 JDK 8 基线、标注 JDK 17 / 21 差异的并发系列，文件名统一带 `juc-` 前缀，配图在 `assets/juc-*.svg`。文中标「实测」的结论都在本机三套 JDK（Liberica 8u462 / 17.0.16 / 21.0.9）上跑过。

| # | 文章 |
| --- | --- |
| 01 | [并发的三个麻烦：可见性、原子性、有序性](juc-01-visibility-atomicity-ordering.md) |
| 02 | [JMM 与 happens-before：编译器能做和不能做的事](juc-02-jmm-happens-before.md) |
| 03 | [synchronized：从对象头到 Monitor，以及什么时候该换 Ree…](juc-03-synchronized.md) |
| 04 | [线程与 ThreadLocal：值到底挂在谁身上](juc-04-thread-threadlocal.md) |
| 05 | [AQS：一个 int 状态位和一条排队链表](juc-05-aqs.md) |
| 06 | [ReentrantLock 与 Condition：公平的代价、可重入的账本](juc-06-reentrantlock-condition.md) |
| 07 | [读写锁与 StampedLock：一个状态位里能装下多少语义](juc-07-readwrite-stampedlock.md) |
| 08 | [五个同步器：state 存在哪，决定它能干什么](juc-08-synchronizers.md) |
| 09 | [LockSupport：一个许可撑起来的等待](juc-09-locksupport.md) |
| 10 | [原子类与 CAS：一次自旋值多少钱](juc-10-atomics-cas.md) |
| 11 | [ConcurrentHashMap 源码：CAS、桶锁与协助扩容](juc-11-concurrenthashmap.md) |
| 12 | [并发容器怎么选：写时复制、无锁队列与阻塞队列的边界](juc-12-concurrent-containers.md) |
| 13 | [ThreadPoolExecutor：七个参数、四道门和一条回收路径](juc-13-threadpoolexecutor.md) |
| 14 | [定时与分治：调度器停摆的两种方式](juc-14-scheduled-forkjoin.md) |
| 15 | [Future 与 CompletableFuture：结果出来之后怎么办](juc-15-future-completablefuture.md) |
| 16 | [虚拟线程：一次 park 之后，线程还剩下什么](juc-16-virtual-threads.md) |
| 17 | [队列、隔离与限流：九个每天都在用的并发模式](juc-17-concurrency-patterns.md) |
| 18 | [四个轮子：线程池、AQS 锁、阻塞队列与异步编排](juc-18-handwritten-components.md) |
| 19 | [死锁、活锁与饥饿：从线程栈里读出并发故障](juc-19-deadlock-diagnosis.md) |
| 20 | [并发测试与性能评估：让偶发问题变成可复现](juc-20-concurrency-testing.md) |

## Spring 系列

| # | 文章 |
| --- | --- |
| 01 | [Spring 与 Spring Boot：地基、装修方案，以及装修方案盖住了什么](spring-01-spring-vs-boot.md) |

## 分布式事务系列

按「先分类，再选方案」的顺序写，文件名统一带 `dtx-` 前缀，配图在 `assets/dtx-*.svg`。文中术语与默认行为按 XA 规范、Seata 2.x、RocketMQ 5.x 的公开文档口径描述；没有标注实测的地方都是机制推演，这一系列没有在具体中间件上做过压测。

| # | 文章 |
| --- | --- |
| 01 | [本地事务的天花板：ACID 为什么出不了进程边界](dtx-01-local-tx-ceiling.md) |
| 02 | [两阶段提交与 XA：prepare 之后那段时间锁住了什么](dtx-02-xa-two-phase.md) |
| 03 | [Seata AT：先斩后奏，靠 undo 表把账翻回来](dtx-03-seata-at.md) |
| 04 | [TCC：三道作业，和三种一定会遇到的事故](dtx-04-tcc.md) |
| 05 | [Saga：长流程的补偿链，和补偿本身失败怎么办](dtx-05-saga.md) |
| 06 | [可靠消息：一张本地消息表就够了](dtx-06-reliable-message.md) |
| 07 | [选型与运维：把「不知道」标上价](dtx-07-choose-and-operate.md) |
