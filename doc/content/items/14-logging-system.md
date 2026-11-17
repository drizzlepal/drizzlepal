# 系统日志体系：入口、缓冲与允许丢弃的诚实

> 归档自 `content-001`｜标签：工程实践、架构

审计最容易在演示里成功、在半年后失败。演示时你能翻出「管理员昨天改了什么」，半年后同一个问题会变成：表里确实有一条记录，但没人知道它属于哪次请求、成功还是失败、跟哪次发布有关。audit 域这一版的目标不是多埋几个点，是让三类记录各自有清楚的生存权——谁写、写多快、满了怎么办、丢了怎么知道。

## 一、先把生存权分开

日志表不是业务表的影子。业务表关心可变的当前状态，靠外键和事务保证一致；日志表只许追加，靠「没有修改入口」保证可信。落到三张表上：

| 表 | 主键 | 谁写 | 记什么 |
| --- | --- | --- | --- |
| `operation_logs` | `varchar(64)`，写入方生成 | 注解切面 → 日志管道 | 后台写操作：操作者、模块/动作、方法、路径、参数 JSON 摘要、结果、耗时、IP/UA/设备 |
| `audit_logs` | `varchar(64)`，写入方生成 | `LogUtils.audit(eventType, payload)` | 认证事件：登录成功/失败/锁定、登出、refresh 被拒 |
| `runtime_logs` | `bigint` 自增 | logback Appender 直写 | 运行期 WARN/ERROR、堆栈、traceId、服务名 |

三张表的持久化对象都不继承 `BaseAuditDO`，这不是漏了：那套基类提供 `deleted`、`updated_by`、`deleted_at`，而日志不该有这些列。对照一下 risk 域：它的 `risk_rule` 继承 `BaseAuditDO`，所以后面要专门补一个 changeset 加 `deleted_by` / `deleted_at`。同一个仓库里两种选择并存，说明这不是基类的默认行为，是有人想过。

`runtime_logs` 用自增 `bigint` 是这组表里唯一的例外，原因很实在：它由 logback Appender 直接入队，不经过领域层，没有一个生成 UUID 的地方，让数据库发号最省事。代价是主键不连续、也不能跨库比较先后——真要按时间排，得看 `occurred_at`。

顺带纠正一个容易记错的名字：认证审计表叫 `audit_logs`，不是 `login_logs`。它记的不只是登录，还有登出和 refresh 拒绝。

![三条入口汇入一条日志管道：两级缓冲，一级保成功、二级满了就丢](assets/14-log-pipeline.svg)

## 二、入口：一个注解，两套语义

结构化操作日志的主入口是 `@TraceLog`。`LogAspect` 用环绕通知包住方法，在 `finally` 里采集：方法签名、参数（序列化成 JSON 放进 `LogContext`）、`@Operation.summary()` 或「内部调用」、以及 HTTP / Dubbo 两种上下文。上下文读取分两条路：`DubboRecordReader` 先试，拿不到再 `HttpRecordReader`，都没有就用方法签名兜底——这样同一个切面在单体、微服务、纯内部调用三种形态下都能用。

采集放在 `finally` 里，是因为失败的操作同样要留痕：`catch` 里先 `LogContext.setErrorCode(...)`，再把异常原样抛出，业务逻辑不受影响。切面里还有一层 `sanitizeParam`，把 `InputStream`/`OutputStream`/`MultipartFile` 和 Servlet 请求这类不能安全序列化的参数换成占位描述。不换的话，fastjson2 反射 `RequestFacade` 会在 `finally` 里抛异常，把一次本来成功的请求变成 500。

注解带三个参数，其中 `recordPolicy` 是最容易被忽略的那个：`ALWAYS` 全记，`NEVER` 不记，`RATE_LIMIT` 按路径限流，默认 60 秒一次。站长大屏那种每几秒轮询一次的接口，如果不限流，操作日志表会被它一个人写满。

另一个注解 `@AuditLog` 是空的，切面只记一行方法签名。两个注解并存不是历史包袱，是粒度选择：想留参数和结果用 `@TraceLog`，只想留「这个动作发生过」用 `@AuditLog`。

**兜底拦截器曾经存在，现在没有了。** 早期版本里有个 `AdminOperationAuditInterceptorInfraConfig`：`afterCompletion` 阶段判非 `GET`/`HEAD`、跳过标了 `@TraceLog` 的方法、命中黑名单 URI（站长大屏取数那类）静默丢弃，参数从 `parameterMap` 拼摘要。它在把采集统一进日志管道的那次重构里被删掉了，提交说明写的是「清理冗余的 WebMvc 拦截器配置」。

删得有道理，也有代价。道理是同一个动作不可能被记两遍，摘要只剩一条实现路径。代价有两层，浅的一层好说，深的一层不太好说。

浅的是：「新接口忘了加注解」从此没有第二道网——`/api/admin/**` 下的写操作只要没标注解，就不进 `operation_logs`。`@TraceLog` 的 javadoc 里还写着「未标注的写请求由兜底拦截器记录」，那行注释没跟上代码；现在要补的是注解，不是指望兜底。

深的是脱敏。`AuditParamsDigestInfraConfig` 那套「敏感键遮蔽 + 超 1024 字符截断」是写好的——`password`、`token`、`secret`、`authorization`、`refreshtoken`、`credential` 都遮成 `***`——而当初调它的正是那个拦截器。拦截器一走，这个工具就只剩测试在调；切面这条路走的是 `LogUtils.toJson`，参数原样序列化。一个接收 `password` 字段的管理端接口，摘要里就是明文。这是当前最该先修的一处，比再补多少埋点都重要：工具在仓库里，缺的是把它接进 `AuditLogOutputStrategy` 那一行。

入口之后是一条固定管道，所有域共用：

```text
@TraceLog / @AuditLog
  → LogContext（参数摘要、接口描述、traceId、操作者）
  → LogUtils.trace / LogUtils.audit（带 Marker 的日志事件）
  → AsyncLogAppender（按 Marker 路由）
  → AuditLogOutputStrategy
  → LogRpcApi（单体本地 bean / 微服务 Dubbo Reference）
  → 入队
```

这条管道的好处是解耦的方向对了：业务域只认识 `LogUtils`，不认识 audit 域的任何类型；audit 域换成 Dubbo 也不影响调用方。

## 三、两级缓冲：一级保成功，二级才允许丢

从日志事件到入库之间有两道队列，语义却不一样。我一开始把两道都当成「满了就丢」，直到把 `append` 的分支读完才发现不是。

第一道在 `AsyncLogAppender` 里，默认 1024 的 `ArrayBlockingQueue`，配一个后台守护线程消费。`append` 先看事件带不带已知类别的 Marker（AUDIT / OPERATION / TRACE）：带 Marker 的走 `enqueueMandatory`，队列满时每 100ms 试一次，**直到放进去为止，不丢**；不带 Marker 的普通日志才 `offer` 失败即丢，并累加 `droppedCount` 打一条 warn。

为什么要把两类分开：审计事件丢了补不回来，文件日志少一行还有滚动的历史文件。前者必须成功，后者可以牺牲。

这条「必须成功」有代价，得说清楚：消费端（输出策略）一旦慢下来，背压会顺着队列传回业务线程，业务线程就在 `append` 里等。代码里没有等待上限——理论上可以一直等下去，直到 appender 停止（此时走同步投递兜底）。要不要给一个上限、超了之后是丢还是记一笔「采集失败」，是下一个要做的决定，现在没做。

两个实现细节值得记下来，它们都是踩过才会想到的：

- worker 线程自己打日志时不能等自己消费，否则死锁。所以 `enqueueMandatory` 先判 `Thread.currentThread() == worker`，是就直接同步投递；
- `deliver` 里先 `LogContext.threadExtends(event.getMDCPropertyMap())`，把 MDC 还原到 worker 线程。不还原的话，策略里取 traceId 全是 `null`——主线程的请求早结束了，MDC 已经清掉。

第二道是 `AuditIngestAppDto`，三个 `ConcurrentLinkedQueue`（操作、认证、运行日志各一条），每条上限 4096。这里满了就直接丢，只做一件事：`AtomicLong` 加一。**「允许丢弃」真正发生的地方是这一层**，不是上一层的队列。

调度器每 2 秒（`drizzlepal.audit.flush-interval-ms`，默认 2000）冲刷一次，单表每批最多 500 条。批量的意义在于把 2 秒内的突发摊平成少量往返，而不是一条日志一次 insert。

这套设计里，「允许丢」和「丢了多少」是同一件事的两面。`AuditIngestAppService` 暴露了 `droppedSoFar()` 和 `pendingSnapshot()`；调度器每次冲刷后，只要落库数或丢弃数有一个大于零，就打一条 debug 把两个数一起报出来。没有这个数，有界丢弃就退化成悄悄丢——那才是真正不可接受的部分。

**这里有个还没补完的口子**：`droppedCount` 是进程内的，重启归零，也没有暴露成指标或告警，现在只能靠翻日志看。要让它成为可运维的信号，得再加一层（Micrometer 计数或定时上报），这件事没做。

## 四、运行日志：程序化挂 Appender

`runtime_logs` 的采集不靠改配置文件。`RuntimeLogCollectorMountInfraConfig` 实现 `SmartLifecycle`，在 `start()` 里 new 一个 `RuntimeLogCollectorAppender`，命名 `AUDIT_RUNTIME_COLLECTOR`，挂到 root logger 上；`stop()` 时从 `attached` 列表里逐个 `detachAppender` 并停掉。`logback-spring.xml` 一行没改。

为什么不用 XML：那是每个服务各自维护的文件，往里塞一段审计采集，等于把 audit 域的类名写进十几个服务的配置；而且测试上下文里重复加载会重复挂载。跟着 `SmartLifecycle` 起停，这两个问题都不存在。

Appender 自己的规矩：

- 只收 `WARN` 和 `ERROR`，`INFO` 直接 return——运行日志表不是 access log 的备份；
- `traceId` 从 MDC 取，取不到就是 `null`，不强求（不是每条 WARN 都在请求线程里）；
- 堆栈超 8192 字符截断，避免单行超限；
- `append` 里 catch `RuntimeException` 并吞掉——采集链路自己出错，不能污染它正在观察的那条日志。

装配是有条件的：`@ConditionalOnClass(AuditIngestAppService.class)` 加 `@ConditionalOnBean`。gateway 这类没有 audit 域的服务，类路径上没有那个 Bean，自动跳过。这个条件写在自动配置类里，不靠各服务自己记得排除。

代价也要说：root logger 上多一个 appender，意味着所有 WARN/ERROR 都要多走一次 MDC 读取和消息格式化。量不大，但它确实在热路径上。

![运行日志：SmartLifecycle 挂载 Appender，只收 WARN/ERROR，一行 XML 没改](assets/14-runtime-log.svg)

## 五、查得到才算记录

日志写完不算完，能按权限查到才算。管理端入口是 `/api/admin/logs/{operations,logins,runtime,trace,stats}`，每个用例第一行是 `ensureResourceGranted(userId, "api.admin.logs.*")`——动作级权限在应用层统一校验，数据权限另由 `data_permission_policies` 表达。前端隐藏按钮不算一层。

`trace` 视图是这套表真正的用处：给一个 traceId，把操作、认证、运行三路按时间拼成一条线，每路最多取 200 条。上限是防「一个 traceId 打了一万条日志」把页面拖死，不是防人。

traceId 本身由 `TraceIdFilter` 负责：请求头带 `X-Trace-Id` 就透传，没有就新建，响应头回写；`finally` 里清 `TraceId` 和 `TokenContext`。后者是必须的——Tomcat 复用工作线程，令牌载荷是线程级缓存，不清理的话下一个未认证请求会命中上一个请求残留的令牌。

保留期 90/90/30 天（操作/认证/运行），每日 03:30 物理删除。审计不是永久保存，是「在保留期内可查」，这个前提最好在需求阶段就说明白。

## 六、这笔账

把写日志做成与业务同生共死的强事务，一次日志库抖动就能让一笔正常交易失败。为记功而误本业，审计就背叛了自己。

所以真正的取舍是：在 ingest 这一层接受某些窗口的记录缺失，换业务不被日志拖死；同时把缺口做成可读的数（`droppedSoFar`），而不是假装它不存在。有界、可丢、自报家底，三件事缺一件这套设计就不成立。

而 appender 那一层宁可让业务线程等，也不丢——两层对待失败的方式不同，正好说明「哪里可以丢」是个逐层判断的问题，没有全局答案。

还有一条底线：别相信「日志可以事后补」。后补的不是历史，是申辩。

## 七、动手前先问四句

1. 这条记录谁写——注解还是日志管道？两处都写就是重复；想再补一个拦截器之前，先想清楚它和注解谁来判「已记录」。
2. 队列满了什么行为？`finally` 的清理点在哪？这两个问题不回答，就别急着加缓冲。
3. 丢了怎么知道？没有计数和出口的「有界队列」，等于一个黑洞。
4. 保留多久、谁能查？保留期和权限是设计的一部分，不是上线后再说的事。
