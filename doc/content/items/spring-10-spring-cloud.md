# Spring Cloud 微服务治理：配置、发现、网关、熔断、追踪、事务

> 标签：Spring Cloud、Config、Discovery、Gateway、Resilience4j、Micrometer Tracing、Seata、@RefreshScope

微服务拆分后，原来单体里靠方法调用解决的事，全变成了网络调用。网络不稳定、配置分散、服务实例动态变化、调用链路跨进程、事务跨数据源——每一项单独看都有成熟方案，但把它们拼在一起跑在生产环境，才是 Spring Cloud 要解决的问题。这篇不讲概念堆砌，讲组件怎么串起来、关键类在哪、坑在哪里。

## 一、配置中心：Config Server / Client 与 @RefreshScope

配置中心的核心矛盾是：**配置变了，正在跑的 Bean 怎么知道？**

Spring Cloud Config Server 把配置存 Git / Nacos / Vault，Client 启动时拉取，后续通过 `/actuator/refresh` 端点触发更新。关键机制在 `ConfigClientWatch`（轮询）或 Nacos 的长轮询推送，收到变更后发布 `EnvironmentChangeEvent`，`ConfigurationPropertiesRebinder` 重新绑定 `@ConfigurationProperties` Bean，`@RefreshScope` 标记的 Bean 被标记为脏，下次访问时由 `RefreshScope` 代理重新创建。

```java
@RefreshScope
@Component
public class RateLimitConfig {
    @Value("${gateway.rate-limit:100}")
    private int limit;

    public int getLimit() { return limit; }
}
```

`@RefreshScope` 的实现是 `RefreshScope` 实现 `Scope` 接口，`get(String name, ObjectFactory<?> factory)` 里把 Bean 存在 `Map<String, BeanLifecycleWrapper>`，刷新时调用 `destroy()` 清理旧实例，下次 `get()` 走工厂重建。**注意**：原型作用域 `@Scope("prototype")` 配合 `@RefreshScope` 会导致每次刷新都新建，且旧实例若持有非托管资源（连接池、线程池）需自己在 `@PreDestroy` 里清理。

Config Server 端的加密解密用 `TextEncryptor`，启动参数 `--encrypt.key=` 或环境变量 `ENCRYPT_KEY`。生产环境建议把加密密钥放 KMS，别写配置文件。

**常见坑**：
1. `@Value` 直接注入字段不会自动刷新，必须配合 `@RefreshScope` 且通过代理访问（构造器注入的 final 字段更不行）。
2. `spring.cloud.config.fail-fast=true` 启动时配置拿不到直接炸，避免拿到旧配置跑起来。
3. Nacos 做配置中心时，`spring.config.import=nacos:xxx` 优先级高于本地 `application.yml`，覆盖顺序容易搞反。

### 深入：配置刷新的完整事件链

从 Nacos 推送到 Bean 重建，中间经历了这些类：

```
NacosConfigService.listener() 
  → ConfigClientWatch/LongPollingService 接收推送
  → PropertySourceLocator.locate() 重新拉取 PropertySource
  → StandardEnvironment.propertySources.replace() 替换配置源
  → EnvironmentChangeEvent 发布（由 ConfigClientContext 监听）
  → ConfigurationPropertiesRebinder.onApplicationEvent()
  → Rebind 所有 @ConfigurationProperties Bean
  → RefreshScope.refreshAll() 标记所有 @RefreshScope Bean 为脏
  → 下次代理调用时 RefreshScope.get() → destroy() → factory.getObject() 重建
```

**关键源码路径**：
- `org.springframework.cloud.context.scope.refresh.RefreshScope`：核心 Scope 实现
- `org.springframework.cloud.context.properties.ConfigurationPropertiesRebinder`：重绑定入口
- `org.springframework.cloud.config.client.ConfigClientWatch`：Git 后端轮询监听
- `com.alibaba.cloud.nacos.NacosConfigManager`：Nacos 长轮询 + 本地缓存

**原型 Bean 陷阱**：`@RefreshScope` + `@Scope("prototype")` 时，每次刷新触发 `destroy()`，但原型 Bean 不由容器管理生命周期，`destroy()` 里拿不到实例。解决：要么不用原型，要么自己维护 `Map<String, Object>` 并在 `@PreDestroy` 里清理。

### 多环境配置隔离实战

```yaml
# nacos 配置 dataId 设计
spring:
  cloud:
    nacos:
      config:
        server-addr: nacos:8848
        namespace: ${SPRING_PROFILES_ACTIVE:dev}  # namespace 隔离环境
        group: DEFAULT_GROUP
        file-extension: yaml
        shared-dataids: common.yml,metrics.yml    # 共享配置
        refreshable-dataids: common.yml,metrics.yml
```

共享配置 `common.yml` 里放通用中间件地址、公共限流阈值；服务独有配用各自 `dataId`。`refreshable-dataids` 显式声明哪些支持热刷新，避免全量刷新抖动。

### 刷新不生效排查清单

| 现象 | 可能原因 | 排查命令 |
|------|----------|----------|
| `@Value` 不刷新 | 缺 `@RefreshScope` 或非代理访问 | `curl -X POST /actuator/refresh` 看返回 keys |
| `@ConfigurationProperties` 不刷新 | 类未被 `ConfigurationPropertiesRebinder` 扫描 | `/actuator/configprops` 确认前缀匹配 |
| 刷新后旧值仍在 | Bean 持有非托管资源未清理 | 检查 `@PreDestroy` 逻辑 |
| Nacos 推送收不到 | 客户端长轮询断开、空推送保护 | `nacos.naming.push.empty-protection=true` |
| 加密配置解密失败 | `ENCRYPT_KEY` 不一致 | Config Server 日志看 `TextEncryptor` 报错 |

![Spring Cloud 核心组件分层与数据流](assets/spring-10-architecture.svg)

---

## 二、服务发现：DiscoveryClient 抽象与 Nacos / Eureka 实现

服务发现的本质是：**客户端怎么拿到可用实例列表，且列表怎么保持接近实时？**

`DiscoveryClient` 是接口，`getInstances(String serviceId)` 返回 `List<ServiceInstance>`。`NacosDiscoveryClient` 通过 Nacos SDK 订阅服务变更，本地维护 `ConcurrentHashMap<String, List<ServiceInstance>>` 缓存，心跳上报由 `NacosAutoServiceRegistration` 定时任务完成。`EurekaClient` 则用 `EurekaClientConfig` 配置注册中心 URL，`DiscoveryClient` 实现里封装了 `Applications` 缓存和定时刷新。

```java
@Autowired
private DiscoveryClient discoveryClient;

public List<ServiceInstance> getHealthyInstances(String serviceId) {
    return discoveryClient.getInstances(serviceId).stream()
        .filter(ServiceInstance::isSecure)  // 或自定义健康判断
        .toList();
}
```

**关键区别**：
- Nacos：AP 模型，最终一致性，客户端缓存可能读到旧实例，需配合 `nacos.client.ip` / `nacos.client.port` 做精准注册。
- Eureka：CP 模型（自我保护模式下趋向 AP），Server 端维护注册表，客户端每 30s 全量拉取 + 增量轮询。

**生产建议**：
1. 关掉 Eureka 客户端缓存刷新日志：`eureka.client.log-delta-diff=false`。
2. Nacos 客户端配置 `nacos.naming.push.empty-protection=true` 防止空推送把本地缓存清空。
3. 服务实例下线优雅停机：`@PreDestroy` 里调用 `serviceRegistry.deregister(registration)`，并等待心跳周期结束，避免流量打到已停实例。

### NacosDiscoveryClient 源码级解析

```java
// 简化版核心逻辑
public class NacosDiscoveryClient implements DiscoveryClient {
    
    private final NamingService namingService;
    private final ConcurrentMap<String, List<ServiceInstance>> serviceInstanceCache = new ConcurrentHashMap<>();
    
    @Override
    public List<ServiceInstance> getInstances(String serviceId) {
        // 1. 先读本地缓存
        List<ServiceInstance> cached = serviceInstanceCache.get(serviceId);
        if (cached != null && !cached.isEmpty()) {
            return cached;
        }
        // 2. 缓存为空，同步拉取
        return fetchInstancesFromServer(serviceId);
    }
    
    // 订阅服务变更，EventListener 回调更新缓存
    public void subscribe(String serviceId, EventListener listener) {
        namingService.subscribe(serviceId, group, event -> {
            if (event instanceof NamingEvent) {
                List<Instance> instances = ((NamingEvent) event).getInstances();
                serviceInstanceCache.put(serviceId, convert(instances));
                listener.onEvent(event);  // 触发 LoadBalancer 缓存刷新
            }
        });
    }
}
```

**缓存一致性陷阱**：Nacos 客户端缓存是**最终一致**的。网络分区时，客户端可能持有已下线实例。负载均衡层（`ReactiveLoadBalancer`）会在请求失败时触发 `ServiceInstanceListSupplier` 刷新，但这有延迟。生产建议：
- 开启 `nacos.naming.cache.regions` 多区域缓存
- 配置 `nacos.client.naming.failed.watch.count=3` 连续 3 次失败才剔除
- 结合 `Retry` + `CircuitBreaker` 容忍短暂不一致

### Eureka 客户端缓存机制

```java
// EurekaClient 核心缓存
public class DiscoveryClient implements EurekaClient {
    
    private final Applications applications = new Applications();  // 本地注册表缓存
    private final CacheRefresher cacheRefresher;  // 定时全量/增量刷新
    
    // 启动时首次全量拉取
    public void fetchRegistry() {
        Applications apps = eurekaHttpClient.getApplications();
        applications.setApplications(apps.getRegisteredApplications());
    }
    
    // 增量刷新：只拉取变更
    public void refreshRegistry() {
        Applications delta = eurekaHttpClient.getDelta();
        applications.applyDelta(delta);
    }
}
```

**自我保护模式**：Eureka Server 统计最近 15 分钟心跳续约率，若低于阈值（默认 0.85），进入自我保护，**不再剔除过期实例**。这保护了网络抖动时的可用性，但会导致客户端缓存有脏数据。关闭：`eureka.server.enable-self-preservation=false`（仅推荐单机测试）。

---

## 三、网关：Spring Cloud Gateway 的 RouteLocator 与 GatewayFilter 链

Gateway 不是 Servlet，是 **WebFlux + Netty**，请求处理全链路响应式。核心两类组件：`RouteLocator` 定义路由规则，`GatewayFilter` 链做横切逻辑。

```java
@Bean
public RouteLocator customRoutes(RouteLocatorBuilder builder) {
    return builder.routes()
        .route("order-service", r -> r
            .path("/api/order/**")
            .filters(f -> f
                .stripPrefix(1)
                .circuitBreaker(c -> c.setName("order-cb").setFallbackUri("forward:/fallback/order"))
                .retry(retry -> retry.setRetries(3).setMethods(HttpMethod.GET))
                .requestRateLimiter(rl -> rl.setKeyResolver(userKeyResolver())))
            .uri("lb://order-service"))
        .build();
}
```

**RoutePredicateFactory**：`Path`、`Header`、`Query`、`Method`、`Host`、`Cookie`、`RemoteAddr`、`Weight`、`Before`/`After`/`Between`。组合用 `and()`/`or()`/`negate()`。

**GatewayFilter 分类**：
- `GlobalFilter`：全局生效，`Ordered` 控制顺序。内置 `NettyRoutingFilter`（转发）、`WebSocketRoutingFilter`、`ForwardRoutingFilter`、`LoadBalancerClientFilter`（lb:// 解析）、`ReactiveLoadBalancerClientFilter`（ReactiveLoadBalancer）。
- `GatewayFilterFactory`：按路由配置。常用：`StripPrefix`、`AddRequestHeader`/`AddResponseHeader`、`RequestRateLimiter`、`Retry`、`CircuitBreaker`、`RewritePath`、`MapRequestContext`。

**熔断在 Gateway 里怎么接入**：`SpringCloudCircuitBreakerFilter` 里用 `CircuitBreakerFactory` 创建 `Resilience4jCircuitBreaker`，包装 `filter.exchange()` 调用。熔断打开时走 `fallbackUri`（支持 `forward:` 內部转发、`lb://` 另一服务、静态响应）。

**负载均衡**：`ReactiveLoadBalancer` 接口，`RoundRobinLoadBalancer`、`ZoneAwareLoadBalancer`、`RandomLoadBalancer`。`ServiceInstanceListSupplier` 从 `DiscoveryClient` 拿实例列表，缓存刷新由 `FixedDelayTaskScheduler` 控制。自定义策略实现 `ReactiveLoadBalancer<ServiceInstance>` 并 `@Primary` 注册。

**坑点**：
1. `lb://` 依赖 `LoadBalancerClientFilter`，它在 `NettyRoutingFilter` 之前，顺序由 `Ordered` 决定。自定义 `GlobalFilter` 若要在负载均衡后改请求，`order` 必须大于 `LoadBalancerClientFilter`（-10150）。
2. `RequestRateLimiter` 默认用 `PrincipalNameKeyResolver`，未登录请求会拿到 `anonymous` 导致限流失效，需自定义 `KeyResolver` 基于 IP 或 Header。
3. Netty 事件循环阻塞：Filter 链里不能做阻塞 IO（JDBC、HTTP 客户端同步调用），必须用 `WebClient` 或 `R2DBC`。

### GatewayFilter 链执行顺序详解

```
请求进入 Netty
  → HttpWebHandlerAdapter (WebFlux 入口)
  → FilteringWebHandler (Gateway 核心 Handler)
  → 按 Order 升序执行 GlobalFilter 链
      Order=-2147483648: RemoveCachedBodyFilter
      Order=-2147482648: AdaptCachedBodyGlobalFilter
      Order=-10000:   NettyRoutingFilter (转发，最后执行)
      Order=-10150:   LoadBalancerClientFilter (lb:// 解析)
      Order=-10100:   ReactiveLoadBalancerClientFilter (ReactiveLoadBalancer)
      Order=-1:       ForwardRoutingFilter
      Order=0:        RouteToRequestUrlFilter
      Order=1:        WebsocketRoutingFilter
      Order=10000:    业务自定义 GlobalFilter
  → 路由匹配成功后，执行该路由的 GatewayFilterFactory 链
      顺序：配置文件声明顺序
  → NettyRoutingFilter 真正发起 HTTP 请求
  → 响应回写
```

**自定义 GlobalFilter 实战**：记录请求耗时、注入 TraceId

```java
@Component
@Order(-1000)  // 在 LoadBalancerClientFilter 之后，NettyRoutingFilter 之前
public class TraceGlobalFilter implements GlobalFilter, Ordered {
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String traceId = exchange.getRequest().getHeaders().getFirst("X-Trace-Id");
        if (traceId == null) {
            traceId = UUID.randomUUID().toString().replace("-", "");
        }
        // 传给下游
        ServerHttpRequest mutated = exchange.getRequest().mutate()
            .header("X-Trace-Id", traceId)
            .build();
        
        return chain.filter(exchange.mutate().request(mutated).build())
            .doOnSuccess(v -> {
                // 响应头回传 traceId
                exchange.getResponse().getHeaders().add("X-Trace-Id", traceId);
            });
    }
}
```

### 限流 KeyResolver 实战

```java
@Bean
public KeyResolver userKeyResolver() {
    return exchange -> {
        // 优先用户 ID，其次 IP
        String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
        if (StringUtils.hasText(userId)) {
            return Mono.just("user:" + userId);
        }
        String ip = exchange.getRequest().getRemoteAddress() != null 
            ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress() 
            : "unknown";
        return Mono.just("ip:" + ip);
    };
}
```

配合 `RequestRateLimiterGatewayFilterFactory`，使用 Redis 令牌桶（`spring-boot-starter-data-redis-reactive` + `ReactiveRateLimiter`）。

---

## 四、熔断与限流：Resilience4j 状态机与 Sentinel 对比

熔断器核心是**状态机**：CLOSED → OPEN → HALF_OPEN → CLOSED/OPEN。Resilience4j 的 `CircuitBreaker` 用 `CircuitBreakerStateMachine` 维护状态，滑动窗口统计失败率。

```java
@Bean
public CircuitBreakerRegistry circuitBreakerRegistry() {
    CircuitBreakerConfig config = CircuitBreakerConfig.custom()
        .failureRateThreshold(50)
        .slowCallRateThreshold(100)
        .slowCallDurationThreshold(Duration.ofSeconds(2))
        .slidingWindowType(SlidingWindowType.COUNT_BASED)
        .slidingWindowSize(20)
        .minimumNumberOfCalls(10)
        .permittedNumberOfCallsInHalfOpenState(5)
        .waitDurationInOpenState(Duration.ofSeconds(30))
        .recordExceptions(ConnectException.class, SocketTimeoutException.class)
        .build();
    return CircuitBreakerRegistry.of(config);
}
```

**关键配置含义**：
- `slidingWindowType`：COUNT_BASED 数请求数，TIME_BASED 数时间窗。高 QPS 用 TIME_BASED 更稳。
- `minimumNumberOfCalls`：窗口内最小调用数，不足不计算失败率，防冷启动误判。
- `recordExceptions`：**只记录网络/超时类异常**，业务异常（如参数校验失败）不应触发熔断，否则正常逻辑也会被误杀。
- `permittedNumberOfCallsInHalfOpenState`：探测请求数，太少统计不准，太多冲垮恢复中的下游。

**装饰器模式**：
```java
Supplier<String> decorated = CircuitBreaker.decorateSupplier(circuitBreaker, () -> remoteCall());
Try.ofSupplier(decorated).recover(throwable -> fallback()).get();
```
异步版本：`CircuitBreaker.decorateCompletionStage()` / `decorateFuture()` 配合 `CompletableFuture`。

**Sentinel 区别**：Sentinel 是**资源维度**限流熔断，`@SentinelResource` 标注资源名，规则在 Dashboard 动态下发。Resilience4j 是**代码维度**，配置在应用内，规则变更需重启或配合 Config Center 刷新。Sentinel 支持热点参数限流、系统自适应限流（load/RT/CPU），Resilience4j 需自己组合 `RateLimiter` + `Bulkhead`。

**选型建议**：规则需运维动态调整、多语言异构 → Sentinel；Java 栈、配置即代码、Spring 生态深度集成 → Resilience4j。

### Resilience4j 熔断器状态机深度解析

```
CLOSED (正常)
  ├─ 每次调用记录结果（成功/失败/慢调用）
  ├─ 滑动窗口满足 minimumNumberOfCalls 且 failureRate ≥ threshold → OPEN
  └─ 慢调用率 ≥ slowCallRateThreshold → OPEN

OPEN (熔断)
  ├─ 直接抛出 CallNotPermittedException，不执行业务逻辑
  ├─ 等待 waitDurationInOpenState
  └─ 时间到 → HALF_OPEN

HALF_OPEN (探测)
  ├─ 允许 permittedNumberOfCallsInHalfOpenState 次请求通过
  ├─ 全部成功 → CLOSED
  └─ 任一失败 → OPEN (重新计时)
```

**状态机线程安全**：`CircuitBreakerStateMachine` 非线程安全，`CircuitBreaker` 用 `AtomicReference<CircuitBreakerState>` 保证状态可见性，但复合操作（检查状态+更新计数）需外部同步。高并发下建议用 `SemaphoreBulkhead` 限制并发，减少状态竞争。

**事件监听与指标暴露**：

```java
@Bean
public CircuitBreakerRegistry circuitBreakerRegistry(MeterRegistry meterRegistry) {
    CircuitBreakerRegistry registry = CircuitBreakerRegistry.ofDefaults();
    
    registry.getEventPublisher()
        .onStateTransition(event -> log.info("CB {}: {} -> {}", 
            event.getCircuitBreakerName(), event.getStateTransition().getFromState(), 
            event.getStateTransition().toState()))
        .onFailureRateExceeded(event -> log.warn("CB {} failure rate exceeded: {}%", 
            event.getCircuitBreakerName(), event.getFailureRate()));
    
    // Micrometer 指标自动绑定
    TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(registry).bindTo(meterRegistry);
    return registry;
}
```

暴露指标：`resilience4j_circuitbreaker_state` (0=CLOSED,1=OPEN,2=HALF_OPEN)、`resilience4j_circuitbreaker_failure_rate`、 `resilience4j_circuitbreaker_buffered_calls`。

### Resilience4j + Gateway 整合原理

```java
// SpringCloudCircuitBreakerFilter 简化逻辑
public class SpringCloudCircuitBreakerFilter implements GlobalFilter {
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String routeId = exchange.getAttribute(GATEWAY_ROUTE_ATTR);
        CircuitBreaker cb = circuitBreakerFactory.create(routeId);
        
        // 装饰 filter.chain 调用
        Supplier<Mono<Void>> decorated = CircuitBreaker.decorateSupplier(cb, () -> chain.filter(exchange));
        
        return Mono.from(decorated)
            .onErrorResume(CallNotPermittedException.class, ex -> 
                handleFallback(exchange, routeId));  // 走 fallbackUri
    }
}
```

**fallbackUri 三种形式**：
- `forward:/fallback/order`：内部转发，走 DispatcherServlet，可复用 Controller 逻辑
- `lb://fallback-service`：负载均衡到另一服务
- `http://static-fallback.com`：静态响应

![Resilience4j 熔断器状态机与关键配置](assets/spring-10-circuitbreaker.svg)

---

## 五、链路追踪：Micrometer Tracing 与 Observation 统一采样

Spring Cloud Sleuth 已废弃，**Micrometer Tracing** 取而代之，核心是 `ObservationRegistry` + `ContextPropagation`。

```java
@Bean
public ObservationRegistry observationRegistry() {
    return ObservationRegistry.create();
}

@Bean
public WebMvcTracingObservationFilter tracingFilter(ObservationRegistry registry) {
    return new WebMvcTracingObservationFilter(registry);
}
```

**Observation 怎么工作**：
1. `Observation.start()` 创建 `Span`（或复用当前），记录开始时间。
2. `ContextPropagation.setCurrentContext()` 把 `TraceContext`（traceId、spanId、sampled）存入当前线程/Reactor Context。
3. 业务代码里 `Observation.currentContext()` 拿到当前上下文，创建子 Observation。
4. `Observation.stop()` 记录结束时间，`MeterRegistry` 记录 Timer，`Tracer` 上报 Span。

**采样决策**：`Sampler` 接口，`TraceIdRatioBasedSampler(0.1)` 10% 采样，`ParentBasedSampler` 父采样则子采样。`ObservationRegistry` 里注册 `ObservationFilter` 可按 URI、异常类型动态决定是否采样。

**跨线程传播**：
- 同步调用：`ContextPropagation.currentContext()` 自动传给子线程（需 `ThreadLocal` 继承或 `Executors` 包装）。
- WebFlux：`ReactorContextPropagation` 把 `TraceContext` 存在 `Context` 里，操作符链自动传递。
- 线程池：用 `ContextPropagatingExecutorService` 包装，或 `ContextPropagation.createThreadFactory()`。

**导出端**：
- Zipkin：`ZipkinRestTemplateSender` / `ZipkinWebClientSender`，`spring.zipkin.baseUrl` 配置。
- SkyWalking：`SkyWalkingTracer`，gRPC 上报，需 SkyWalking OAP 后端。
- OTel：`OpenTelemetryTracer`，OTLP 协议通用。

**MDC 关联日志**：
```xml
<pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} traceId=%X{traceId} spanId=%X{spanId} - %msg%n</pattern>
```
`MicrometerTracingContextHolder` 里的 `TraceContext` 在 `Observation` 开始时自动写入 MDC，结束时清理。**注意**：异步边界（`CompletableFuture`、`@Async`）必须显式传递 MDC，否则子线程丢失 traceId。

### Observation API 实战：手动埋点与属性区分

```java
@Service
public class OrderService {
    
    private final ObservationRegistry registry;
    private final MeterRegistry meterRegistry;
    
    public OrderDTO create(CreateOrderRequest req) {
        return Observation.createNotStarted("order.create", registry)
            .lowCardinality(KeyValue.of("biz", "order"))      // 低基数：用于指标标签、告警分组
            .highCardinality(KeyValue.of("orderId", req.getOrderId()))  // 高基数：仅用于检索，不进指标
            .contextualName("create-order")  // Span 名称
            .observe(() -> {
                // 子 Observation 自动关联当前上下文
                return doCreate(req);
            });
    }
    
    private OrderDTO doCreate(CreateOrderRequest req) {
        // 这里可以继续创建子 Observation
        return Observation.getCurrentContext()
            .map(ctx -> Observation.createNotStarted("order.validate", registry)
                .parentObservation(ctx)
                .lowCardinality(KeyValue.of("step", "validate"))
                .observe(() -> validate(req)))
            .orElseGet(() -> validate(req));
    }
}
```

**lowCardinality vs highCardinality**：
- Low：写入 MeterRegistry 的 Tag，用于聚合查询（如 `sum(rate(http_server_requests_seconds_count{uri="/api/order",biz="order"}[5m]))`）。值域必须小（< 100）。
- High：仅记录在 Span 属性里，用于 Jaeger/Zipkin 检索具体请求。值域可大（orderId、userId、traceId）。

### ContextPropagation 跨线程完整方案

```java
@Configuration
public class TracingPropagationConfig {
    
    @Bean
    public ContextPropagation contextPropagation() {
        return ContextPropagation.create()
            .withThreadLocalAccessor(ThreadLocalAccessor.INHERITABLE)  // 子线程继承
            .build();
    }
    
    @Bean
    public ExecutorService tracedExecutor(ContextPropagation propagation) {
        return propagation.executorService(Executors.newFixedThreadPool(10));
    }
    
    @Bean
    public TaskExecutor taskExecutor(ContextPropagation propagation) {
        return new ContextPropagatingTaskExecutor(propagation, new ThreadPoolTaskExecutor());
    }
}
```

**WebFlux 场景**：`ReactorContextPropagation` 自动把 `TraceContext` 存入 `Context`，操作符链（`flatMap`、`map`、`subscribeOn`）透传。手动创建子 Span：

```java
public Mono<OrderDTO> createAsync(CreateOrderRequest req) {
    return Mono.deferContextual(ctx -> {
        Observation parent = ctx.getOrDefault(ObservationThreadLocalAccessor.KEY, Observation.NOOP);
        return Observation.createNotStarted("order.create.async", registry)
            .parentObservation(parent)
            .observeReactive(() -> doCreateAsync(req));
    });
}
```

---

## 六、分布式事务：Seata AT 模式与 TCC 模式

跨服务事务，Seata 提供三种模式：**AT（自动补偿）**、**TCC（手动补偿）**、**Saga（长事务）**。Spring Cloud Alibaba 集成 `@GlobalTransactional` / `@TwoPhaseBusinessAction`。

**AT 模式**：
```java
@GlobalTransactional
public void createOrder(OrderDTO dto) {
    orderService.create(dto);        // 本地事务 1
    inventoryService.deduct(dto);    // 本地事务 2，远程调用
    accountService.debit(dto);       // 本地事务 3，远程调用
}
```
原理：Seata 代理 `DataSource`（`DataSourceProxy`），解析 SQL 生成**前镜像**（更新前行数据）、**后镜像**（更新后行数据），提交时向 TC 注册分支事务，TC 协调全局提交/回滚。回滚时用前镜像生成反向 SQL。

**关键点**：
- 必须用 `DataSourceProxy` 包装原 DataSource，`@EnableAutoDataSourceProxy` 自动完成。
- 表必须有**主键**，否则无法生成行锁和前后镜像。
- `undo_log` 表存回滚日志，TC 宕机重启后靠它补偿。

**TCC 模式**：
```java
@TwoPhaseBusinessAction(name = "deductInventory", commitMethod = "commit", rollbackMethod = "rollback")
public boolean tryDeduct(@BusinessActionContextParameter("skuId") Long skuId, int count) {
    return inventoryService.tryDeduct(skuId, count);  // 预留库存
}

public boolean commit(BusinessActionContext ctx) {
    return inventoryService.confirmDeduct(ctx.getActionContext("skuId"));
}

public boolean rollback(BusinessActionContext ctx) {
    return inventoryService.cancelDeduct(ctx.getActionContext("skuId"));
}
```
Try：资源预留（冻结库存、预扣款）；Confirm：确认执行；Cancel：释放预留。适合**强一致性要求高、可控制资源预留**的场景。

**Seata Server 部署**：TC 高可用需配置 `registry.type=nacos`、`config.type=nacos`，多实例共享注册配置中心。**注意**：TC 状态机内存存储，重启丢失未完成全局事务状态，生产必须开启 `store.mode=db` 持久化到数据库。

### AT 模式源码级原理

```java
// DataSourceProxy 拦截 Connection
public class DataSourceProxy extends AbstractDataSourceProxy {
    
    @Override
    public Connection getConnection() throws SQLException {
        return new ConnectionProxy(this, targetDataSource.getConnection());
    }
}

// ConnectionProxy 拦截 prepareStatement
public class ConnectionProxy extends AbstractConnectionProxy {
    
    @Override
    public PreparedStatement prepareStatement(String sql) throws SQLException {
        return new PreparedStatementProxy(this, targetConnection.prepareStatement(sql), sql);
    }
}

// PreparedStatementProxy 执行时解析 SQL
public class PreparedStatementProxy extends AbstractPreparedStatementProxy {
    
    @Override
    public int executeUpdate() throws SQLException {
        // 1. 解析 SQL，识别表、主键、更新列
        // 2. 查询前镜像（SELECT * FROM table WHERE pk = ? FOR UPDATE）
        // 3. 执行真实更新
        // 4. 查询后镜像
        // 5. 构建 RowLock + UndoLog，注册到 TransactionManager
        // 6. 返回受影响行数
    }
}
```

**全局事务协调流程**：

```
TM (业务发起方)                    TC (Seata Server)                    RM (资源管理方)
   │                                 │                                     │
   ├─ begin() ─────────────────────►│ 创建 GlobalTransaction (XID)        │
   │◄─ XID ────────────────────────┤                                     │
   │                                 │                                     │
   ├─ 业务调用 orderService.create() │                                     │
   │   ├─ 本地事务开始               │                                     │
   │   ├─ SQL 执行 → 生成前/后镜像   │                                     │
   │   ├─ 注册分支事务 ─────────────►│ 记录 BranchTransaction              │
   │   │◄─ BranchId ────────────────┤                                     │
   │   └─ 本地事务提交               │                                     │
   │                                 │                                     │
   ├─ 业务调用 inventoryService.deduct() (远程 Dubbo/Feign)              │
   │   └─ 传递 XID (RootContext.bind(xid))                                 │
   │       ├─ RM 收到 XID，绑定到当前线程                                  │
   │       ├─ 执行 SQL，注册分支事务到 TC                                  │
   │       └─ 返回                                                       │
   │                                 │                                     │
   ├─ commit() ────────────────────►│ 状态机：全局提交                    │
   │                                 ├─ 遍历分支，发送 commit 指令 ─────►│
   │                                 │◄─ 分支提交成功 ────────────────────┤
   │                                 └─ 标记 GlobalTransaction 完成       │
   │◄─ 完成 ────────────────────────┤                                     │
```

**undo_log 表结构**：

```sql
CREATE TABLE undo_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    branch_id BIGINT NOT NULL,
    xid VARCHAR(100) NOT NULL,
    context VARCHAR(128) NOT NULL,
    rollback_info LONGBLOB NOT NULL,
    log_status INT NOT NULL,
    log_created DATETIME NOT NULL,
    log_modified DATETIME NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY ux_undo_log (xid, branch_id)
);
```

**AT 模式限制**：
1. 只支持单表更新（`INSERT`/`UPDATE`/`DELETE`），不支持跨表联合唯一约束、触发器、存储过程。
2. 必须有主键，且主键不能更新。
3. 不支持 `SELECT ... FOR UPDATE` 之外的显式锁。
4. 事务边界不能跨数据源（除非用 XA 模式，性能差）。

### TCC 模式幂等与悬挂控制

```java
@Service
public class InventoryTccService {
    
    @Transactional
    public boolean tryDeduct(Long skuId, int count) {
        // 幂等：Try 阶段可重复，需记录 try 状态
        InventoryTryLog log = tryLogRepository.findByXidAndAction(RootContext.getXID(), "deductInventory");
        if (log != null) return log.isSuccess();
        
        // 冻结库存：可用库存 - count，冻结库存 + count
        int updated = inventoryMapper.freezeStock(skuId, count);
        if (updated == 0) {
            tryLogRepository.save(new TryLog(xid, "deductInventory", false));
            return false;
        }
        tryLogRepository.save(new TryLog(xid, "deductInventory", true));
        return true;
    }
    
    @Transactional
    public boolean commit(BusinessActionContext ctx) {
        String xid = ctx.getXid();
        // 幂等：Confirm 可能重复，检查是否已确认
        InventoryConfirmLog confirm = confirmLogRepository.findByXid(xid);
        if (confirm != null) return true;
        
        // 真正扣减：冻结库存 - count
        inventoryMapper.confirmDeduct(ctx.getActionContext("skuId"));
        confirmLogRepository.save(new ConfirmLog(xid));
        return true;
    }
    
    @Transactional
    public boolean rollback(BusinessActionContext ctx) {
        String xid = ctx.getXid();
        // 悬挂控制：Rollback 先于 Try 到达（网络乱序）
        InventoryTryLog tryLog = tryLogRepository.findByXid(xid);
        if (tryLog == null) {
            // Try 还没执行，记录反向标记，等 Try 来时直接返回失败
            rollbackLogRepository.save(new RollbackLog(xid));
            return true;
        }
        
        // 幂等：Rollback 可能重复
        InventoryRollbackLog rollback = rollbackLogRepository.findByXid(xid);
        if (rollback != null) return true;
        
        // 释放冻结：可用库存 + count，冻结库存 - count
        inventoryMapper.cancelFreeze(ctx.getActionContext("skuId"));
        rollbackLogRepository.save(new RollbackLog(xid));
        return true;
    }
}
```

---

## 七、配置刷新的完整链路与实战建议

把前面串起来：配置变更 → Config Server 推送 / Client 轮询 → `EnvironmentChangeEvent` → `ConfigurationPropertiesRebinder.rebind()` → `@ConfigurationProperties` Bean 重新绑定 → `@RefreshScope` Bean 标记脏 → 下次访问代理重建。

**完整配置示例**：
```yaml
spring:
  cloud:
    config:
      uri: http://config-server:8888
      fail-fast: true
      retry:
        initial-interval: 2000
        max-attempts: 6
    nacos:
      config:
        server-addr: nacos:8848
        namespace: prod
        group: DEFAULT_GROUP
        refresh-enabled: true
management:
  endpoints:
    web:
      exposure:
        include: refresh,health,info,configprops
  endpoint:
    health:
      show-details: always
```

**实战建议**：
1. **配置分层**：通用配置放 `application.yml`，服务特有放 `{service}.yml`，环境差异放 `application-{profile}.yml`，Nacos 按 `dataId` 分组。
2. **敏感配置加密**：Config Server 开启 `encrypt.key`，Client 侧解密自动完成，日志里不打印明文。
3. **灰度发布配置**：Nacos 支持 `beta-ips` 指定灰度实例，配合 `spring.cloud.config.label` 做版本化配置。
4. **刷新后验证**：`/actuator/refresh` 返回变更的 key 列表，建议在 CI/CD 里调用并校验关键配置（如数据库密码、限流阈值）已生效。

---

## 八、生产环境运维检查清单

把前面所有组件串起来，上线前必须核对的关键项：

### 配置中心
- [ ] Config Server / Nacos 高可用部署（至少 3 节点），客户端 `fail-fast=true` + 重试策略
- [ ] 敏感配置加密，密钥由 KMS 管理，不入镜像、不入 Git
- [ ] `@RefreshScope` 覆盖所有动态配置 Bean，原型 Bean 已排查清理逻辑
- [ ] 灰度发布配置已验证：`beta-ips` 生效、回滚机制就绪

### 服务发现
- [ ] Nacos/Eureka 集群健康，心跳间隔与超时时间按网络 RTT 调优
- [ ] 客户端缓存保护开启：`empty-protection=true`、失败重试次数 ≥ 3
- [ ] 优雅下线流程：`@PreDestroy` 注销 + 等待心跳周期 + 预热期流量剔除
- [ ] 多可用区部署：`zone` 标签打标，负载均衡优先同区

### 网关
- [ ] RouteLocator 版本化管理，变更走 CI/CD，不直接热改
- [ ] GlobalFilter 顺序已审计，无阻塞 IO，熔断/限流/重试链路通顺
- [ ] `lb://` 解析正常，`ReactiveLoadBalancer` 策略符合业务（权重/就近/自定义）
- [ ] 超时配置全链路覆盖：连接池、读写、Idle、全局 Gateway timeout

### 熔断限流
- [ ] Resilience4j 滑动窗口类型、大小、阈值经压测校准
- [ ] `recordExceptions` 仅含网络/超时异常，业务异常已剔除
- [ ] 熔断事件已接入告警：OPEN 触发即通知，HALF_OPEN 探测失败再通知
- [ ] 限流 KeyResolver 覆盖用户 ID / IP / API Key 多维度，匿名流量有兜底

### 链路追踪
- [ ] 采样率生产环境 ≤ 10%，错误请求 100% 采样
- [ ] ContextPropagation 跨线程全链路覆盖：`@Async`、线程池、WebFlux、手动跨线程
- [ ] MDC 日志关联验证：任意错误日志可通过 traceId 在 Zipkin/SkyWalking 定位完整链路
- [ ] 导出端点高可用：Zipkin/SkyWalking/Otel Collector 集群，有缓冲队列防丢失

### 分布式事务
- [ ] Seata TC 集群模式 + DB 持久化存储，注册配置中心一致
- [ ] AT 模式表有主键，undo_log 表建好，SQL 解析通过（无存储过程/触发器）
- [ ] TCC 模式 Try/Confirm/Cancel 三接口幂等、悬挂、空回滚全覆盖
- [ ] 全局事务超时时间设置合理，长事务有 Saga 降级方案

### 统一观测
- [ ] 指标命名规范落地：`<域>.<动作>.<度量>`，Tag 固定 `biz/env/zone`
- [ ] 告警分级完备：P0 分钟级响应，P1 小时级，P2 天级
- [ ] 日志分级输出：ERROR 必含 traceId，WARN 含业务主键，INFO 仅关键节点
- [ ] 复盘流程文档化：Grafana → Zipkin/SkyWalking → Loki 三步走，人人可操作

---

## 九、故障复盘实战：从现象到根因

### 场景一：配置刷新后限流失效
**现象**：发布新限流阈值，调用 `/actuator/refresh` 返回 `["gateway.rate-limit"]`，但网关仍按旧阈值限流。
**排查**：
1. `RateLimitConfig` 有 `@RefreshScope` 吗？无 → 加上。
2. `RateLimitConfig.getLimit()` 是否被 GatewayFilter 直接调用？是 → 但 Filter 链里持有旧实例引用。
3. `RequestRateLimiterGatewayFilterFactory` 内部缓存了 `RateLimiter`，不随 Bean 刷新。
**根因**：`RequestRateLimiter` 用 `KeyResolver` + `RateLimiter` 创建时捕获配置，刷新配置 Bean 不会重建 Filter。
**修复**：自定义 `RateLimiter` 实现 `refresh()` 方法，或重启网关（配置变更建议滚动重启）。
**预防**：所有动态配置消费者，必须实现 `ApplicationListener<EnvironmentChangeEvent>` 主动感知刷新。

### 场景二：熔断误杀导致雪崩
**现象**：下游服务偶发超时，熔断器 OPEN，流量全走 fallback，fallback 又调用另一服务，把另一服务也拖垮。
**排查**：
1. `failureRateThreshold=50%`，`minimumNumberOfCalls=10`，窗口 20 次调用。低峰期 1 分钟才 5 个请求，不触发熔断；高峰期 1 秒 100 请求，1 次超时就熔断。
2. `recordExceptions` 包含 `TimeoutException`，但业务代码把超时包装成 `BusinessException` 抛出，熔断器没记录。
3. fallback 里用 `RestTemplate` 同步调用另一服务，无超时控制，线程池耗尽。
**根因**：滑动窗口参数未按流量画像调优、异常分类错误、fallback 无熔断保护。
**修复**：
- 高峰期用 `TIME_BASED` 窗口，`minimumNumberOfCalls` 设为预期最小调用量
- `recordExceptions` 精准到网络层异常，业务异常走单独错误率统计
- fallback 也要套 `CircuitBreaker` + `TimeLimiter`，或直接返回降级数据不再调用下游
**预防**：熔断参数必须经混沌工程（Chaos Mesh 注入延迟/异常）验证，非生产环境压测校准。

### 场景三：链路追踪断链
**现象**：Zipkin 里看到 Trace 只有入口 Span，下游服务 Span 缺失，但日志里有 traceId。
**排查**：
1. 下游服务没引 `spring-cloud-starter-sleuth` / `micrometer-tracing-bridge-brave`？已引入。
2. `RestTemplate` / `WebClient` 调用时 Header 传递正常？`X-B3-TraceId` 在请求头里。
3. 下游服务是 `@Async` 处理？线程池未配 `ContextPropagatingTaskExecutor`，子线程丢失 TraceContext。
**根因**：异步边界 ContextPropagation 缺失。
**修复**：所有 `@Async` 线程池、手动 `CompletableFuture`、响应式 `subscribeOn` 必须显式传播 Context。
**预防**：写统一 `TracingAutoConfiguration`，自动包装 `TaskExecutor`、`ExecutorService`、`Scheduler`，新项目强制依赖。

---

_Spring 系列 10｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_