# Spring Cloud 微服务治理：配置、发现、网关、熔断、追踪、事务

> 标签：Spring Cloud、Config、Discovery、Gateway、Resilience4j、Micrometer Tracing、Seata、@RefreshScope

微服务拆分后，原来单体里靠方法调用解决的事全变成网络调用。网络不稳定、配置分散、服务实例动态变化、调用链路跨进程、事务跨数据源，每一项单独看都有成熟方案，拼在一起跑生产又是另一回事。这篇按组件的实际接线顺序讲：谁调谁、关键类在哪、哪一步会失效。

## 一、配置中心：Config Server / Client 与 @RefreshScope

配置中心绕不开的问题是：配置改了，正在跑的 Bean 怎么知道。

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

`@RefreshScope` 的实现是 `RefreshScope` 实现 `Scope` 接口，`get(String name, ObjectFactory<?> factory)` 把 Bean 存在 `Map<String, BeanLifecycleWrapper>` 里，刷新时调 `destroy()` 清掉旧实例，下次 `get()` 走工厂重建。所以刷新只对通过代理取 bean 的地方生效，手里攥着旧引用的组件照样看不到新值。

Config Server 端的加密解密用 `TextEncryptor`，启动参数 `--encrypt.key=` 或环境变量 `ENCRYPT_KEY`。生产环境建议把加密密钥放 KMS，别写配置文件。

踩过的坑主要在这三处：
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

整条链上的类只有四个，出问题顺着它们的位置往里查：
- `org.springframework.cloud.context.scope.refresh.RefreshScope`：核心 Scope 实现
- `org.springframework.cloud.context.properties.ConfigurationPropertiesRebinder`：重绑定入口
- `org.springframework.cloud.config.client.ConfigClientWatch`：Git 后端轮询监听
- `com.alibaba.cloud.nacos.NacosConfigManager`：Nacos 长轮询 + 本地缓存

原型 Bean 在这条链上是个死角。`@RefreshScope` 叠加 `@Scope("prototype")` 时，每次刷新都会触发 `destroy()`，但原型 Bean 不由容器管理生命周期，`destroy()` 里根本拿不到实例，清理等于没做。要么别让两者叠加，要么自己维护一个 `Map<String, Object>`，在 `@PreDestroy` 里逐个关掉。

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

服务发现要回答两件事：客户端怎么拿到可用实例列表，以及这个列表怎么保持接近实时。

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

两个实现在一致性模型上分得最开：
- Nacos：AP 模型，最终一致性，客户端缓存可能读到旧实例，需配合 `nacos.client.ip` / `nacos.client.port` 做精准注册。
- Eureka：CP 模型（自我保护模式下趋向 AP），Server 端维护注册表，客户端每 30s 全量拉取 + 增量轮询。

上生产之前，这几件事先做掉：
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

Nacos 客户端缓存最终一致，这个代价只在网络分区时才显形：客户端手里可能还留着已经下线的实例。负载均衡层（`ReactiveLoadBalancer`）会在请求失败之后触发 `ServiceInstanceListSupplier` 刷新，但那是失败之后的事，第一个请求照样打到死实例上。缓解手段三条：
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

Eureka Server 的自我保护统计最近 15 分钟的心跳续约率，低于阈值（默认 0.85）就进入保护，不再剔除过期实例。它保的是网络抖动时的可用性，代价是客户端缓存里留着脏数据。关闭开关是 `eureka.server.enable-self-preservation=false`，只有单机测试才建议关。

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

谓词工厂覆盖常见的匹配维度：`Path`、`Header`、`Query`、`Method`、`Host`、`Cookie`、`RemoteAddr`、`Weight`、`Before`/`After`/`Between`，组合用 `and()`/`or()`/`negate()`。

过滤器分两类，作用范围不同：
- `GlobalFilter`：全局生效，`Ordered` 控制顺序。内置 `NettyRoutingFilter`（转发）、`WebSocketRoutingFilter`、`ForwardRoutingFilter`、`LoadBalancerClientFilter`（lb:// 解析）、`ReactiveLoadBalancerClientFilter`（ReactiveLoadBalancer）。
- `GatewayFilterFactory`：按路由配置。常用：`StripPrefix`、`AddRequestHeader`/`AddResponseHeader`、`RequestRateLimiter`、`Retry`、`CircuitBreaker`、`RewritePath`、`MapRequestContext`。

熔断是从 Filter 链接进来的。`SpringCloudCircuitBreakerFilter` 用 `CircuitBreakerFactory` 创建 `Resilience4jCircuitBreaker`，把 `filter.exchange()` 整个包进去；熔断打开时改走 `fallbackUri`，支持 `forward:` 内部转发、`lb://` 另一服务、静态响应三种。

负载均衡这层是 `ReactiveLoadBalancer` 接口，实现有 `RoundRobinLoadBalancer`、`ZoneAwareLoadBalancer`、`RandomLoadBalancer`。`ServiceInstanceListSupplier` 从 `DiscoveryClient` 拿实例列表，缓存刷新由 `FixedDelayTaskScheduler` 控制；要换策略就实现 `ReactiveLoadBalancer<ServiceInstance>`，标 `@Primary` 注册。

实际踩下来，坑有三个：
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

下面的 Filter 把 TraceId 注入下游并回传响应头。`@Order(-1000)` 让它在负载均衡之后、`NettyRoutingFilter` 之前跑：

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

四个参数决定它什么时候跳、跳得多快：
- `slidingWindowType`：COUNT_BASED 数请求数，TIME_BASED 数时间窗。高 QPS 用 TIME_BASED 更稳。
- `minimumNumberOfCalls`：窗口内最小调用数，不足不计算失败率，防冷启动误判。
- `recordExceptions`：只收网络/超时类异常。业务异常（如参数校验失败）不该触发熔断，否则正常逻辑也会被误杀。
- `permittedNumberOfCallsInHalfOpenState`：探测请求数，太少统计不准，太多冲垮恢复中的下游。

用起来是标准的装饰器写法：
```java
Supplier<String> decorated = CircuitBreaker.decorateSupplier(circuitBreaker, () -> remoteCall());
Try.ofSupplier(decorated).recover(throwable -> fallback()).get();
```
异步版本：`CircuitBreaker.decorateCompletionStage()` / `decorateFuture()` 配合 `CompletableFuture`。

Sentinel 走的是另一条路。它按资源维度做限流熔断，`@SentinelResource` 标资源名，规则在 Dashboard 动态下发；Resilience4j 是代码维度，配置写在应用内，规则变更要重启或配合 Config Center 刷新。Sentinel 还带热点参数限流和系统自适应限流（load/RT/CPU），这部分在 Resilience4j 里得自己拼 `RateLimiter` 和 `Bulkhead`。

所以选型基本看两件事：规则要不要运维当场改、有没有多语言异构，占一条就用 Sentinel；纯 Java 栈、偏好配置即代码、深度用 Spring 生态，Resilience4j 更顺手。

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

`CircuitBreakerStateMachine` 本身不是线程安全的。`CircuitBreaker` 用 `AtomicReference<CircuitBreakerState>` 保证状态可见，但先查状态再更新计数这种复合操作还得靠外部同步。高并发场景顺手加个 `SemaphoreBulkhead` 限并发，状态竞争会小很多。

事件和指标都得接出来，否则熔断了没人知道：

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

`fallbackUri` 支持三种形式，选哪种取决于降级逻辑写在哪：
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

一次 Observation 的生命周期分四步：
1. `Observation.start()` 创建 `Span`（或复用当前），记录开始时间。
2. `ContextPropagation.setCurrentContext()` 把 `TraceContext`（traceId、spanId、sampled）存入当前线程/Reactor Context。
3. 业务代码里 `Observation.currentContext()` 拿到当前上下文，创建子 Observation。
4. `Observation.stop()` 记录结束时间，`MeterRegistry` 记录 Timer，`Tracer` 上报 Span。

采样决策在 `Sampler` 接口上：`TraceIdRatioBasedSampler(0.1)` 是 10% 采样，`ParentBasedSampler` 跟着父级的判断走。想按 URI 或异常类型动态决定，往 `ObservationRegistry` 里注册 `ObservationFilter`。

TraceContext 跨线程最容易丢，三种场景的传法不一样：
- 同步调用：`ContextPropagation.currentContext()` 自动传给子线程（需 `ThreadLocal` 继承或 `Executors` 包装）。
- WebFlux：`ReactorContextPropagation` 把 `TraceContext` 存在 `Context` 里，操作符链自动传递。
- 线程池：用 `ContextPropagatingExecutorService` 包装，或 `ContextPropagation.createThreadFactory()`。

导出端三种，Span 模型一致，协议不同：
- Zipkin：`ZipkinRestTemplateSender` / `ZipkinWebClientSender`，`spring.zipkin.baseUrl` 配置。
- SkyWalking：`SkyWalkingTracer`，gRPC 上报，需 SkyWalking OAP 后端。
- OTel：`OpenTelemetryTracer`，OTLP 协议通用。

日志里得带上 traceId 才能和 Span 对上，logback 的 pattern 改这一行：
```xml
<pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} traceId=%X{traceId} spanId=%X{spanId} - %msg%n</pattern>
```
`MicrometerTracingContextHolder` 在 `Observation` 开始时把 `TraceContext` 写进 MDC，结束时清掉，所以日志里的 traceId 只保证在同步调用链上成立。异步边界（`CompletableFuture`、`@Async`）得显式传 MDC，否则子线程里 traceId 是空的。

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

lowCardinality 和 highCardinality 的差别在落点，混用会把指标打爆。前者写进 MeterRegistry 的 Tag，供聚合查询用（如 `sum(rate(http_server_requests_seconds_count{uri="/api/order",biz="order"}[5m]))`），值域必须小（< 100）；highCardinality 只记在 Span 属性里，供 Jaeger/Zipkin 检索具体请求，值域可以大（orderId、userId、traceId）。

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

WebFlux 下 `ReactorContextPropagation` 把 `TraceContext` 存进 `Context`，`flatMap`、`map`、`subscribeOn` 这些操作符自动透传。要手动建子 Span，就从 Context 里取父 Observation：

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

跨服务事务，Seata 给了三种模式：AT（自动补偿）、TCC（手动补偿）、Saga（长事务）。Spring Cloud Alibaba 的集成点是 `@GlobalTransactional` 和 `@TwoPhaseBusinessAction`。

AT 模式加一个注解就能圈住三段本地事务，业务代码不用感知补偿：
```java
@GlobalTransactional
public void createOrder(OrderDTO dto) {
    orderService.create(dto);        // 本地事务 1
    inventoryService.deduct(dto);    // 本地事务 2，远程调用
    accountService.debit(dto);       // 本地事务 3，远程调用
}
```
原理：Seata 代理 `DataSource`（`DataSourceProxy`），解析 SQL 生成**前镜像**（更新前行数据）、**后镜像**（更新后行数据），提交时向 TC 注册分支事务，TC 协调全局提交/回滚。回滚时用前镜像生成反向 SQL。

成立的前提有三条：
- 必须用 `DataSourceProxy` 包装原 DataSource，`@EnableAutoDataSourceProxy` 自动完成。
- 表必须有**主键**，否则无法生成行锁和前后镜像。
- `undo_log` 表存回滚日志，TC 宕机重启后靠它补偿。

TCC 的补偿逻辑得自己写，框架只负责按顺序调：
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

Seata Server 这一侧，TC 要高可用就得配 `registry.type=nacos`、`config.type=nacos`，多实例共享注册和配置中心。还有一件事不能省：TC 把全局事务状态存在内存里，重启就丢未完成的事务，生产必须开 `store.mode=db` 落库。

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

一次全局事务在 TM、TC、RM 三者之间是这样走的：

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

回滚要靠 `undo_log`，这张表得先建好：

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

AT 模式的限制有四条：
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

一份能跑起来的客户端配置长这样：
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

落到日常操作，四条值得写进规范：
1. **配置分层**：通用配置放 `application.yml`，服务特有放 `{service}.yml`，环境差异放 `application-{profile}.yml`，Nacos 按 `dataId` 分组。
2. **敏感配置加密**：Config Server 开启 `encrypt.key`，Client 侧解密自动完成，日志里不打印明文。
3. **灰度发布配置**：Nacos 支持 `beta-ips` 指定灰度实例，配合 `spring.cloud.config.label` 做版本化配置。
4. **刷新后验证**：`/actuator/refresh` 返回变更的 key 列表，建议在 CI/CD 里调用并校验关键配置（如数据库密码、限流阈值）已生效。

---

## 八、生产环境运维检查清单

上线前要核对的项，按组件分组：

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

发布新的限流阈值，调用 `/actuator/refresh` 返回 `["gateway.rate-limit"]`，说明变更的 key 已经识别到了，但网关仍然按旧阈值限流。

往下查的顺序是：先确认 `RateLimitConfig` 有没有 `@RefreshScope`，没有就直接加上；有的话看 `RateLimitConfig.getLimit()` 被谁调用，如果 Filter 链里持有的是旧实例引用，配置刷新也换不掉它；再看 `RequestRateLimiterGatewayFilterFactory`，它内部缓存了 `RateLimiter`，不随 Bean 刷新重建。

根因在最后一层：`RequestRateLimiter` 用 `KeyResolver` 加 `RateLimiter` 创建时就把配置捕获进去了，刷新配置 Bean 不会重建 Filter。修法要么给自定义 `RateLimiter` 补一个 `refresh()` 方法，要么滚动重启网关（配置变更本来也建议滚动重启）。更长远的做法是所有动态配置的消费者都实现 `ApplicationListener<EnvironmentChangeEvent>`，主动感知刷新，别等下一次重启。

### 场景二：熔断误杀导致雪崩

下游服务偶发超时，熔断器 OPEN，流量全走 fallback；fallback 又去调另一个服务，把那个服务也拖垮了。

第一处可疑是参数：`failureRateThreshold=50%`，`minimumNumberOfCalls=10`，窗口 20 次调用。低峰期 1 分钟才 5 个请求，凑不满窗口，根本不熔断；高峰期 1 秒 100 请求，1 次超时就能把失败率顶上去。同一份配置，在两种流量下给出相反的判断。

第二处是异常分类：`recordExceptions` 里包含 `TimeoutException`，但业务代码把超时包装成 `BusinessException` 再抛，熔断器看到的只是普通业务异常，没记录。第三处是 fallback 自己，里面用 `RestTemplate` 同步调另一个服务，没有超时控制，线程池就这么耗尽了。

三件事叠在一起才是雪崩：滑动窗口参数没按流量画像调优、异常分类错了、fallback 没有熔断保护。修法是高峰期改用 `TIME_BASED` 窗口，`minimumNumberOfCalls` 按预期最小调用量设；`recordExceptions` 收敛到网络层异常，业务异常走单独的错误率统计；fallback 也要套一层 `CircuitBreaker` 加 `TimeLimiter`，或者干脆返回降级数据，不再往下游调。这类参数拍脑袋定没用，用 Chaos Mesh 注入延迟和异常，在非生产环境压测校准过再上。

### 场景三：链路追踪断链

Zipkin 里一条 Trace 只剩入口 Span，下游服务的 Span 缺失，可两边的日志里都有 traceId。

先排依赖：下游服务有没有引 `spring-cloud-starter-sleuth` / `micrometer-tracing-bridge-brave`，查过是引了的，排除。再看 Header，`RestTemplate` / `WebClient` 调用时 `X-B3-TraceId` 在请求头里传得好好的，也排除。最后看线程模型：下游那段逻辑是 `@Async` 处理的，线程池没配 `ContextPropagatingTaskExecutor`，子线程里 TraceContext 是空的。日志里还能看到 traceId，是因为那行日志打在主线程上。

根因就是异步边界上缺了 ContextPropagation。修的时候把所有 `@Async` 线程池、手动 `CompletableFuture`、响应式 `subscribeOn` 都显式传一遍 Context。更稳的做法是写一个统一的 `TracingAutoConfiguration`，自动包装 `TaskExecutor`、`ExecutorService`、`Scheduler`，让新项目直接依赖它。

---

_Spring 系列 10｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_