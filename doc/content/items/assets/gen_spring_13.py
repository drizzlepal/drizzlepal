import sys
from pathlib import Path

sys.path.insert(0, "/home/songyu/.hermes/cache/scratch")
import diagram as D  # noqa: E402

# 图1：Spring 事件、异步、任务调度的执行模型对比
async_scheduling = D.build_svg(
    "事件驱动、异步执行、任务调度：三套并发模型的分工与边界",
    [
        ("事件驱动", [
            D.Node("application-event", "ApplicationEvent / ApplicationListener", sub="同步广播、同进程、有序 @Order", tone="accent"),
            D.Node("transactional-event", "@TransactionalEventListener", sub="绑定事务阶段：AFTER_COMMIT/ROLLBACK/COMPLETION"),
            D.Node("reactor-bus", "Reactor Processor (Sinks/Flux)", sub="响应式事件总线、背压、跨线程"),
        ]),
        ("异步执行", [
            D.Node("async-annotation", "@Async + TaskExecutor", sub="方法级异步、Future/CompletableFuture 返回", tone="accent"),
            D.Node("executor-types", "线程池分类", sub="IO 密集型（虚拟线程）/ CPU 密集型（固定池）"),
            D.Node("completable", "CompletableFuture 组合", sub="thenCompose / allOf / exceptionally 链式编排"),
        ]),
        ("任务调度", [
            D.Node("scheduled", "@Scheduled + TaskScheduler", sub="cron / fixedRate / fixedDelay、单机定时"),
            D.Node("quartz", "Quartz / Spring Batch JobScheduler", sub="分布式调度、持久化、集群、Misfire 策略"),
            D.Node("cron-expr", "Cron 表达式", sub="秒 分 时 日 月 周 [年]、@EnableScheduling 开启"),
        ]),
    ],
    [
        {"from": "application-event", "to": "transactional-event"},
        {"from": "application-event", "to": "reactor-bus", "style": "elbow"},
        {"from": "async-annotation", "to": "executor-types"},
        {"from": "async-annotation", "to": "completable"},
        {"from": "scheduled", "to": "quartz", "dashed": True},
        {"from": "scheduled", "to": "cron-expr"},
    ],
    subtitle="事件用于解耦领域动作，异步用于剥离耗时操作，调度用于周期性业务；三者可组合但别混淆",
    notes=[
        "ApplicationEvent 默认同步发布，@Async 可异步化但失去事务绑定；@TransactionalEventListener 保留事务语义",
        "虚拟线程下 @Async 可直接用 ThreadPoolTaskExecutor(virtual=true)，无需大池",
        "分布式定时任务选 Quartz 或 Spring Batch，别用 @Scheduled 做集群协调",
    ],
)

# 图2：缓存抽象、验证、WebSocket/RSocket 的请求处理链路
cache_ws_validation = D.build_svg(
    "缓存抽象、Bean Validation、WebSocket/RSocket：横切能力的接入点",
    [
        ("缓存抽象", [
            D.Node("cache-annotations", "@Cacheable / @CachePut / @CacheEvict", sub="SpEL 键生成、条件缓存、unless 表达式", tone="accent"),
            D.Node("cache-manager", "CacheManager 多实现", sub="Caffeine（本地）、Redis（分布式）、Composite（多级）"),
            D.Node("cache-resolution", "缓存解析器", sub="KeyGenerator、CacheResolver、CacheErrorHandler"),
        ]),
        ("Bean Validation", [
            D.Node("jsr380", "JSR 380 (jakarta.validation)", sub="@Valid / @Validated、分组校验、方法级校验"),
            D.Node("hibernate-validator", "Hibernate Validator 8+", sub="ConstraintValidator、自定义注解、ClockProvider 时间校验"),
            D.Node("method-validation", "MethodValidationPostProcessor", sub="AOP 织入构造器/方法参数/返回值校验"),
        ]),
        ("WebSocket / RSocket", [
            D.Node("websocket", "Spring WebSocket + STOMP", sub="@MessageMapping、SimpMessagingTemplate、SockJS 降级"),
            D.Node("rsocket", "RSocket (spring-messaging)", sub="Request-Response / Fire-and-Forget / Stream / Channel"),
            D.Node("metadata", "元数据传递", sub="RSocket MIME 类型、认证信息在 SETUP/MetadataPush 中"),
        ]),
    ],
    [
        {"from": "cache-annotations", "to": "cache-manager"},
        {"from": "cache-annotations", "to": "cache-resolution"},
        {"from": "jsr380", "to": "hibernate-validator"},
        {"from": "jsr380", "to": "method-validation"},
        {"from": "websocket", "to": "rsocket", "dashed": True},
        {"from": "websocket", "to": "metadata", "style": "elbow"},
    ],
    subtitle="缓存、校验、实时通信是三类横切能力：声明式注解 + 基础设施适配器 + 扩展点 SPI",
    notes=[
        "CacheManager 需显式配置，否则回退 ConcurrentMapCache（仅测试用）",
        "方法级校验需 @Validated 在类上 + MethodValidationPostProcessor Bean",
        "RSocket 在 Spring Boot 3.2+ 仍实验性，生产慎用；WebSocket + STOMP 成熟但需处理心跳、重连",
    ],
)

# 图3：Spring Batch / Integration / GraphQL / Shell / 国际化 的模块全景
batch_integration_graphql = D.build_svg(
    "批处理、集成、GraphQL、Shell、I18N：企业级扩展模块全景",
    [
        ("Spring Batch", [
            D.Node("batch-job", "Job / Step / Chunk", sub="Reader→Processor→Writer、Chunk 事务边界、重启性", tone="accent"),
            D.Node("batch-repo", "JobRepository", sub="元数据持久化（JDBC/JPA）、JobInstance/Execution 状态机"),
            D.Node("batch-scaling", "分区 / 远程分块 / 多线程 Step", sub="PartitionHandler、TaskExecutorPartitionHandler"),
        ]),
        ("Spring Integration", [
            D.Node("integration-flow", "IntegrationFlow DSL", sub="Channel、Endpoint、Transformer、Router、Aggregator"),
            D.Node("adapters", "适配器生态", sub="File/FTP/JMS/AMQP/HTTP/Mail/Redis/MongoDB 入站/出站"),
            D.Node("error-handling", "错误通道", sub="ErrorMessage、global errorChannel、重试/死信队列"),
        ]),
        ("Spring for GraphQL", [
            D.Node("graphql-schema", "Schema-first (SDL)", sub="schema.graphqls、DataFetcher、@SchemaMapping、@BatchMapping"),
            D.Node("graphql-runtime", "RuntimeWiring + GraphQlSource", sub="DataLoader 批量加载、订阅、指令、异常处理"),
            D.Node("graphql-transport", "HTTP / WebSocket / RSocket", sub="GraphQLController、WebSocket 订阅、多协议共存"),
        ]),
        ("Spring Shell / I18N", [
            D.Node("shell", "Spring Shell 3.x", sub="@ShellComponent、@ShellMethod、动态完成器、交互式 CLI"),
            D.Node("i18n", "MessageSource / LocaleResolver", sub="ReloadableResourceBundleMessageSource、AcceptHeaderLocaleResolver"),
            D.Node("formatting", "Formatter / ConversionService", sub="字段级格式化、@DateTimeFormat、@NumberFormat"),
        ]),
    ],
    [
        {"from": "batch-job", "to": "batch-repo"},
        {"from": "batch-job", "to": "batch-scaling"},
        {"from": "integration-flow", "to": "adapters"},
        {"from": "integration-flow", "to": "error-handling"},
        {"from": "graphql-schema", "to": "graphql-runtime"},
        {"from": "graphql-schema", "to": "graphql-transport"},
        {"from": "shell", "to": "i18n", "dashed": True},
        {"from": "shell", "to": "formatting", "dashed": True},
    ],
    subtitle="Batch 做批量数据处理，Integration 做系统集成管道，GraphQL 做灵活查询，Shell 做运维入口，I18N 做多语言",
    notes=[
        "Spring Batch 5.x 基线 JDK 17+、Jakarta EE 9+，Chunk 大小直接影响事务与内存",
        "Integration 的 Channel 分 PublishSubscribeChannel / QueueChannel / FluxChannel（响应式）",
        "GraphQL 的 @BatchMapping 解决 N+1，配合 DataLoader 在单请求内合并同类加载",
        "Spring Shell 3.x 迁移到 jakarta 命名空间，依赖 JLine 3，适合做运维/管理 CLI",
    ],
)

OUT = Path("doc/content/items/assets")
for slug, svg in (
    ("spring-13-async-scheduling", async_scheduling),
    ("spring-13-cache-ws-validation", cache_ws_validation),
    ("spring-13-batch-integration-graphql", batch_integration_graphql),
):
    path = OUT / f"{slug}.svg"
    path.write_text(svg, encoding="utf-8")
    print(path, len(svg))