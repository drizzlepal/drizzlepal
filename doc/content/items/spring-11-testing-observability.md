# 测试与可观测性：切片测试、Testcontainers、指标追踪日志关联、健康检查组合

> 标签：Spring Boot Test、Testcontainers、MockMvc、WebTestClient、Contract Testing、Actuator、Micrometer、Prometheus、Grafana、Micrometer Tracing、MDC、HealthIndicator、ApplicationStartup

写业务代码时，测试和可观测性常被当成「有空再补」。等线上出问题——接口超时没堆栈、数据库连接泄漏没指标、新版本上线后熔断阈值不对劲——才发现补课成本是开发期的十倍。下面按测试金字塔的每一层怎么写、可观测性三支柱怎么落地、启动耗时怎么分析，依次过一遍。

## 一、测试切片：只加载你需要的 Bean

`@SpringBootTest` 启动完整上下文，几十秒起步。大多数场景不需要：Controller 测试只要 Web 层，Repository 测试只要 JPA + DataSource，RestClient 测试只要 HTTP 客户端。Spring Boot 提供切片注解，通过 `@AutoConfigure...` 只装配必要自动配置。

### @WebMvcTest：Controller 层隔离测试

```java
@WebMvcTest(OrderController.class)
@Import({OrderService.class, GlobalExceptionHandler.class})
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderService orderService;

    @Test
    void createOrder_returns201() throws Exception {
        when(orderService.create(any())).thenReturn(orderDTO);

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(orderDTO.getId()));
    }
}
```

`@WebMvcTest` 只加载 `@Controller`/`@RestController`、`@ControllerAdvice`、`@JsonComponent`、`Filter`、`WebMvcConfigurer`、Jackson、`MessageConverter`，Service 和 Repository 不加载。依赖的 Service 用 `@MockBean` 注入 Mock，或用 `@Import` 引入真实实现，走集成风格。`MockMvc` 走 `DispatcherServlet` 模拟请求，不启动端口，全内存，毫秒级。

注解本身的装配范围写得更直白：

```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@ImportAutoConfiguration(classes = {
    // 只导入 Web 相关自动配置
    JacksonAutoConfiguration.class,
    HttpMessageConvertersAutoConfiguration.class,
    WebMvcAutoConfiguration.class,
    WebMvcProperties.class,
    // 不包含 DataSource、JPA、Security 等
})
@AutoConfigureMockMvc
@AutoConfigureWebMvc
@AutoConfigureJsonTesters
public @interface WebMvcTest {
    // value 指定要测试的 Controller 类
    Class<?>[] value() default {};
}
```

### @DataJpaTest：Repository 与 JPA 隔离测试

```java
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class OrderRepositoryTest {

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16")
        .withDatabaseName("test")
        .withUsername("test")
        .withPassword("test")
        .withReuse(true);

    @DynamicPropertySource
    static void pgProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", pg::getJdbcUrl);
        registry.add("spring.datasource.username", pg::getUsername);
        registry.add("spring.datasource.password", pg::getPassword);
    }

    @Autowired
    private TestEntityManager em;

    @Autowired
    private OrderRepository repository;

    @Test
    void findByStatus_returnsOrders() {
        Order saved = em.persistFlushFind(new Order("ORD-1", OrderStatus.PAID));
        List<Order> result = repository.findByStatus(OrderStatus.PAID);
        assertThat(result).containsExactly(saved);
    }
}
```

`@DataJpaTest` 加载 `@Entity`、`@Repository`、`DataSource`、`EntityManager`、`TransactionManager`、Hibernate、Flyway/Liquibase，Controller、Service、Web 层都不加载。`@AutoConfigureTestDatabase(replace=NONE)` 禁用内嵌 H2，改用 Testcontainers 真实 PostgreSQL；`@DynamicPropertySource`（JUnit 5.2.5+）动态注入容器端口，**必须是 static 方法**。`TestEntityManager` 提供 `persistFlushFind` 等便利方法，直接操作持久化上下文。

容器复用靠 `withReuse(true)` 加静态字段：跨测试类共享容器，启动一次 PG 约 3-5s，后续类复用约 200ms。

### @RestClientTest：HTTP 客户端隔离测试

```java
@RestClientTest(ExternalPaymentClient.class)
class ExternalPaymentClientTest {

    @Autowired
    private MockRestServiceServer server;

    @Autowired
    private ExternalPaymentClient client;

    @Test
    void charge_returnsSuccess() {
        server.expect(requestTo("https://pay.example.com/charge"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("{\"txnId\":\"TXN-1\"}", MediaType.APPLICATION_JSON));

        PaymentResult result = client.charge(new ChargeRequest(100, "CNY"));
        assertThat(result.getTxnId()).isEqualTo("TXN-1");
    }
}
```

`@RestClientTest` 只加载 `RestClient` / `WebClient`、`RestTemplate`、`MockRestServiceServer`、`JsonMapper`。外部依赖全 Mock，不启网络。

### @SpringBootTest：集成测试与完整上下文

真正需要完整上下文的场景不多：全链路测试、消息驱动测试、定时任务测试、自动配置条件验证。

```java
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Testcontainers
class OrderIntegrationTest {

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16").withReuse(true);
    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379).withReuse(true);

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", pg::getJdbcUrl);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", redis::getFirstMappedPort);
    }

    @Autowired
    private WebTestClient webTestClient;  // 响应式客户端，也可用 MockMvc

    @Test
    void fullOrderFlow() {
        webTestClient.post().uri("/api/orders")
            .bodyValue(new CreateOrderRequest(...))
            .exchange()
            .expectStatus().isCreated()
            .expectBody(OrderDTO.class).value(dto -> assertThat(dto.getId()).isNotNull());
    }
}
```

两者的差别集中在协议和启动方式上：
| 维度 | MockMvc | WebTestClient |
|------|---------|---------------|
| 协议 | Servlet 模拟 | 真实 HTTP（或模拟） |
| 响应式 | 不支持 | 原生支持 WebFlux |
| 启动 | 无端口 | RANDOM_PORT 真启动端口 |
| 断言 | `andExpect` 链式 | `expectBody` / `expectStatus` 响应式链式 |

### ApplicationContextRunner：单测级配置校验

```java
@Test
void autoConfig_whenCustomBeanPresent_thenBackOff() {
    new ApplicationContextRunner()
        .withUserConfiguration(CustomWebMvcConfig.class)
        .run(ctx -> {
            assertThat(ctx).doesNotHaveBean(WebMvcAutoConfiguration.class);
            assertThat(ctx).hasSingleBean(WebMvcConfigurer.class);
        });
}
```

`ApplicationContextRunner` 启动轻量上下文，**不扫描 `@ComponentScan`**，只处理显式 `@Configuration` 和自动配置。`@ConditionalOnMissingBean` 的退让逻辑、自动配置类是否生效、Bean 覆盖优先级，这三类问题用它验证最省事，也不至于为了一个条件注解把整个应用拉起来。

![测试切片金字塔：从单元到集成的覆盖与启动代价](assets/spring-11-test-pyramid.svg)

---

## 二、Testcontainers 实战：真实中间件、容器复用、网络隔离

Testcontainers 不是测试框架，是**容器编排库**，通过 Docker API 启动真实 PostgreSQL、Redis、Kafka、Nacos、MinIO 等。

### 容器复用模式：跨测试类共享

```java
// 基类抽象容器管理
public abstract class AbstractIntegrationTest {

    @Container
    protected static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16")
        .withDatabaseName("test")
        .withUsername("test")
        .withPassword("test")
        .withReuse(true)           // 关键：启用复用
        .withLabel("testcontainers", "true");  // 标签便于清理

    @Container
    protected static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7-alpine")
        .withExposedPorts(6379)
        .withReuse(true);

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", REDIS::getFirstMappedPort);
    }
}
```

复用的关键在标签：`withReuse(true)` 会在容器标签里写 `testcontainers=reuse`，Ryuk 容器（Testcontainers 守护进程）看到标签就不销毁容器。下次同 JVM 进程启动同镜像同配置的容器时，直接复用。

复用有代价。容器不会自动清理数据，测试之间要靠 `@Transactional` 回滚或 `@AfterEach` 手动 `TRUNCATE`，否则上一个用例的残留会变成下一个用例的假通过。并行测试（`forkCount>1`）里每个 JVM 进程各自复用，不可跨进程共享。CI 环境建议开 `Testcontainers.exposeHostPorts=true`，让宿主机也能访问容器端口。

### 网络隔离：自定义 Docker Network

```java
@Container
static final Network NETWORK = Network.newNetwork();

@Container
static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16")
    .withNetwork(NETWORK)
    .withNetworkAliases("pg-primary");  // 容器间用别名通信

@Container
static GenericContainer<?> app = new GenericContainer<>("my-app:test")
    .withNetwork(NETWORK)
    .dependsOn(pg)
    .withEnv("SPRING_DATASOURCE_URL", "jdbc:postgresql://pg-primary:5432/test");
```

同 Network 内容器用别名通信，不暴露宿主机端口，更接近生产网络拓扑。

### Nacos / Kafka 等有状态中间件测试

```java
@Container
static GenericContainer<?> nacos = new GenericContainer<>("nacos/nacos-server:v2.3.0")
    .withExposedPorts(8848, 9848, 9849)
    .withEnv("MODE", "standalone")
    .withEnv("SPRING_DATASOURCE_PLATFORM", "")
    .withReuse(true);

@Container
static KafkaContainer kafka = new KafkaContainer("confluentinc/cp-kafka:7.5.0")
    .withReuse(true);
```

KafkaContainer 内置 KRaft 模式，无需 ZooKeeper，启动更快。`kafka.getBootstrapServers()` 直接拿连接串。

---

## 三、Contract Testing：生产者/消费者契约验证

微服务间接口变更，消费者不知情是常见事故。Spring Cloud Contract（SCC）和 Pact 解决这问题：消费者定义契约，生产者验证实现符合契约，CI 阻断不兼容变更。

### Spring Cloud Contract（生产者侧验证）

契约定义（Groovy DSL 或 YAML）：
```groovy
// contracts/order/createOrder.groovy
Contract.make {
    request {
        method 'POST'
        url '/api/orders'
        headers { contentType(applicationJson()) }
        body([
            skuId: 1001,
            quantity: 2
        ])
    }
    response {
        status 201
        headers { contentType(applicationJson()) }
        body([
            id: $(regex('[0-9]+')),
            status: 'CREATED',
            createdAt: $(regex('\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}'))
        ])
    }
}
```

生产者测试基类：
```java
@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = WebEnvironment.MOCK)
class ContractBase {
    @Autowired
    MockMvc mockMvc;
}
```

Maven 插件 `spring-cloud-contract-maven-plugin` 读取契约生成测试类，运行验证。消费者侧用 `stubsMode=LOCAL` 拉取存根 Jar 做 Mock 测试。

### Pact（消费者驱动契约）

消费者测试生成 Pact 文件：
```java
@ExtendWith(PactConsumerTestExt.class)
class OrderConsumerPactTest {

    @Pact(consumer = "order-service", provider = "inventory-service")
    V4Pact createOrderPact(PactDslWithProvider builder) {
        return builder
            .given("inventory exists")
            .uponReceiving("create order request")
            .path("/api/inventory/deduct")
            .method("POST")
            .body(new JsonBody().integerType("skuId", 1001).integerType("qty", 2))
            .willRespondWith()
            .status(200)
            .body(new JsonBody().booleanType("success", true))
            .toPact(V4Pact.class);
    }

    @Test
    @PactTestFor(pactMethod = "createOrderPact")
    void testDeduct(MockServer mockServer) {
        InventoryClient client = new InventoryClient(mockServer.getUrl());
        assertThat(client.deduct(1001, 2)).isTrue();
    }
}
```

生产者验证：`mvn pact:verify` 读取 Pact Broker 或本地文件跑验证测试。

选型的分界线是契约放在谁家：SCC 把契约放在生产者代码库，适合单仓库或强管控团队；Pact 放在消费者代码库，适合多团队独立演进、需要 Pact Broker 集中管理的场景。

---

## 四、Actuator 端点与健康检查组合

`spring-boot-starter-actuator` 暴露运维端点，默认只开 health/info，其余要显式配置：

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus,loggers,threaddump,heapdump,conditions,beans,configprops
  endpoint:
    health:
      show-details: always
      probes:
        enabled: true
  health:
    livenessstate:
      enabled: true
    readinessstate:
      enabled: true
```

排查问题时常用的端点：
- `/actuator/health`：聚合所有 `HealthIndicator`，返回 `UP`/`DOWN`/`UNKNOWN`。K8s 探针分离：`/actuator/health/liveness`（进程活着）、`/actuator/health/readiness`（能服务流量）。
- `/actuator/metrics`：Micrometer 指标查询；`/actuator/prometheus`：Prometheus 抓取格式。
- `/actuator/loggers`：运行时调整日志级别，`POST {"configuredLevel":"DEBUG"}`。
- `/actuator/threaddump`、`/actuator/heapdump`：现场快照。
- `/actuator/conditions`：自动配置条件评估报告，排查「为什么没生效」时先看它。

### 自定义 HealthIndicator 实战

```java
@Component
public class DownstreamHealthIndicator implements HealthIndicator {

    private final WebClient webClient;

    public DownstreamHealthIndicator(WebClient.Builder builder) {
        this.webClient = builder.baseUrl("http://downstream-service").build();
    }

    @Override
    public Health health() {
        try {
            String resp = webClient.get().uri("/actuator/health/liveness")
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(2))
                .block();
            return Health.up().withDetail("downstream", resp).build();
        } catch (Exception e) {
            return Health.down(e).withDetail("error", e.getMessage()).build();
        }
    }
}
```

组合健康检查由 `CompositeHealthIndicator` 聚合多个 Indicator，**第一个 DOWN 即整体 DOWN**（可配 `HealthAggregator` 改策略）。数据源、Redis、Nacos、下游服务各自一个 Indicator，打开健康页就能一次看全。

### 健康检查分组与 K8s 探针

```yaml
management:
  endpoint:
    health:
      group:
        # 自定义分组：只检查核心依赖
        core:
          include: db,redis,nacos
        # 自定义分组：检查下游服务
        downstream:
          include: payment,inventory,shipping
      probes:
        enabled: true  # 开启 /liveness /readiness
```

K8s Deployment 配置：
```yaml
livenessProbe:
  httpGet:
    path: /actuator/health/liveness
    port: 9040
  initialDelaySeconds: 30
  periodSeconds: 10
readinessProbe:
  httpGet:
    path: /actuator/health/readiness
    port: 9040
  initialDelaySeconds: 10
  periodSeconds: 5
```

两个探针的职责不能混。Liveness 判断进程存活，只该看 JVM 是否卡死，**不应**检查下游依赖，否则下游一挂就触发 Pod 重启，雪崩从这里开始。Readiness 判断能否服务流量，**必须**检查 DB、Redis、Nacos、核心下游，Not Ready 时 Service 不转发流量。

---

## 五、Micrometer 指标：MeterRegistry 与 Prometheus 导出

Micrometer 是指标门面，MeterRegistry 背后可以换多种实现：`PrometheusMeterRegistry`、`InfluxMeterRegistry`、`DatadogMeterRegistry`、`CloudWatchMeterRegistry`、`JmxMeterRegistry`。

```java
@Configuration
public class MetricsConfig {

    @Bean
    MeterFilter commonTags() {
        return MeterFilter.addCommonTags(
            Tags.of("application", "order-service", "env", "prod", "zone", "shanghai-1"));
    }

    @Bean
    MeterFilter denyHighCardinality() {
        return MeterFilter.deny(id -> id.getName().startsWith("http.server.requests")
            && id.getTag("uri").contains("userId"));  // 防止 URI 含动态参数爆基数
    }
}
```

四种基础类型分工清楚：`Counter` 单调递增，记请求数、错误数、业务事件数；`Timer` 记耗时分布（请求延迟、DB 执行时间、外部调用 RT），带 count/sum/max 和直方图桶；`Gauge` 记瞬时值（连接池使用数、队列长度、JVM 内存）；`DistributionSummary` 记非时间分布（请求体大小、响应体大小）。选错类型的直接后果是后面算不出分位数，计数和耗时的聚合方式本来就不一样。

### 自定义业务指标实战

```java
@Service
public class OrderService {

    private final Timer orderCreateTimer;
    private final Counter orderFailedCounter;
    private final Gauge orderPendingGauge;
    private final AtomicInteger pendingOrders = new AtomicInteger();

    public OrderService(MeterRegistry registry) {
        this.orderCreateTimer = Timer.builder("order.create.duration")
            .tag("biz", "order")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(registry);
        this.orderFailedCounter = Counter.builder("order.create.failed")
            .tag("biz", "order")
            .register(registry);
        this.orderPendingGauge = Gauge.builder("order.pending", pendingOrders, AtomicInteger::get)
            .tag("biz", "order")
            .register(registry);
    }

    public OrderDTO create(CreateOrderRequest req) {
        pendingOrders.incrementAndGet();
        try {
            return orderCreateTimer.record(() -> {
                try {
                    return doCreate(req);
                } catch (Exception e) {
                    orderFailedCounter.increment();
                    throw e;
                }
            });
        } finally {
            pendingOrders.decrementAndGet();
        }
    }
}
```

`publishPercentiles(0.5, 0.95, 0.99)` 会在 Prometheus 里生成 `http_server_requests_seconds{quantile="0.95"}` 等时间序列，Grafana 直接查询，不用自己写 PromQL 算分位。

### Prometheus 抓取配置与 Grafana 仪表盘

```yaml
# prometheus.yml
scrape_configs:
  - job_name: 'spring-boot'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['order-service:9040', 'inventory-service:9020']
    relabel_configs:
      - source_labels: [__address__]
        target_label: instance
      - source_labels: [__meta_kubernetes_pod_name]
        target_label: pod
```

Grafana 导入 Dashboard：JVM (4701)、Spring Boot (10280)、Tomcat (10279)、DataSource (10282)、Kafka (10283) 等官方模板开箱即用。

一条错误率告警规则大致长这样：
```yaml
groups:
  - name: spring-boot-alerts
    rules:
      - alert: HighErrorRate
        expr: |
          sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) by (service)
          /
          sum(rate(http_server_requests_seconds_count[5m])) by (service)
          > 0.05
        for: 2m
        labels:
          severity: critical
        annotations:
          summary: "Service {{ $labels.service }} error rate > 5%"
```

---

## 六、链路追踪：Micrometer Tracing + Observation 统一采样

Spring Cloud Sleuth 已废弃，采样决策现在由 Micrometer Tracing 统一管指标与追踪。装配的核心组件不多：

```java
@Configuration
public class TracingConfig {

    @Bean
    public ObservationRegistry observationRegistry() {
        return ObservationRegistry.builder()
            .observationConfig(ObservationConfig.builder()
                .contextPropagation(ContextPropagation.create())
                .build())
            .build();
    }

    @Bean
    public Sampler defaultSampler() {
        return Sampler.ALWAYS_SAMPLE;  // 或 TraceIdRatioBasedSampler(0.1)
    }

    @Bean
    public ZipkinSpanExporter zipkinExporter() {
        return ZipkinSpanExporter.builder()
            .endpoint("http://zipkin:9411/api/v2/spans")
            .build();
    }

    @Bean
    public SkyWalkingSpanExporter skyWalkingExporter() {
        return SkyWalkingSpanExporter.builder()
            .endpoint("http://skywalking-oap:11800")
            .serviceName("order-service")
            .build();
    }
}
```

埋点用 Observation 把业务逻辑包起来：
```java
@Service
public class OrderService {

    private final ObservationRegistry registry;

    public OrderDTO create(CreateOrderRequest req) {
        return Observation.createNotStarted("order.create", registry)
            .lowCardinality(KeyValue.of("biz", "order"))
            .highCardinality(KeyValue.of("orderId", req.getOrderId()))
            .observe(() -> {
                // 业务逻辑，子 Observation 自动关联
                return doCreate(req);
            });
    }
}
```

跨线程要按栈分开处理。WebMvc 靠 `ThreadLocal` 继承，`@Async` 需要配置 `ContextPropagatingExecutor`；WebFlux 由 `ReactorContextPropagation` 通过 `Context` 传递。手动跨线程时先 `ContextSnapshot snapshot = ContextPropagation.capture();`，子线程里再 `ContextPropagation.restore(snapshot)`。漏掉这一步，子线程里的日志就没有 traceId，链路在异步边界上断掉。

日志要靠 MDC 才能带上 traceId，logback 的 pattern 写成这样：
```xml
<pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} traceId=%X{traceId} spanId=%X{spanId} - %msg%n</pattern>
```
`MicrometerTracingContextHolder` 在 Observation `start()` 时自动写入 MDC，结束时清理。它管不到异步边界：`CompletableFuture`、`@Async` 里必须显式传递 MDC，否则子线程的日志没有 traceId。

### Observation 采样策略与动态控制

```java
@Bean
public ObservationFilter dynamicSampler() {
    return context -> {
        // 健康检查、静态资源不采样
        String uri = context.getContextualName();
        if (uri.startsWith("/actuator/health") || uri.startsWith("/static/")) {
            return ObservationFilter.Decision.DENY;
        }
        // 错误请求 100% 采样
        if (context.getError() != null) {
            return ObservationFilter.Decision.SAMPLE;
        }
        // 正常请求 10% 采样
        return Math.random() < 0.1 ? ObservationFilter.Decision.SAMPLE : ObservationFilter.Decision.DENY;
    };
}
```

ParentBasedSampler 的行为只有两条：父 Span 被采样，子 Span 必采样，保证链路完整；父 Span 未采样，子 Span 按比例采样，可能丢链路，但省资源。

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

两个基数属性的去向不同。Low 会写进 MeterRegistry 的 Tag，用于聚合查询（如 `sum(rate(http_server_requests_seconds_count{uri="/api/order",biz="order"}[5m]))`），值域必须小（< 100）；High 只记在 Span 属性里，供 Jaeger/Zipkin 检索具体请求，值域可以大（orderId、userId、traceId）。把 High 塞进 Tag 就是基数爆炸的起点，这一条在评审时比命名规范更值得盯。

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

WebFlux 下 `ReactorContextPropagation` 自动把 `TraceContext` 存入 `Context`，`flatMap`、`map`、`subscribeOn` 这些操作符链会一路透传。需要手动创建子 Span 时：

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

![可观测性三支柱：指标、追踪、日志的采集与关联](assets/spring-11-observability.svg)

---

## 七、启动耗时分析：ApplicationStartup 与 BufferingApplicationStartup

Spring Boot 2.3+ 引入 `ApplicationStartup` 接口，记录启动各阶段耗时。默认 `NoOpApplicationStartup` 不记录，生产可用 `BufferingApplicationStartup`（内存环形缓冲）或 `FlightRecorderApplicationStartup`（JFR 事件）。

```java
@SpringBootApplication
public class OrderApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(OrderApplication.class);
        app.setApplicationStartup(new BufferingApplicationStartup(2048));  // 保留最近 2048 步
        app.run(args);
    }
}
```

`spring-boot-actuator` 暴露 `/actuator/startup` 端点，返回 JSON 步骤树，配合脚本或 Grafana 可视化：

```bash
curl http://localhost:9040/actuator/startup | jq '.events[] | select(.duration > 1000) | {name: .name, duration: .duration, tags: .tags}'
```

阶段名对应启动的每一步：
- `spring.boot.application.starting`：main 方法入口。
- `spring.context.base-packages.scanning`：`@ComponentScan` 扫描。
- `spring.beans.instantiation`：Bean 实例化，**单例非懒加载 Bean 全在这一步**，慢 Bean 直接显现。
- `spring.boot.application.started`：`ApplicationReadyEvent` 发布前。
- `spring.boot.application.ready`：就绪，包含 `CommandLineRunner`/`ApplicationRunner` 执行。

排查启动慢，先看 Bean 实例化这一步里哪几个 bean 的 duration 突出，再去看那个 bean 的构造过程：它可能在建连接池、拉配置或者做远程调用。

真要优化时，代价从低到高大致这么排：
1. 懒加载：`spring.main.lazy-initialization=true` 把实例化推到首次调用，**仅适合开发环境**，线上会把首请求延迟放大。
2. 条件剪枝：`@ConditionalOnMissingBean`、`@ConditionalOnProperty` 减少不必要自动配置加载。
3. 异步初始化：`@Async` 标注 `ApplicationRunner`，或 `SmartInitializingSingleton` 里提交到线程池。
4. 启动类分层：核心链路 Bean 优先，非核心（报表、导出、定时任务）懒加载或延迟初始化。

### 启动耗时可视化脚本

```python
#!/usr/bin/env python3
import requests, json, sys

url = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:9040/actuator/startup"
data = requests.get(url, timeout=5).json()

print(f"{'Duration(ms)':>12}  {'Step'}")
print("-" * 80)
for event in data.get("events", []):
    dur = event.get("duration", 0)
    if dur > 100:  # 只显示 >100ms
        tags = ", ".join(f"{k}={v}" for k, v in event.get("tags", {}).items())
        print(f"{dur:>12.1f}  {event['name']}  [{tags}]")
```

输出示例：
```
 Duration(ms)  Step
--------------------------------------------------------------------------------
     1245.3  spring.beans.instantiation  [bean=orderService, type=Service]
      892.1  spring.beans.instantiation  [bean=entityManagerFactory, type=FactoryBean]
      567.4  spring.context.refresh  [context=orderApplication]
      342.1  spring.boot.application.started
```

---

## 八、测试与可观测性的闭环：从 CI 到生产

| 环节 | 工具/手段 | 产出 |
|------|-----------|------|
| 单测 | JUnit + Mockito | 逻辑正确性、边界覆盖 |
| 切片测试 | @WebMvcTest / @DataJpaTest / @RestClientTest | 层级隔离验证、Mock 边界 |
| 集成测试 | @SpringBootTest + Testcontainers | 真实中间件、全链路 |
| 契约测试 | Spring Cloud Contract / Pact | 接口兼容性、防破坏性变更 |
| CI 指标门禁 | JaCoCo 覆盖率、Mutation Testing (Pitest) | 质量基线 |
| 本地可观测 | Actuator + Micrometer + Prometheus (Docker) + Grafana | 开发期性能基线 |
| 生产可观测 | Prometheus + Grafana + Zipkin/SkyWalking + Loki | 全链路追踪、告警、复盘 |
| 启动分析 | BufferingApplicationStartup + /actuator/startup | 启动性能基线、回归检测 |

落到执行层面，这几件事值得固定成团队习惯：
1. **测试分层跑**：单测+切片每提交跑（< 2min），集成测试夜间/合并前跑（Testcontainers 串行，forkCount=1）。
2. **指标命名规范**：`<domain>.<action>.<measure>`，如 `order.create.duration`、`inventory.deduct.failed`，Tag 固定 `biz`、`env`、`zone`。
3. **告警分级**：P0（服务 DOWN、错误率 > 5%）、P1（P99 延迟 > 1s、熔断打开）、P2（启动耗时回归 > 20%、连接池使用率 > 80%）。
4. **日志分级**：ERROR 含 traceId/spanId 直接进告警；WARN 含关键业务标识（orderId、userId）便于检索；INFO 仅关键节点（入参、出参、外部调用）。
5. **复盘流程**：出事先看 Grafana 面板（指标）、再看 Zipkin/SkyWalking（调用链）、最后看 Loki（日志细节），三支柱缺一不可。

---

## 九、常见坑与避坑指南

### 测试层面
1. **@MockBean 污染上下文**：`@MockBean` 定义的替身会进入 TestContext 的缓存键，同一测试类里每个方法换一套 Mock，等于每次都要重建上下文，启动时间明显变长。解决：把不同 Mock 组合拆到 `@Nested` 内部类，或统一在 `@BeforeEach` 里 `Mockito.reset()` 清桩。
2. **Testcontainers 并行冲突**：`forkCount>1` 时多 JVM 进程各自启动容器，端口冲突、资源耗尽。解决：集成测试强制串行 `forkCount=1`，或用共享容器模式（需外部编排）。
3. **@DynamicPropertySource 非 static**：忘记加 `static` 导致注入失败，报错极其隐蔽。养成肌肉记忆：`@DynamicPropertySource static void`。
4. **MockMvc vs WebTestClient 混用**：同一测试类混用会导致端口冲突或上下文不一致。选一个风格：Servlet 栈用 MockMvc，响应式栈用 WebTestClient。

### 可观测性层面
1. **指标基数爆炸**：URI 带动态参数（`/user/{id}`）直接做 Tag，Prometheus 标签值无限增长。必须用 `MeterFilter.deny()` 或 `MeterFilter.replace()` 归一化为 `/user/{id}`。
2. **Timer 百分位误导**：`publishPercentiles(0.99)` 在低 QPS 下不准（样本太少）。低流量服务改用 `publishPercentileHistogram()` 让 Prometheus 服务端算分位数。
3. **MDC 丢失 traceId**：`CompletableFuture.supplyAsync()` 默认不继承 MDC。必须用 `ContextPropagatingExecutorService` 或手动 `MDC.setContextMap()`。
4. **采样率设置过高**：生产 100% 采样会把 Zipkin/SkyWalking 写挂。默认 10% + 错误全采样，关键链路单独配置高采样。
5. **启动耗时分析不持久化**：`BufferingApplicationStartup` 只在内存，重启丢失。生产配合 `FlightRecorderApplicationStartup` + JFR 文件落盘，或定时拉取 `/actuator/startup` 入库。

### 契约测试层面
1. **契约过度耦合**：消费者把内部字段、非必要字段写进契约，生产者重构极其痛苦。契约只定「必须有的、稳定的」，用正则/类型匹配而非固定值。
2. **Provider 验证环境不隔离**：契约验证跑在共享测试环境，数据脏读导致假阴性。必须用独立测试容器或 Mock 外部依赖。
3. **Pact Broker 版本管理混乱**：无 `can-i-deploy` 门禁，消费者升级 Pact 但 Provider 未验证就发布。CI 必须集成 `pact broker can-i-deploy`。

---

## 十、性能基线与容量规划

### 测试环境建立性能基线
每次发布前在 Staging 跑标准负载，采集关键指标建立基线：

```yaml
# 性能基线模板（示例值，需按实际业务校准）
baselines:
  http_latency_p99_ms: 200
  http_error_rate: 0.001
  jvm_heap_used_percent: 60
  db_connection_pool_usage: 50
  redis_command_latency_p99_ms: 5
  startup_time_seconds: 45
```

对比靠 CI/CD 集成 `promtool query instant` 抓当前指标，与基线做差值比较，任意核心指标偏离 > 20% 直接阻断发布。基线本身也要维护，每季度随业务增长重新校准，否则「基线过旧」会制造假阳性，把正常波动拦在门外。

### 容量规划公式
```
目标实例数 = (峰值 QPS * 平均 RT * 安全系数) / 单实例最大吞吐
```
- 峰值 QPS：历史峰值 * 1.5（预留增长）
- 平均 RT：含下游调用、DB、序列化全链路
- 安全系数：1.5~2.0（单实例挂掉不影响整体）
- 单实例最大吞吐：压测得出，CPU 70%、Heap 70% 时的 QPS

拿订单服务算一遍：峰值 5000 QPS，平均 RT 80ms，压测单实例 800 QPS（CPU 70%），代入公式得到目标实例数 = (5000 * 1.5 * 0.08 * 1.5) / 800 ≈ 12 个 Pod。K8s HPA 配 `minReplicas=8, maxReplicas=30, targetCPUUtilizationPercentage=60`。

### 启动时间预算
| 阶段 | 预算 | 超标处理 |
|------|------|----------|
| 类扫描 + BeanDefinition 解析 | 3s | 剔除无用 `@ComponentScan`、合并配置类 |
| Bean 实例化（单例非懒加载） | 15s | 懒加载非核心 Bean、异步初始化 |
| 嵌入式容器启动 + 端口监听 | 2s | 检查端口冲突、Netty boss/worker 线程数 |
| ApplicationRunner/CommandLineRunner | 5s | 非阻塞任务改 `@Async`、耗时任务延迟执行 |
| **总计** | **25s** | **超 30s 必须优化** |

线上靠定时拉取 `/actuator/startup`：`spring.boot.application.ready` 超过 30s 触发 P2 告警，再回头排查慢 Bean。

---

## 十一、团队协作规范：测试与观测的「定义完成」

### Definition of Done（测试篇）
- [ ] 单测覆盖核心业务逻辑 ≥ 80%（JaCoCo 强制）
- [ ] 切片测试覆盖所有 Controller / Repository / RestClient 入口
- [ ] 集成测试覆盖核心全链路（下单、支付、退款、取消）
- [ ] 契约测试：Provider 验证通过，Consumer `can-i-deploy` 绿灯
- [ ] 性能基线对比通过，无回归
- [ ] 混沌工程：注入下游延迟 500ms、错误率 10%，熔断/降级/重试生效验证

### Definition of Done（观测篇）
- [ ] 所有接口有 `Timer` 指标（含 p50/p95/p99）
- [ ] 关键业务节点有 `Counter`（成功/失败/超时/熔断/降级）
- [ ] 资源池有 `Gauge`（连接池、线程池、缓存命中率）
- [ ] 链路追踪：入口服务 100% 采样，下游 10% + 错误全采样
- [ ] 日志：ERROR 含 traceId/spanId，WARN 含业务主键，INFO 仅关键节点
- [ ] 告警：P0/P1/P2 三级规则已在 Grafana 配置，且有对应 Runbook
- [ ] 仪表盘：服务级 RED 面板（Rate/Errors/Duration）、JVM、DB、Cache、MQ 全覆盖

### Runbook 模板（告警响应 SOP）
```markdown
# 告警：{alertname}
## 现象
- 触发条件：{expr}
- 影响范围：{service}/{instance}
## 排查步骤
1. 打开 Grafana {dashboard_uid} 看 RED 指标
2. 点击 traceId 跳转 Zipkin/SkyWalking 看调用链
3. 用 traceId 在 Loki 检索 ERROR 日志
4. 对照 Runbook 第 {n} 步执行处置
## 处置动作
- 熔断打开：检查下游健康，确认后手动重置或等待自动恢复
- 错误率飙升：回滚最近发布、切流量到旧版本、扩容
- 延迟飙升：检查慢 SQL、GC、线程池、下游 RT
## 升级路径
- 5 分钟未缓解 → 呼叫 On-call 主责
- 15 分钟未缓解 → 升级到架构师/技术负责人
- 30 分钟未缓解 → 启动应急预案（全量回滚/降级/熔断全开）
```

---

## 十二、工具链选型与落地清单

### 测试工具链对比

| 场景 | 推荐工具 | 备选 | 避坑点 |
|------|----------|------|--------|
| 单元测试 | JUnit 5 + Mockito + AssertJ | TestNG + MockK | Mockito 不能 Mock final/static/private，需 `mockito-inline` |
| 切片测试 | `@WebMvcTest`/`@DataJpaTest`/`@RestClientTest` | 手写 `@SpringBootTest` + `@AutoConfigure...` | 切片注解会屏蔽大量自动配置，依赖缺失时补 `@Import` |
| 集成测试 | `@SpringBootTest` + Testcontainers | 共享测试环境 + WireMock | 共享环境数据脏读、版本冲突，Testcontainers 隔离性最强 |
| 契约测试 | Spring Cloud Contract (单仓库) / Pact (多团队) | OpenAPI 验证 | OpenAPI 只验证结构不验证语义，契约测试验证行为 |
| 性能测试 | JMeter / k6 / Gatling | Locust | JMeter GUI 易用但分布式压测配置繁琐，k6 代码即配置更适合 CI |
| 变异测试 | Pitest | 无 | 运行极慢，仅核心模块跑，CI 夜间跑 |

### 可观测性工具链选型

| 能力 | 首选方案 | 备选 | 选型理由 |
|------|----------|------|----------|
| 指标采集 | Micrometer + Prometheus | Micrometer + InfluxDB | Prometheus 生态最全，PromQL 强，Grafana 模板最多 |
| 链路追踪 | Micrometer Tracing + Zipkin/SkyWalking | OpenTelemetry Collector + Jaeger | Spring Boot 原生集成，零代码侵入，Observation 统一指标与追踪 |
| 日志聚合 | Loki + Promtail | ELK/EFK | Loki 只索引 Label 不全文索引，成本低 10 倍，配合 Grafana 完美 |
| 告警引擎 | Alertmanager + Grafana Alerting | PagerDuty / Opsgenie | Alertmanager 原生支持 Prometheus，分组/抑制/静默语义清晰 |
| 仪表盘 | Grafana | Kibana / Datadog | Grafana 多数据源、模板变量、Dashboard as Code (Jsonnet) 最成熟 |

### 本地开发环境一键启动

```yaml
# docker-compose.observability.yml
version: '3.8'
services:
  prometheus:
    image: prom/prometheus:v2.47
    ports: ["9090:9090"]
    volumes: ["./prometheus.yml:/etc/prometheus/prometheus.yml"]
    command: --config.file=/etc/prometheus/prometheus.yml --storage.tsdb.path=/prometheus
  grafana:
    image: grafana/grafana:10.1
    ports: ["3000:3000"]
    environment:
      - GF_INSTALL_PLUGINS=grafana-piechart-panel
    volumes: ["./grafana/provisioning:/etc/grafana/provisioning"]
  loki:
    image: grafana/loki:2.9
    ports: ["3100:3100"]
    command: -config.file=/etc/loki/local-config.yaml
  promtail:
    image: grafana/promtail:2.9
    volumes: ["/var/log:/var/log", "./promtail-config.yaml:/etc/promtail/config.yml"]
  zipkin:
    image: openzipkin/zipkin:2.24
    ports: ["9411:9411"]
    environment:
      - STORAGE_TYPE=mem
  tempo:
    image: grafana/tempo:2.3
    ports: ["3200:3200", "4317:4317", "4318:4318"]
    command: -config.file=/etc/tempo.yaml
```

开发者执行 `docker compose -f docker-compose.observability.yml up -d`，本地即拥有完整观测栈。应用配置 `management.zipkin.tracing.endpoint=http://localhost:9411/api/v2/spans`、`logging.loki.url=http://localhost:3100/loki/api/v1/push` 即可接入。

---

## 十三、从零搭建：最小可行观测栈（MVP）

对于新项目或遗留系统改造，按下面的顺序分阶段落地，每个阶段都能单独交付价值：

### Phase 1：指标优先（1 周）
第一阶段只解决指标：所有服务暴露 `/actuator/prometheus`，Prometheus 抓取，Grafana 导入 Spring Boot 官方 Dashboard (10280)。

```yaml
# 最小配置
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  endpoint:
    health:
      show-details: always
  metrics:
    tags:
      application: ${spring.application.name}
      env: ${SPRING_PROFILES_ACTIVE:dev}
```

验收看 Grafana 面板：JVM 内存、GC、HTTP 请求率/错误率/延迟、DataSource 连接池、Tomcat 线程池都在。整阶段无代码侵入，纯配置。

### Phase 2：健康检查与探针（2 天）
第二阶段让 K8s 的 Liveness/Readiness 探针真正生效，并补上自定义的下游依赖健康检查。

```java
@Component
public class DatabaseHealthIndicator implements HealthIndicator {
    private final DataSource dataSource;
    public Health health() {
        try (Connection c = dataSource.getConnection()) {
            return c.isValid(2) ? Health.up().build() : Health.down().build();
        } catch (SQLException e) {
            return Health.down(e).build();
        }
    }
}
```

验收标准是 Pod 启动后 Ready 才接流量，下游挂了自动摘除，不拖垮上游。

### Phase 3：链路追踪（1 周）
第三阶段引入 `micrometer-tracing-bridge-brave` + Zipkin，采样率 10%，错误全采样，日志用 MDC 关联。

```xml
<!-- logback-spring.xml 关键片段 -->
<springProperty scope="context" name="traceId" source="logging.trace.id" defaultValue="[%X{traceId:-}]"/>
<pattern>%d{yyyy-MM-dd HH:mm:ss.SSS} %thread ${traceId} %-5level %logger{36} - %msg%n</pattern>
```

验收时随便挑一条报错日志，点 traceId 能跳到 Zipkin 看到完整调用链，耗时分布也清楚。

### Phase 4：业务指标与告警（持续）
第四阶段给核心业务流程埋 `Timer`/`Counter`，建立 RED 告警规则，并配上 Runbook。

```java
// 订单创建全链路指标
Timer.Sample sample = Timer.start(meterRegistry);
try {
    return orderService.create(req);
} catch (Exception e) {
    Counter.builder("order.create.failed").tag("error", e.getClass().getSimpleName()).register(meterRegistry).increment();
    throw e;
} finally {
    sample.stop(Timer.builder("order.create.duration").tag("biz", "order").register(meterRegistry));
}
```

验收看两件事：业务异常（如库存不足、支付失败）是否有独立 Counter，运营和客服能不能从 Grafana 看到实时业务漏斗。

### Phase 5：日志聚合与复盘闭环（1 周）
最后是日志：Loki + Promtail 收集所有 Pod 日志，Label 带 `service`、`namespace`、`pod`、`level`，Grafana Explore 支持 traceId 关联跳转。

验收等于完整走一遍线上故障复盘：Grafana 告警，点 traceId，Zipkin 看调用链，同一个 traceId 在 Loki 检索全上下文日志，定位根因，最后更新 Runbook。

---

## 十四、遗留系统改造指南：不停机接入观测

### 1. 无侵入式接入 Actuator
- Spring Boot 1.x/2.x：引入 `spring-boot-starter-actuator`，配置 `management.endpoints.web.exposure.include=health,info,metrics,prometheus`
- 非 Spring Boot：用 `jmx_exporter` / `prometheus_jmx_agent` 暴露 JVM 指标，或在应用埋点 `Prometheus Pushgateway`（仅批量/定时任务用）

### 2. 字节码注入追踪（不改代码）
- SkyWalking Java Agent：`-javaagent:skywalking-agent.jar -Dskywalking.agent.service_name=xxx`，零代码侵入自动追踪 HTTP/Dubbo/MySQL/Redis/MQ
- OpenTelemetry Java Agent：`-javaagent:otel-agent.jar -Dotel.service.name=xxx -Dotel.exporter.otlp.endpoint=http://collector:4317`，标准化更强

### 3. 日志改造最小集
- 统一日志格式：JSON + traceId/spanId 字段，Logback `LogstashEncoder` 或 Log4j2 `JsonTemplateLayout`
- 统一输出 stdout，容器平台收集，不落本地磁盘
- 敏感字段脱敏：`%replace(%msg){'password=\\w+', 'password=***'}`

### 4. 渐进式契约测试
- 现有接口先用 OpenAPI/Swagger 导出规范，生成 Consumer 存根
- 新接口强制 Contract Testing，老接口按变更频率逐步补契约
- Provider 验证跑在独立 CI 流水线，不阻塞主流水线

---

## 十五、结语：把可观测性写进代码审查清单

代码审查（Code Review）是落地可观测性的最佳时机。建议在团队 PR 模板里加入以下检查项，强制作者自证、Reviewer 核验：

```markdown
## 可观测性自查清单（PR 必填）

### 指标
- [ ] 新增接口有 `Timer`（p50/p95/p99）+ `Counter`（成功/失败/超时）
- [ ] 新增资源池（连接池/线程池/缓存）有 `Gauge` 监控使用率
- [ ] 指标命名符合 `<domain>.<action>.<measure>` 规范，Tag 含 `biz/env/zone`
- [ ] 无高基数 Tag（如 userId、orderId、requestId 直接做 Tag）

### 追踪
- [ ] 新增异步边界（`@Async`/`CompletableFuture`/响应式）已配置 ContextPropagation
- [ ] 跨服务调用（RestTemplate/WebClient/Feign/Dubbo）已自动传递 TraceContext
- [ ] 关键业务节点有手动 `Observation` 埋点，含 `lowCardinality` 与 `highCardinality` 区分

### 日志
- [ ] ERROR 日志含 `traceId`/`spanId`，WARN 含业务主键，INFO 仅关键节点
- [ ] 无敏感信息明文（密码、Token、身份证、银行卡已脱敏）
- [ ] 日志格式统一为 JSON，字段含 `timestamp`/`level`/`logger`/`traceId`/`message`

### 告警与文档
- [ ] 新增告警规则已在 Grafana 配置，含 `for` 持续时间、标签路由、Runbook 链接
- [ ] Runbook 已更新：现象/排查步骤/处置动作/升级路径四要素齐全
- [ ] 契约测试：Consumer 契约已提交，Provider 验证流水线绿灯

### 测试
- [ ] 单测覆盖核心分支 ≥ 80%，切片测试覆盖新增 Controller/Repository/Client
- [ ] 集成测试：Testcontainers 真实中间件，覆盖核心全链路
- [ ] 性能基线：Staging 压测通过，关键指标无回归
```

Reviewer 那边有几个固定的 grep 动作，比通读 diff 有效：
1. **指标命名**：当场 grep `meterRegistry`、`Timer.builder`、`Counter.builder`，检查命名规范
2. **Trace 传播**：搜 `@Async`、`supplyAsync`、`subscribeOn`，确认有 `ContextPropagatingExecutor` 或手动传播
3. **高基数**：搜 `tag("userId")`、`tag("orderId")`、`tag("requestId")`，必须改为 `highCardinality` 或移除
4. **日志脱敏**：搜 `password`、`token`、`secret`、`idCard`、`bankCard`，确认有 `%replace` 或手动脱敏

可观测性本身就是功能的一部分，事后补票的代价前面几节已经反复出现。业务代码提交时把监控代码一起提交，就不至于上线后才发现某条路径根本没有任何数据。

---

_Spring 系列 11｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_