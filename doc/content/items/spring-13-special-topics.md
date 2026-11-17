# 专题杂谈与最佳实践清单：事件、缓存、调度、WebSocket、Batch、GraphQL 与版本升级指南

> 标签：Spring 事件、缓存抽象、任务调度、WebSocket、RSocket、Spring Batch、Spring Integration、Spring for GraphQL、Spring Shell、国际化、版本升级

前十二篇把 Spring 的地基、装修方案、核心机制（IoC、AOP、MVC、事务、WebFlux、安全、测试）都过了一遍。这篇收尾，把零散但实战高频的专题串起来：事件驱动怎么不乱、缓存抽象怎么不踩坑、定时任务怎么不重跑、WebSocket/RSocket 怎么选、Batch/Integration/GraphQL/Shell 各自的适用边界，最后给一份**版本升级清单**和**最佳实践总表**。每节只讲机制边界与避坑点，不展开教程。

![事件驱动、异步执行、任务调度：三套并发模型的分工与边界](assets/spring-13-async-scheduling.svg)

![缓存抽象、Bean Validation、WebSocket/RSocket：横切能力的接入点](assets/spring-13-cache-ws-validation.svg)

![批处理、集成、GraphQL、Shell、I18N：企业级扩展模块全景](assets/spring-13-batch-integration-graphql.svg)

---

## 一、事件与异步：别把三套模型混用

Spring 提供三套"解耦/并发"机制，各有契约边界，**混用是故障源头**：

| 机制 | 核心类/注解 | 执行语义 | 适用场景 | 禁忌 |
|------|-------------|----------|----------|------|
| **ApplicationEvent** | `ApplicationEventPublisher`、`@EventListener` | 默认**同步**、同线程、有序（`@Order`） | 领域事件、同进程解耦、事务后通知 | 别在监听器里做耗时 IO，会阻塞发布者 |
| **@TransactionalEventListener** | `@TransactionalEventListener(phase = AFTER_COMMIT)` | 绑定事务阶段，**同步**执行在提交后 | 发消息、写审计、触发下游流程 | 别期望异步，事务提交后仍在原线程 |
| **@Async** | `@Async("taskExecutor")` + `TaskExecutor` | **真异步**，线程池隔离、返回 `Future`/`CompletableFuture` | 耗时计算、外部调用、文件处理 | 别在事务方法上直接加 `@Async`（事务上下文丢失） |

**组合陷阱**：
- `@EventListener` + `@Async` 可行，但**失去事务绑定**——事件发布时事务可能还没提交，异步监听器跑起来时读不到新数据。要么用 `@TransactionalEventListener`（同步），要么在监听器里手动 `TransactionTemplate.execute()` 重开事务。
- Reactor `Sinks.many().multicast().onBackpressureBuffer()` 做事件总线时，**背压策略要显式选**。`onBackpressureBuffer()` 无界缓存会 OOM，`onBackpressureDrop()` 丢事件，`onBackpressureLatest()` 只保留最新。生产建议 `onBackpressureBuffer(10000, BufferOverflowStrategy.ERROR)` + 监控队列积压。

**实战模板**：
```java
@Component
@RequiredArgsConstructor
public class OrderEventHandlers {
    private final ApplicationEventPublisher publisher;
    private final TaskExecutor asyncExecutor; // 专用虚拟线程池

    // 1. 领域事件：同步、事务内、可回滚
    @EventListener
    public void handleOrderCreated(OrderCreatedEvent event) {
        // 同一事务里，可安全读写 DB
        inventoryService.reserve(event.getItems());
    }

    // 2. 事务后通知：同步、事务提交后、可安全发外部消息
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOrderCommitted(OrderCommittedEvent event) {
        messageSender.send(OrderTopic.ORDER_PAID, event.getOrderId());
    }

    // 3. 耗时异步：解耦、不阻塞主流程、自带重试/熔断
    @Async("virtualTaskExecutor")
    public CompletableFuture<Void> handleOrderAsync(OrderAsyncEvent event) {
        return CompletableFuture.runAsync(() -> {
            reportService.generate(event.getOrderId());
            notificationService.push(event.getBuyerId(), "订单已生成");
        }, asyncExecutor);
    }
}
```

---

## 二、缓存抽象：声明式简单，运行时易翻车

`@Cacheable`/`@CachePut`/`@CacheEvict` 看起来像魔法，实则是 `CacheInterceptor` 围绕方法织入的 AOP 代理。核心接口：

| 接口 | 实现 | 选型建议 |
|------|------|----------|
| `CacheManager` | `CaffeineCacheManager`（本地）、`RedisCacheManager`（分布式）、`CompositeCacheManager`（多级） | 单体用 Caffeine，微服务用 Redis，热数据二级缓存用 Composite |
| `KeyGenerator` | `SimpleKeyGenerator`（默认）、自定义 SpEL | 复杂参数必写自定义 `KeyGenerator`，别靠默认 `toString()` |
| `CacheResolver` | `SimpleCacheResolver`、动态解析 | 多缓存名按条件路由时用 |
| `CacheErrorHandler` | `SimpleCacheErrorHandler`（抛异常）、忽略错误 | **生产必须配忽略错误**，Redis 抖动别把业务炸了 |

**高频坑位**：

1. **`@Cacheable` 同类内部调用不生效**。AOP 代理只拦截外部调用，`this.cachedMethod()` 走原始对象。解法：拆类、或注入自己 `ApplicationContext.getBean(ThisClass.class).cachedMethod()`、或用 `CacheTemplate` 编程式。
2. **条件缓存 `condition`/`unless` 里访问参数要用 `#p0`、`#root.args`**。SpEL 表达式里 `#result` 只有 `unless` 可用，`condition` 只有入参。
3. **序列化陷阱**：Redis 存对象默认 JDK 序列化（不安全、不跨语言）。配 `GenericJackson2JsonRedisSerializer`，实体类加 `@JsonTypeInfo(use = Id.CLASS, include = As.PROPERTY)` 保留类型信息。
4. **缓存穿透/击穿/雪崩**：`@Cacheable` 无内置防护。Caffeine 用 `CaffeineSpec` 配 `refreshAfterWrite` + `maximumSize`；Redis 用 `Redisson` 分布式锁 `tryLock` + 双重检查，或 `CacheManager` 层面接入 `CacheGuard` 切面。
5. **多级缓存一致性**：CompositeCacheManager 读时先查 L1（Caffeine）再查 L2（Redis），写时双写。L1 失效通知靠 Redis Pub/Sub 广播 `cache:invalidate:key`，本地监听器清 L1。Spring Boot 3.2+ `RedisCacheManager` 已内置 `cache:notify` 频道，配 `spring.cache.redis.enable-notifications=true` 即可。

**编程式模板**（比注解更可控）：
```java
@Service
@RequiredArgsConstructor
public class ProductService {
    private final CacheManager cacheManager;
    private final ProductRepository repository;

    public ProductDto getProduct(Long id) {
        Cache cache = cacheManager.getCache("products");
        return cache.get(id, () -> repository.findById(id)
            .map(this::toDto)
            .orElseThrow(() -> new NotFoundException("Product " + id)));
    }

    public void updateProduct(Long id, ProductDto dto) {
        repository.save(toEntity(dto));
        Cache cache = cacheManager.getCache("products");
        cache.put(id, dto); // CachePut 语义
        cache.evict("products:category:" + dto.getCategoryId()); // 关联清理
    }
}
```

---

## 三、任务调度：单机 `@Scheduled` 别进集群

| 方案 | 核心组件 | 适用场景 | 关键配置 |
|------|----------|----------|----------|
| **@Scheduled** | `ThreadPoolTaskScheduler`、CronTrigger | 单机、轻量、运维脚本、报表生成 | `spring.task.scheduling.pool.size`、避免长任务阻塞池 |
| **Quartz** | `SchedulerFactoryBean`、JobDetail/Trigger、JDBC JobStore | 分布式、持久化、集群、Misfire 策略 | `spring.quartz.job-store-type=jdbc`、集群 `org.quartz.jobStore.isClustered=true` |
| **Spring Batch JobScheduler** | `JobLauncher`、`JobOperator`、分区 Step | 批量数据处理、重启性、分片并行 | `JobParameters` 幂等键、分区 `PartitionHandler` |

**`@Scheduled` 进集群的后果**：每个节点都跑一遍，数据重复处理、报表重复生成、外部接口重复调用。别用"分布式锁包一层"修补——锁竞争、锁过期、时钟漂移全是坑。要么上 Quartz，要么只在单节点跑（K8s `leader-election`、Nacos 单节点调度）。

**Quartz Misfire 策略**（任务错过触发时怎么补）：
- `MISFIRE_INSTRUCTION_SMART_POLICY`（默认）：SimpleTrigger 立即补发一次，CronTrigger 跳过补下一次。
- `MISFIRE_INSTRUCTION_FIRE_ONCE_NOW`：立即补发一次，后续按正常频率。
- `MISFIRE_INSTRUCTION_DO_NOTHING`：不补，等下一个周期。

生产建议：**核心业务定时任务（对账、结算、清理）上 Quartz JDBC JobStore + MISFIRE_INSTRUCTION_FIRE_ONCE_NOW**，并配监控告警 `quartz.trigger.misfired`。

**Cron 表达式**：Spring 用 Quartz 语法（6 位：秒 分 时 日 月 周），标准 Linux cron 是 5 位（无秒）。`@Scheduled(cron = "0 0 2 * * ?")` 每天 2 点；`@Scheduled(cron = "0 */5 * * * ?")` 每 5 分钟。**测试用 `CronExpression.isSatisfiedBy(Date)` 离线验证，别靠部署后观察。**

---

## 四、邮件、验证、WebSocket、RSocket：横切能力的最小可用配置

### 4.1 JavaMail + Spring Mail
```yaml
spring:
  mail:
    host: smtp.exmail.qq.com
    port: 465
    protocol: smtps
    username: noreply@example.com
    password: ${MAIL_PASSWORD}
    properties:
      mail:
        smtp:
          ssl:
            enable: true
            trust: "*"
          auth: true
          timeout: 5000
          connectiontimeout: 5000
          writetimeout: 5000
```
**坑**：`MimeMessagePreparator` 回调里设置 `setHeader("X-Priority", "1")` 标高优先级；批量发用 `JavaMailSender.send(MimeMessage[])` 复用连接；附件用 `FileSystemResource` 而非 `ByteArrayResource` 避免大文件 OOM。

### 4.2 Bean Validation：分组校验与方法级校验
```java
public interface CreateGroup {}  // 创建时校验
public interface UpdateGroup {}  // 更新时校验

@Data
public class UserDto {
    @NotNull(groups = UpdateGroup.class)  // 更新必须有 ID
    private Long id;

    @NotBlank(groups = {CreateGroup.class, UpdateGroup.class})
    @Size(max = 20)
    private String username;

    @Email(groups = CreateGroup.class)  // 创建时校验邮箱格式
    private String email;
}

@RestController
@Validated  // 类级开启方法校验
public class UserController {
    @PostMapping
    public UserDto create(@Validated(CreateGroup.class) @RequestBody UserDto dto) { ... }

    @PutMapping("/{id}")
    public UserDto update(@PathVariable Long id, @Validated(UpdateGroup.class) @RequestBody UserDto dto) { ... }
}
```
**方法级校验**（Service 层）需显式注册 `MethodValidationPostProcessor`：
```java
@Configuration
public class ValidationConfig {
    @Bean
    public MethodValidationPostProcessor methodValidationPostProcessor() {
        return new MethodValidationPostProcessor();
    }
}
@Service
@Validated
public class UserService {
    public void updateProfile(@NotNull @Valid UserProfileDto dto) { ... } // 参数校验
    @NotNull // 返回值校验
    public UserDto getProfile(@NotNull Long id) { ... }
}
```

### 4.3 WebSocket + STOMP：心跳、重连、认证
```java
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue")
                .setHeartbeatValue(new long[]{10000, 20000}); // 客户端 10s 发心跳，服务端 20s 无心跳断开
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOrigins("https://app.example.com")
                .withSockJS(); // 降级 HTTP 长轮询
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new JwtHandshakeInterceptor()); // 握手时从 query param / header 取 token
    }
}
```
**认证**：`JwtHandshakeInterceptor` 在 `beforeHandshake` 里解析 token，放入 `attributes`，后续 `@MessageMapping` 方法用 `@Header("simpUser") Principal principal` 取当前用户。**心跳必须双向配**，否则负载均衡层（Nginx/ALB）空闲超时切断连接，客户端感知不到。

### 4.4 RSocket：还在孵化，生产慎用
Spring Boot 3.2+ `spring-boot-starter-rsocket` 仍标记实验性。四种交互模型：
- **Request-Response**：传统 RPC，`Mono<Response>`。
- **Fire-and-Forget**：单向通知，`Mono<Void>`。
- **Request-Stream**：服务端流式推送，`Flux<Response>`。
- **Channel**：双向流，`Flux<Response> handle(Flux<Request>)`。

**元数据传递**：`SETUP` 帧、`METADATA_PUSH` 帧携带认证、路由、追踪信息。`MimeType` 约定 `message/x.rsocket.composite-metadata.v0`，用 `CompositeMetadataCodec` 编解码。**生产坑**：负载均衡层需支持 RSocket（TCP/WebSocket 传输）、连接级流控、Resume 令牌持久化。现阶段建议**内网服务间通信**用，对外网关仍用 HTTP/WebSocket。

---

## 五、Spring Batch / Integration / GraphQL / Shell / I18N：各司其职

### 5.1 Spring Batch：批量处理的"事务边界 + 重启性"
核心模型：`Job` → 多个 `Step` → `Chunk`（`ItemReader` → `ItemProcessor` → `ItemWriter`）。Chunk 大小 = 事务提交频率，太小事务开销大，太大内存压力大、回滚代价大。

```java
@Configuration
@EnableBatchProcessing
@RequiredArgsConstructor
public class BatchConfig {
    private final JobRepository jobRepository;
    private final PlatformTransactionManager txManager;
    private final DataSource dataSource;

    @Bean
    public Job importJob(Step importStep) {
        return new JobBuilder("importJob", jobRepository)
                .start(importStep)
                .build();
    }

    @Bean
    public Step importStep(ItemReader<CsvRecord> reader,
                           ItemProcessor<CsvRecord, Entity> processor,
                           ItemWriter<Entity> writer) {
        return new StepBuilder("importStep", jobRepository)
                .<CsvRecord, Entity>chunk(100, txManager) // Chunk size = 100
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .faultTolerant()
                .skip(ParseException.class).skipLimit(1000) // 跳过坏行
                .retry(TransientDataAccessException.class).retryLimit(3)
                .listener(new StepExecutionListener() { ... }) // 进度回调
                .build();
    }
}
```
**分区并行**（大文件导入）：`PartitionHandler` + `TaskExecutorPartitionHandler`，每分区跑独立 Step，聚合结果。**远程分块**：Manager 节点分发分区，Worker 节点（独立进程）执行 Chunk，通过消息队列通信。

### 5.2 Spring Integration：系统集成管道，别写胶水代码
DSL 风格定义流程：
```java
@Configuration
@EnableIntegration
public class IntegrationConfig {
    @Bean
    public IntegrationFlow sftpInboundFlow(SftpInboundFileSynchronizer synchronizer,
                                           SftpInboundChannelAdapterSpec adapterSpec) {
        return IntegrationFlows
                .from(adapterSpec
                        .synchronizer(synchronizer)
                        .localDirectory(new File("/tmp/inbound"))
                        .autoCreateLocalDirectory(true)
                        .localFilter(new AcceptOnceFileListFilter())
                        .remoteDirectory("/remote/in"),
                        e -> e.poller(Pollers.fixedDelay(5000).maxMessagesPerPoll(100)))
                .transform(Files.toStringTransformer(StandardCharsets.UTF_8))
                .split(Transformers.fromJsonArray())
                .<JsonNode, OrderDto>transform(this::parseOrder)
                .handle(orderService::saveOrder)
                .get();
    }
}
```
**错误处理**：全局 `errorChannel` 捕获 `ErrorMessage`，`payload` 是异常，`headers` 有 `integrationMessage` 原消息。配 `ErrorMessageStrategy` 重试、死信队列、告警。

### 5.3 Spring for GraphQL：Schema-first + DataLoader 解决 N+1
```graphql
# schema.graphqls
type Query {
  order(id: ID!): Order
  ordersByUser(userId: ID!): [Order!]!
}

type Order {
  id: ID!
  user: User!
  items: [OrderItem!]!
}

type User {
  id: ID!
  name: String!
}
```
```java
@Controller
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;
    private final DataLoaderRegistry dataLoaderRegistry;

    @SchemaMapping
    public Order order(@Argument String id) {
        return orderService.findById(id);
    }

    @BatchMapping(type = "Order", field = "user")
    public Map<String, User> users(List<Order> orders) {
        // DataLoader 批量加载，单请求内合并同类查询
        Set<String> userIds = orders.stream().map(Order::getUserId).collect(toSet());
        return orderService.findUsersByIds(userIds).stream()
                .collect(toMap(User::getId, Function.identity()));
    }

    @BatchMapping(type = "Order", field = "items")
    public Map<String, List<OrderItem>> items(List<Order> orders) {
        Set<String> orderIds = orders.stream().map(Order::getId).collect(toSet());
        return orderService.findItemsByOrderIds(orderIds).stream()
                .collect(groupingBy(OrderItem::getOrderId));
    }
}
```
`@BatchMapping` 配合 `DataLoader`，单请求内把 N 个 `Order.user` 合并成 1 次 `findUsersByIds`，彻底解决 N+1。**订阅**用 `@SubscriptionMapping` + `Flux`，传输层支持 HTTP（SSE）、WebSocket、RSocket。

### 5.4 Spring Shell 3.x：运维 CLI 的最小骨架
```java
@ShellComponent
@RequiredArgsConstructor
public class AdminCommands {
    private final UserService userService;
    private final OrderService orderService;

    @ShellMethod("列出用户")
    public List<UserDto> users(@ShellOption(defaultValue = "20") int limit) {
        return userService.list(limit);
    }

    @ShellMethod("重算订单价格")
    public String recalc(@ShellOption String orderId) {
        orderService.recalculatePrice(orderId);
        return "Done";
    }

    @ShellMethodAvailability("recalc")
    public Availability recalcAvailability() {
        return SecurityContextHolder.getContext().getAuthentication() != null
                ? Availability.available()
                : Availability.unavailable("请先登录");
    }
}
```
依赖 `spring-shell-starter`，JLine 3 提供补全、高亮、历史记录。适合做**运维管理命令**（数据修复、报表导出、配置下发），别拿来写业务交互。

### 5.5 国际化：`MessageSource` + `LocaleResolver` + `Formatter`
```yaml
spring:
  messages:
    basename: i18n/messages
    encoding: UTF-8
    cache-duration: 3600s  # 生产缓存 1 小时，开发可设 0
    fallback-to-system-locale: false
```
```java
@Configuration
public class I18nConfig {
    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
        resolver.setDefaultLocale(Locale.SIMPLIFIED_CHINESE);
        return resolver;
    }

    @Bean
    public FormattingConversionService conversionService() {
        DefaultFormattingConversionService service = new DefaultFormattingConversionService();
        service.addFormatterForFieldAnnotation(new DateTimeFormatAnnotationFormatterFactory());
        service.addFormatterForFieldAnnotation(new NumberFormatAnnotationFormatterFactory());
        return service;
    }
}
```
**字段级格式化**：`@DateTimeFormat(pattern = "yyyy-MM-dd")`、`@NumberFormat(pattern = "#,##0.00")`，配合 `FormattingConversionService` 自动在绑定/渲染时生效。前端用 `Accept-Language` 头，后端 `LocaleContextHolder.getLocale()` 取当前语言。

---

## 六、最佳实践总表：落地时逐项核对

| 类别 | 条目 | 必做/建议 | 备注 |
|------|------|-----------|------|
| **基线** | JDK 17/21 LTS、Spring Boot 3.2+、Jakarta EE 9+、Tomcat 10.1+ | 必做 | 统一基线，避免依赖地狱 |
| **基线** | 依赖版本由 Spring Boot BOM 管控，`dependencyManagement` 只覆盖必改项 | 必做 | 别全局 `exclusion` 再手动加版本 |
| **启动** | 生产关闭 `spring.devtools`、`spring.main.lazy-initialization=false` | 必做 | 懒加载把启动错误推到第一次请求 |
| **启动** | 开启 `spring.main.banner-mode=off`、关闭不必要的 Actuator 端点 | 建议 | 减少攻击面、启动日志干净 |
| **配置** | 线上只用环境变量覆盖，`application-prod.yml` 不进镜像 | 必做 | 遵循 12-factor，配置与代码分离 |
| **配置** | `@ConfigurationProperties` 绑定 + JSR-380 校验，替代散落 `@Value` | 必做 | 类型安全、IDE 提示、可整体测试 |
| **事务** | 只在 Service 层加 `@Transactional`，Controller/Repository 不加 | 必做 | 事务边界清晰，避免嵌套传播混淆 |
| **事务** | `rollbackFor = Exception.class` 显式声明，别靠默认只回滚 RuntimeException | 建议 | 受检异常也要回滚才符合直觉 |
| **事务** | 只读事务 `@Transactional(readOnly = true)` 标明，数据库可优化 | 建议 | MySQL 8.0+ 只读事务可走从库 |
| **并发** | 虚拟线程 `spring.threads.virtual.enabled=true`（JDK 21+） | 建议 | IO 密集型显著提升吞吐，CPU 密集型无效 |
| **并发** | Pinning 检测 `-Djdk.tracePinnedThreads=short` 采样上线前跑一周 | 必做 | 找出 `synchronized`/`native` 热点并替换 |
| **并发** | 结构化并发 `StructuredTaskScopeSupport` 替代手写 `CompletableFuture.allOf` | 建议 | 取消传播、异常聚合有运行时保证 |
| **缓存** | 生产必须配 `CacheErrorHandler` 忽略 Redis 抖动 | 必做 | 缓存不可用不应炸业务 |
| **缓存** | 多级缓存（Caffeine + Redis）+ Redis Pub/Sub 失效广播 | 建议 | 热数据本地命中，一致性有保障 |
| **缓存** | 同类内部调用不用 `@Cacheable`，改编程式 `Cache.get(key, supplier)` | 必做 | AOP 代理不拦截 `this.xxx()` |
| **调度** | 单机任务 `@Scheduled`，集群任务 Quartz JDBC JobStore | 必做 | 别用分布式锁包 `@Scheduled` |
| **调度** | Quartz Misfire 策略显式配 `FIRE_ONCE_NOW` + 监控告警 | 必做 | 避免错过核心批处理 |
| **事件** | 事务后通知用 `@TransactionalEventListener(AFTER_COMMIT)` | 必做 | 发消息、写审计、触发下游 |
| **事件** | 耗时异步用 `@Async` + 专用虚拟线程池，别用公共池 | 必做 | 隔离故障域，避免饥饿 |
| **WebSocket** | 心跳双向配、SockJS 降级、握手认证、负载均衡 sticky session | 必做 | 无心跳=连接静默断、无认证=越权 |
| **Batch** | Chunk size 100-500、Skip/Retry 策略显式、JobParameters 幂等键 | 必做 | 重启性、容错性、可观测性 |
| **Integration** | 错误流 `errorChannel` 统一处理、死信队列、重试指数退避 | 必做 | 别让异常吞掉消息 |
| **GraphQL** | Schema-first、DataLoader/@BatchMapping 解决 N+1、深度/复杂度限制 | 必做 | 防止恶意查询拖垮服务 |
| **原生镜像** | 仅 Serverless/CLI/微服务用，自定义反射/代理/序列化全注册 hint | 按需 | 构建慢、调试难、动态受限 |
| **测试** | 单元测试 `@SpringBootTest` 切片（`@WebMvcTest`/`@DataJpaTest`），集成测试 Testcontainers 串行 | 必做 | 切片快、集成真、串行避免端口冲突 |
| **可观测** | Actuator `health`/`metrics`/`prometheus`、`Micrometer` + `Grafana`、`OpenTelemetry` 链路 | 必做 | 三支柱：指标、日志、链路 |
| **安全** | Spring Security 6.x、OAuth2 Resource Server、CSRF 关闭（Stateless）、Content Security Policy | 必做 | 按零信任：每请求认证、每响应加头 |
| **升级** | 小版本升级只改 `spring-boot.version`，大版本跑官方迁移指南 + OpenRewrite | 必做 | 别跳版本，逐个大版本过 |

---

## 七、版本升级指南：从 2.7 → 3.0 → 3.2 → 3.3 的关键卡点

| 版本跨度 | 核心变更 | 必须动作 | 兼容包/工具 |
|----------|----------|----------|-------------|
| **2.7 → 3.0** | JDK 17+、Jakarta EE 9+、Servlet 5.0、Tomcat 10.1、移除 `spring.factories` 自动配置、Hibernate 6、Micrometer 1.10 | 1. 全量 `javax` → `jakarta`<br>2. 依赖坐标对齐<br>3. `AutoConfiguration.imports` 替换 `spring.factories`<br>4. 第三方库升级 | OpenRewrite `JavaEE9Migration`、`SpringBoot3Migration` |
| **3.0 → 3.1** | AOT 编译稳定、GraalVM 原生镜像 GA、Observability `Observation` API、ProblemDetail RFC 7807、Virtual Threads 预览 | 1. 可选开启 `spring.aot.enabled`<br>2. 错误响应改 `ProblemDetail`<br>3. Micrometer `ObservationRegistry` 替代 `MeterFilter` | `spring-boot:build-image` 原生镜像 |
| **3.1 → 3.2** | 虚拟线程 GA（`spring.threads.virtual.enabled`）、StructuredTaskScope 预览、RSocket 实验性、SSL Bundle、Docker Compose 支持 | 1. JDK 21+ 开启虚拟线程<br>2. Pinning 检测<br>3. `@NativeImageTest` 集成测试 | `-Djdk.tracePinnedThreads=short` |
| **3.2 → 3.3** | StructuredTaskScope 稳定、Spring AI 0.8+、Pulsar 支持、Flyway/Liquibase 自动配置增强、GraalVM 23+ | 1. 结构化并发转正用法<br>2. 依赖升级到最新兼容版 | 官方 Release Notes + `SpringBoot3.3Migration` |

**升级节奏建议**：
1. **先锁依赖版本**：`dependency-management-plugin` 或 `versions-maven-plugin` 锁定全量传递依赖。
2. **跑单测 + 切片测试**：`mvn test -Dtest='!*IntegrationTest'` 必须全绿。
3. **跑集成测试**：Testcontainers 串行，数据库迁移脚本（Flyway/Liquibase）先跑通。
4. **灰度发布**：Canary 1% → 10% → 50% → 100%，监控错误率、延迟、JVM 指标。
5. **回滚预案**：镜像保留上一版本、数据库迁移脚本可回滚（Flyway `undo`、Liquibase `rollback`）、配置回滚改环境变量即可。

---

## 八、如果继续往下读

- `ApplicationEventMulticaster`：`org.springframework.context.event`，看同步/异步广播的实现与 `TaskExecutor` 注入点。
- `CacheInterceptor`：`org.springframework.cache.interceptor`，看 `@Cacheable`/`@CachePut`/`@CacheEvict` 的切面织入与 `CacheOperation` 解析。
- `TaskScheduler` / `ThreadPoolTaskScheduler`：`org.springframework.scheduling`，看 `@Scheduled` 触发与 CronTrigger 解析。
- `WebSocketMessageBrokerConfigurer`：`org.springframework.web.socket.config.annotation`，看 STOMP 消息路由、心跳、拦截器链。
- `JobBuilder` / `StepBuilder` / `Chunk`：`org.springframework.batch.core`，看 Chunk 事务边界、Reader/Processor/Writer 契约、重启性状态机。
- `IntegrationFlow` / `MessageChannel` / `ErrorMessage`：`org.springframework.integration.dsl`，看流式定义、错误通道、重试策略。
- `DataLoaderRegistry` / `BatchMapping`：`org.springframework.graphql.data`，看 DataLoader 批量加载与 N+1 消除机制。
- `SpringAotProcessor` / `GraalVMNativeConfiguration`：回顾第 12 篇，原生镜像 hint 收集与 AOT 代码生成全链路。

---

_Spring 系列 13｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_