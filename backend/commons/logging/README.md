# commons-logging 模块技术实现细节

本文档说明 `commons-logging` 模块的设计思路、核心组件、日志完整链路、线程安全机制及扩展方式。

---

## 1. 模块概述

`commons-logging` 是 DrizzlePal 后端体系中的日志基础设施模块，面向所有 Java 后端服务（单体 Bootstrap 及各微服务域）。它不直接依赖具体业务，提供以下能力：

- **链路追踪标识（TraceId）**：基于 SLF4J MDC 的线程局部 traceId，贯穿请求全链路。
- **异步日志输出（AsyncLogAppender）**：日志事件先入有界阻塞队列，由后台工作线程批量投递，避免业务线程阻塞。
- **可插拔输出策略（LogOutputStrategy SPI）**：内置文件滚动策略，支持通过 SPI 注册自定义策略（如数据库、消息中间件）。
- **运行日志采集（RuntimeLogCollectorAppender）**：只捕获 `WARN` / `ERROR` 级别事件，带 traceId 入内存缓冲，供域内调度器批量落库。
- **接口/审计日志切面（LogAspect、AuditLogOutputStrategy）**：基于 AOP 拦截接口调用，自动记录请求参数、返回结果、耗时等。

---

## 2. 整体架构

```mermaid
flowchart TD
    subgraph Ingress["请求入口（Web/网关）"]
        TF["TraceIdFilter<br/>Servlet Filter<br/>读取 X-Trace-Id 头 / 生成 UUID"]
        GCF["RequestContextFilterOrder01<br/>网关过滤器<br/>绑定 LogContext"]
    end

    subgraph Biz["业务代码"]
        Controller["Controller / Service"]
        Aspect["LogAspect<br/>AOP 切面<br/>接口/审计日志"]
    end

    subgraph Core["日志核心（本模块）"]
        TraceId["TraceId<br/>MDC 线程局部 traceId"]
        LogContext["LogContext<br/>扩展请求上下文 MDC"]
        Markers["LogMarkers<br/>TRACE / AUDIT 分类 Marker"]
        Appender["AsyncLogAppender<br/>异步 Appender<br/>有界队列 + 后台线程"]
        Strategy["LogOutputStrategy SPI<br/>FileLogOutputStrategy<br/>默认文件滚动策略"]
        Collector["RuntimeLogCollectorAppender<br/>WARN/ERROR 采集入缓冲"]
    end

    subgraph Sink["落盘 / 外部系统"]
        File["{logPath}/{domain}/<file>.log<br/>按天 + 大小滚动，.log.gz 压缩"]
        Buffer["RuntimeLogBuffer<br/>内存有界缓冲<br/>批量落库"]
        Other["自定义策略（SPI）<br/>DB / MQ / ES ..."]
    end

    Ingress --> Core
    Biz --> Core
    Core --> Sink

    style Ingress fill:#e1f5fe,stroke:#01579b
    style Core fill:#fff3e0,stroke:#e65100
    style Sink fill:#e8f5e9,stroke:#1b5e20
```

---

## 3. 核心组件详解

### 3.1 TraceId —— 链路追踪标识

**文件**：`src/main/java/com/drizzlepal/commons/logging/TraceId.java`

基于 SLF4J `MDC` 维护当前线程的 traceId，MDC 键名为 `traceId`，日志 pattern 中通过 `%X{traceId:-}` 引用。

| 方法 | 作用 |
|------|------|
| `getOrCreate(candidate)` | 优先使用候选值（如请求头透传的 `X-Trace-Id`），为空则生成新 UUID 并写入 MDC |
| `getOrCreate()` | 获取当前 traceId，未设置则生成新的 |
| `put(traceId)` | 手动设置 MDC 中的 traceId（空值忽略） |
| `clear()` | 移除当前线程的 traceId |
| `generate()` | 生成 32 位无连字符 UUID |
| `withTraceId(traceId, action)` | 在指定 traceId 上下文中执行，结束后恢复调用前状态 |

**生成规则**：`UUID.randomUUID().toString().replace("-", "")`，即 32 位十六进制字符串。

**典型用法**：由 `TraceIdFilter` 在 Web 请求入口自动接管；消息消费、定时任务等非 Web 场景需手动 `put`/`clear` 或使用 `withTraceId` 包裹。

---

### 3.2 LogContext —— 扩展请求上下文

**文件**：`src/main/java/com/drizzlepal/commons/logging/LogContext.java`

在 `TraceId` 基础上，基于 MDC 封装更多请求元数据，供日志体系统一提取：

| 上下文键 | 含义 | 典型设置位置 |
|----------|------|-------------|
| `traceId` | 链路追踪 ID | `TraceIdFilter`、`RequestContextFilterOrder01` |
| `remoteClientIp` | 远程客户端 IP | 网关过滤器 |
| `deviceId` | 设备 ID | 网关过滤器 |
| `userAgent` | 浏览器 UA | 网关过滤器 |
| `httpPath` / `httpMethod` | HTTP 路径与方法 | 网关过滤器 |
| `httpStatus` | HTTP 状态码 | 全局异常处理器 / 拦截器 |
| `interfaceCode` / `interfaceDesc` | 接口编码 / 描述 | `LogAspect` 切面 |
| `interfaceParams` / `interfaceParams`（截断） | 接口参数（超 100 字符截断） | `LogAspect` 切面 |
| `userId` / `username` | 用户 ID / 用户名 | 认证过滤器 |
| `auditEventType` / `auditPayload` | 审计事件类型 / 载荷 | 审计切面 |
| `domainTraceDesc` / `domainTraceParams` | 域追踪描述 / 参数 | 跨域 Dubbo 调用 |
| `rpcUri` | RPC URI | Dubbo 调用 |
| `traceCostMs` / `traceEndAt` | 追踪耗时 / 结束时间 | 请求结束处理 |
| `gatewayFlag` | 网关标识 | 网关请求标记 |
| `errorCode` | 错误码 | 异常处理 |
| `result` | 返回结果 | 接口切面 |
| `header` | 请求头（JSON） | 网关过滤器 |

所有设置方法最终调用 `MDC.put`，读取通过 `MDC.get`，清理通过 `MDC.clear()`。`LogContext.clear()` 用于请求结束后清空整个 MDC，避免 Tomcat 工作线程复用时残留。

`LogContext.getAll()` 会额外写入 `timestamp` 键（`yyyyMMddHHmmssSSS`），并返回 MDC 副本，用于跨线程上下文传播。

---

### 3.3 LogMarkers —— 日志分类 Marker

**文件**：`src/main/java/com/drizzlepal/commons/logging/LogMarkers.java`

通过 SLF4J `Marker` 区分日志类别，供 `AsyncLogAppender` 按 Marker 路由到不同输出策略，也供 `FileLogOutputStrategy` 按 Marker 拆分日志文件。

| Marker 名 | 含义 | 用途 |
|-----------|------|------|
| `TRACE` | 追踪日志 | 接口调用追踪 |
| `AUDIT` | 审计日志 | 操作审计 |

已知分类集合 `KNOWN_CATEGORIES` 用于 `isKnownCategory()` 判断。自定义分类可通过 `LogMarkers.category(name)` 创建。

---

### 3.4 AsyncLogAppender —— 异步日志输出管道

**文件**：`src/main/java/com/drizzlepal/commons/logging/sink/AsyncLogAppender.java`

继承 Logback `AppenderBase<ILoggingEvent>`，是本模块的核心异步输出组件。

#### 工作原理

```text
业务线程调用 logger.info()
        │
        ▼
AsyncLogAppender.append(event)
        │
        ├─ event.prepareForDeferredProcessing()  ← 固化 MDC/参数/调用栈
        ├─ 若带已知 Marker（AUDIT/TRACE）：enqueueMandatory（阻塞式入队，不丢弃）
        └─ 否则：queue.offer（非阻塞，队列满则丢弃并警告）
        │
        ▼
有界阻塞队列（ArrayBlockingQueue，默认 1024）
        │
        ▼
后台工作线程（drizzlepal-async-log-<domain>）
        │
        ├─ LogContext.threadExtends(event.getMDCPropertyMap())  ← 恢复 MDC
        ├─ resolveStrategy()  ← 按 Marker 路由策略
        └─ strategy.output(event)  ← 最终落盘
```

#### 关键设计点

1. **MDC 固化**：`append()` 中调用 `event.prepareForDeferredProcessing()`，确保 worker 线程格式化时 MDC 已被固化，不会因业务线程提前清理 MDC 而导致 traceId 丢失。
2. **跨线程 MDC 恢复**：`deliver()` 中通过 `LogContext.threadExtends(event.getMDCPropertyMap())` 将日志事件携带的 MDC 副本应用到 worker 线程，保证输出策略能读取到完整的上下文。
3. **强制入队**：带 `AUDIT` / `TRACE` Marker 的日志（如审计、操作日志）使用 `enqueueMandatory()`，队列满时阻塞等待（最多 100ms 重试），不丢弃；普通日志队列满时直接丢弃并累计 `droppedCount`。
4. **优雅停机**：`stop()` 设置 `running = false`，中断 worker 并 `join(maxFlushTimeMs)`，随后 drain 剩余队列事件。

#### 配置属性

| 属性 | 默认值 | 说明 |
|------|--------|------|
| `domain` | 必填 | 日志域，用于日志目录隔离 |
| `strategy` | `file` | 默认输出策略名 |
| `markerStrategies` | 空 | Marker 到策略名映射，如 `AUDIT:db;OPERATION:mq` |
| `queueSize` | 1024 | 日志事件队列容量 |
| `logPath` | `logs` | 日志根路径 |
| `fileName` | `app` | 默认日志文件名 |
| `maxFileSize` | `100MB` | 单个日志文件最大体积 |
| `maxHistory` | 30 | 保留历史天数 |
| `totalSizeCap` | `1GB` | 总滚动体积上限 |
| `pattern` | 内置默认 | 自定义日志格式模板 |
| `charset` | `UTF-8` | 日志文件字符集 |
| `maxFlushTimeMs` | 1000 | 停止时刷新队列最长等待时间 |

---

### 3.5 LogOutputStrategy SPI —— 可插拔输出策略

**文件**：
- `src/main/java/com/drizzlepal/commons/logging/sink/LogOutputStrategy.java`
- `src/main/java/com/drizzlepal/commons/logging/sink/LogOutputStrategies.java`
- `src/main/java/com/drizzlepal/commons/logging/sink/LogOutputStrategyProvider.java`

#### 接口定义

```java
public interface LogOutputStrategy {
    String name();                          // 策略名，如 "file"
    void start(Context context);            // 初始化（打开文件流等）
    void output(ILoggingEvent event);       // 输出一条日志事件
    default void stop() {}                  // 释放资源
}
```

#### 注册与解析

`LogOutputStrategies` 维护一个 `ConcurrentHashMap<String, CopyOnWriteArrayList<LogOutputStrategy>>` 注册表：

1. **Spring Bean 自动注册**：通过 `LogOutputStrategyBeanRegistrar` 在 Spring 容器就绪后批量注册。
2. **SPI 兜底**：通过 `java.util.ServiceLoader` 加载 `META-INF/services` 下的 `LogOutputStrategyProvider` 实现。
3. **解析顺序**：先查注册表，未命中则回退到 SPI。
4. **同名覆盖**：同名策略后注册的会追加到列表（CopyOnWriteArrayList），解析时返回全部匹配策略。

#### 内置策略：FileLogOutputStrategy

**文件**：`src/main/java/com/drizzlepal/commons/logging/sink/FileLogOutputStrategy.java`

默认输出策略，基于 Logback `RollingFileAppender`，按域写入滚动日志文件。

- **文件路径**：`{logPath}/{domain}/{fileName}.log`
- **滚动策略**：`SizeAndTimeBasedRollingPolicy`，按天 + 大小滚动
- **压缩后缀**：`.%d{yyyy-MM-dd}.%i.log.gz`
- **文件拆分**：带已知 Marker（如 `AUDIT`、`OPERATION`）的日志拆分到同名文件（Marker 名小写，如 `audit.log`），无 Marker 的写入默认文件。
- **日志格式**：
  - 无 Marker：`%d %5p [%domain%] [%t] [%X{traceId:-}] %-40.40logger{39} : %m%n%ex`
  - 带 Marker：额外增加 `[%marker]` 分类标识

---

### 3.6 RuntimeLogCollectorAppender —— 运行日志采集

**文件**：`src/main/java/com/drizzlepal/commons/logging/sink/RuntimeLogCollectorAppender.java`

继承 Logback `UnsynchronizedAppenderBase<ILoggingEvent>`，只捕获 `WARN` / `ERROR` 级别事件。

- 从 `event.getMDCPropertyMap()` 提取 `TraceId.KEY`（`traceId`）和 `deviceId`。
- 构造 `RuntimeLog` 实体，入 `RuntimeLogBuffer`（有界缓冲），由域内调度器批量落库。
- 采集链路自身异常不污染业务日志（捕获 `RuntimeException` 后静默忽略）。

`RuntimeLog` 字段包括：`occurredAt`、`level`、`traceId`、`service`、`logger`、`thread`、`message`、`exception`（截断至 8KB）、`deviceId`。

---

### 3.7 LogAspect —— 接口/审计日志切面

**文件**：`src/main/java/com/drizzlepal/commons/logging/sink/LogAspect.java`

基于 Spring AOP，拦截标注了 `@AuditLog` 或 `@TraceLog` 的接口方法：

- 自动记录接口编码、描述、请求参数（超 100 字符截断）、返回结果、耗时。
- 耗时通过 `LogContext.setTraceHappenedAt()` / `getTraceCostMs()` 计算。
- 异常时记录 `errorCode` 与堆栈。

---

### 3.8 工具与自动配置

| 类 | 作用 |
|------|------|
| `LogUtils.java` | 日志工具类（具体方法见源码） |
| `LoggingAutoConfiguration.java` | Spring Boot 日志自动配置入口 |
| `LogOutputStrategyAutoConfiguration.java` | 输出策略自动配置 |
| `AppenderHandleInfraConfig.java` | Appender 基础设施配置 |
| `RuntimeLogCollectorMountInfraConfig.java` | 运行日志采集器挂载配置 |
| `AuditRuntimeLogAutoConfiguration.java` | 审计运行日志自动配置 |
| `AuditLog.java` / `TraceLog.java` | 接口/追踪日志注解 |
| `TraceLogRecord.java` / `TraceLogRequestRecord.java` | 追踪日志记录实体 |
| `DubboRecordReader.java` / `HttpRecordReader.java` | Dubbo / HTTP 记录读取器 |
| `RecordPolicy.java` / `RecordPolicyChecker.java` | 记录策略与检查器 |

---

## 4. 日志完整链路

```mermaid
sequenceDiagram
    participant Client as 浏览器/客户端
    participant TF as TraceIdFilter
    participant GCF as 网关过滤器
    participant Biz as 业务代码
    participant LA as LogAspect
    participant AA as AsyncLogAppender
    participant FLOS as FileLogOutputStrategy
    participant File as 日志文件

    Client->>TF: HTTP 请求 (X-Trace-Id 可选)
    TF->>TF: 读取头 / 生成 UUID → MDC.put("traceId")
    TF->>TF: 响应头回写 X-Trace-Id
    TF->>GCF: 继续过滤器链
    GCF->>GCF: LogContext 绑定 traceId/deviceId/ip 等
    GCF->>Biz: 进入 Controller / Service
    Biz->>LA: @TraceLog / @AuditLog 切面
    LA->>Biz: 执行业务逻辑
    Biz->>AA: logger.info(...) / logger.error(...)
    AA->>AA: prepareForDeferredProcessing() 固化 MDC
    AA->>AA: 入队 (阻塞或非阻塞)
    AA->>AA: 后台 worker 线程取出
    AA->>AA: LogContext.threadExtends() 恢复 MDC
    AA->>FLOS: strategy.output(event)
    FLOS->>File: 写入 {logPath}/{domain}/<file>.log
    TF->>TF: finally: TraceId.clear() / LogContext.clear()
```

---

## 5. 线程安全与 MDC 处理机制

### 5.1 为什么需要 `prepareForDeferredProcessing()`

Logback 的 `ILoggingEvent` 在业务线程中构造时携带 MDC 的“快照引用”。如果业务线程在日志事件入队后、worker 线程消费前调用了 `MDC.clear()`（例如请求结束的 `finally` 块），worker 线程再格式化日志时，`%X{traceId}` 就会读到空值，导致日志中 traceId 为 `-`。

`event.prepareForDeferredProcessing()` 在入队前固化了 MDC 副本、参数数组和调用栈，确保 worker 线程消费时数据完整。

### 5.2 跨线程 MDC 恢复

`AsyncLogAppender.deliver()` 中：

```java
LogContext.threadExtends(event.getMDCPropertyMap());
```

将日志事件携带的 MDC 副本应用到 worker 线程的 MDC，使输出策略（如 `FileLogOutputStrategy`）在格式化时能正确读取 `%X{traceId}`、`%X{deviceId}` 等上下文。

### 5.3 线程清理

请求结束后，`TraceIdFilter` 和 `RequestContextFilterOrder01` 的 `finally` 块分别调用 `TraceId.clear()` 和 `LogContext.clear()`（`MDC.clear()`），彻底清空当前线程 MDC，防止 Tomcat 线程池复用时，下一个请求读取到上一请求的 traceId 或令牌信息（避免越权）。

---

## 6. 日志轮转与压缩

由 `FileLogOutputStrategy` 的 `SizeAndTimeBasedRollingPolicy` 实现：

- **按天滚动**：文件名模式 `{dir}/{targetFileName}.%d{yyyy-MM-dd}.%i.log.gz`
- **按大小滚动**：单个文件超过 `maxFileSize`（默认 `100MB`）时滚动
- **保留天数**：`maxHistory`（默认 30 天）
- **总量上限**：`totalSizeCap`（默认 `1GB`）
- **压缩**：滚动后的历史文件自动 gzip 压缩（`.gz` 后缀）

> 注意：本模块的 `commons/logging` 日志轮转由 Logback 策略实现；若指前端 `src/lib/server/logging/file-logger.ts` 的自动压缩与过期删除，那是前端 Node.js 日志写入器，另一套实现（见前端 `docs/requirements/20261231-日志自动压缩与过期删除-v1.0.md`）。

---

## 7. 扩展点

### 7.1 自定义输出策略

实现 `LogOutputStrategy` 接口，并通过以下任一方式注册：

**方式 A：Spring Bean（推荐）**

```java
@Component
public class DbLogOutputStrategy implements LogOutputStrategy {
    @Override
    public String name() { return "db"; }
    @Override
    public void start(Context context) { /* 初始化数据库连接 */ }
    @Override
    public void output(ILoggingEvent event) { /* 写入数据库 */ }
}
```

Spring 容器就绪后，`LogOutputStrategyBeanRegistrar` 会自动将其注册到 `LogOutputStrategies.REGISTRY`。

**方式 B：SPI 兜底**

在 `META-INF/services/com.drizzlepal.commons.logging.sink.LogOutputStrategyProvider` 中注册实现类：

```java
public class CustomProvider implements LogOutputStrategyProvider {
    @Override
    public List<LogOutputStrategy> create(String name) {
        if ("custom".equals(name)) {
            return List.of(new CustomLogOutputStrategy());
        }
        return null;
    }
}
```

### 7.2 Marker 路由策略

在 `AsyncLogAppender` 配置 `markerStrategies`，如：

```xml
<markerStrategies>AUDIT:db;OPERATION:mq</markerStrategies>
```

带 `AUDIT` Marker 的日志会同时投递到 `file`（默认）和 `db` 策略；带 `OPERATION` Marker 的投递到 `file` 和 `mq`。

---

## 8. 配置要点

### 8.1 Logback 配置示例

```xml
<configuration>
    <appender name="ASYNC" class="com.drizzlepal.commons.logging.sink.AsyncLogAppender">
        <domain>auth</domain>
        <strategy>file</strategy>
        <queueSize>2048</queueSize>
        <logPath>/var/log/drizzlepal</logPath>
        <fileName>auth-server</fileName>
        <maxFileSize>100MB</maxFileSize>
        <maxHistory>30</maxHistory>
        <totalSizeCap>5GB</totalSizeCap>
        <markerStrategies>AUDIT:db</markerStrategies>
    </appender>

    <root level="INFO">
        <appender-ref ref="ASYNC" />
    </root>
</configuration>
```

### 8.2 日志格式模板

- 无 Marker：`%d{yyyy-MM-dd HH:mm:ss.SSS} %5p [%domain%] [%t] [%X{traceId:-}] %-40.40logger{39} : %m%n%ex`
- 带 Marker：额外增加 `[%marker]`

可通过 `<pattern>` 覆盖，其中 `%domain%` 会被替换为实际的日志域名。

---

## 9. 使用规范与注意事项

1. **自定义线程池**：若在新线程（如 `CompletableFuture`、`@Async`、线程池）中记录日志，traceId 不会自动随线程传递。请使用 `TraceId.withTraceId(traceId, () -> { ... })` 包裹，或在提交任务前手动 `MDC.put("traceId", traceId)`。
2. **Dubbo 跨服务调用**：跨服务时需在 RPC 上下文中显式携带 traceId，下游服务的 `TraceIdFilter` 会再次从请求头读取。
3. **队列满策略**：普通日志在队列满时会被丢弃并累计 `droppedCount`；带 `AUDIT`/`TRACE` Marker 的日志会阻塞等待，确保不丢失关键审计日志。
4. **线程清理**：所有自定义过滤器或拦截器若向 MDC 写入了数据，请在 `finally` 块中调用 `LogContext.clear()` 或 `TraceId.clear()`，避免线程复用残留。
5. **日志路径隔离**：不同服务域应配置不同的 `domain`，避免日志文件混写；`domain` 同时用作日志子目录名。
6. **MDC 键冲突**：`LogContext` 的所有键均以类名简单名作为前缀（如 `LogContext.traceId`），与 `TraceId.KEY`（`traceId`）不同，二者并存不冲突。

---

## 10. 相关文件索引

| 路径 | 说明 |
|------|------|
| `src/main/java/com/drizzlepal/commons/logging/TraceId.java` | 链路追踪标识工具（MDC） |
| `src/main/java/com/drizzlepal/commons/logging/LogContext.java` | 扩展请求上下文（MDC 封装） |
| `src/main/java/com/drizzlepal/commons/logging/LogMarkers.java` | 日志分类 Marker（TRACE/AUDIT） |
| `src/main/java/com/drizzlepal/commons/logging/LogUtils.java` | 日志工具类 |
| `src/main/java/com/drizzlepal/commons/logging/RuntimeLog.java` | 运行日志记录实体 |
| `src/main/java/com/drizzlepal/commons/logging/RuntimeLogBuffer.java` | 运行日志内存缓冲 |
| `src/main/java/com/drizzlepal/commons/logging/sink/AsyncLogAppender.java` | 异步日志 Appender（核心） |
| `src/main/java/com/drizzlepal/commons/logging/sink/FileLogOutputStrategy.java` | 默认文件滚动输出策略 |
| `src/main/java/com/drizzlepal/commons/logging/sink/LogOutputStrategy.java` | 输出策略 SPI 接口 |
| `src/main/java/com/drizzlepal/commons/logging/sink/LogOutputStrategies.java` | 策略注册表 |
| `src/main/java/com/drizzlepal/commons/logging/sink/LogOutputStrategyProvider.java` | 策略 SPI 工厂 |
| `src/main/java/com/drizzlepal/commons/logging/sink/RuntimeLogCollectorAppender.java` | WARN/ERROR 采集 Appender |
| `src/main/java/com/drizzlepal/commons/logging/sink/LogAspect.java` | 接口/审计日志 AOP 切面 |
| `src/main/java/com/drizzlepal/commons/logging/sink/AuditLogOutputStrategy.java` | 审计日志输出策略 |
| `src/main/java/com/drizzlepal/commons/logging/annotation/AuditLog.java` | 审计日志注解 |
| `src/main/java/com/drizzlepal/commons/logging/annotation/TraceLog.java` | 追踪日志注解 |
| `src/main/java/com/drizzlepal/commons/logging/LoggingAutoConfiguration.java` | 日志自动配置 |
| `src/main/java/com/drizzlepal/commons/logging/LogOutputStrategyAutoConfiguration.java` | 输出策略自动配置 |