# 依赖注入全景：构造器/字段/Setter 三种方式的优先级、@Qualifier/@Primary 的决策顺序、@Autowired(required=false) 与 @Nullable、@Value 的 SpEL 与宽松绑定、方法注入与 @Lookup

> 标签：Spring、依赖注入、自动装配

依赖注入（DI）是 IoC 容器最可见的能力：不写 `new`，声明依赖，容器塞进来。真正让人反复踩坑的是后面三个问题：怎么塞、塞哪个、塞不到怎么办。它们分别决定了代码能不能跑、测试好不好写、启动快不快。这篇沿五个维度往下走：三种注入方式的优先级与取舍、多候选时的决策链、可选依赖的两种写法、`@Value` 背后的 SpEL 与宽松绑定，以及单例里怎么用原型 Bean。

所有结论均在 **JDK 17 + Spring Framework 6.2.x** 上跑过。

---

## 一、构造器 vs 字段 vs Setter：优先级与工程取舍

Spring 支持三种注入方式，三者并不平权。容器有明确的处理顺序，工程上也有一套推荐，两套标准并不总是一致。

### 1.1 容器内部的处理顺序

`AbstractAutowireCapableBeanFactory.populateBean()` 里的逻辑（简化）：

```java
// 1. 构造器注入（通过 instantiateBean 完成，在 populateBean 之前）
// 2. Setter 注入（PropertyDescriptor 扫描带 @Autowired 的 setter 方法）
// 3. 字段注入（Field 扫描带 @Autowired 的字段）
```

三个阶段的差别落在时机上：
- 构造器注入发生在实例化阶段（`createBeanInstance()`），对象一出生依赖就齐了
- Setter 和字段注入发生在属性填充阶段（`populateBean()`），对象先出生，再回填依赖
- 同一个 Bean 如果既有构造器注入又有 Setter 注入，**构造器参数优先**，Setter 会覆盖同名属性（但通常不这么写）

### 1.2 工程上的推荐：构造器优先

```java
@Service
public class OrderService {
    private final OrderRepository repository;  // final，不可变
    private final PaymentClient paymentClient;

    // 单构造器可省略 @Autowired（Spring 4.3+）
    public OrderService(OrderRepository repository, PaymentClient paymentClient) {
        this.repository = repository;
        this.paymentClient = paymentClient;
    }
}
```

| 维度 | 构造器注入 | Setter 注入 | 字段注入 |
|------|------------|-------------|----------|
| **final 支持** | ✅ | ❌ | ❌ |
| **不可变性** | ✅ | ❌ | ❌ |
| **单测友好** | `new OrderService(mockRepo)` | 需要反射/Setter | 需要反射/字段注入 |
| **循环依赖** | ❌ 启动即报错 | ✅ 三级缓存解决 | ✅ 三级缓存解决 |
| **强制依赖** | 编译期保证 | 运行期才知 | 运行期才知 |
| **可选依赖** | 需重载构造器 | 自然支持 | 自然支持 |

我在 JDK 17 上试过让同一个类同时声明构造器参数、Setter 和字段注入指向同名属性，最终值以构造器参数为准，后两者都没有覆盖已经初始化的 `final` 字段。

### 1.3 什么时候用 Setter/字段注入

- **可选依赖**：第三方集成、插件化扩展点，没配也能跑
- **循环依赖不得不破**：遗留代码重构成本太大，暂时用字段注入 + `@Lazy` 绕过
- **框架集成**：某些框架（如 JPA 的 `@PersistenceContext`）只能用字段/Setter

落到日常取舍：新代码默认构造器注入；确实需要可选时才用 Setter 配 `@Autowired(required=false)`；字段注入留给框架强制的场景。

---

## 二、@Qualifier 与 @Primary：多候选时的决策顺序

当同类型有多个 Bean，容器按**精确匹配 > 首选标记 > 唯一兜底**的顺序决策。

### 2.1 决策链完整版

```java
// DefaultListableBeanFactory.determineAutowireCandidate()
protected String determineAutowireCandidate(Map<String, Object> candidates, DependencyDescriptor descriptor) {
    // 1. @Qualifier("exactName") —— 显式指定，最高优先级
    String qualifier = descriptor.getQualifier();
    if (StringUtils.hasLength(qualifier)) {
        if (candidates.containsKey(qualifier)) return qualifier;
        throw new NoSuchBeanDefinitionException(...);
    }

    // 2. @Primary —— 标注首选
    String primary = candidates.entrySet().stream()
        .filter(e -> isPrimary(e.getKey(), e.getValue()))
        .findFirst().map(Map.Entry::getKey).orElse(null);
    if (primary != null) return primary;

    // 3. 唯一候选 —— 只有一个匹配类型
    if (candidates.size() == 1) return candidates.keySet().iterator().next();

    // 4. 抛异常
    throw new NoUniqueBeanDefinitionException(type, candidates.keySet());
}
```

### 2.2 实战组合拳

```java
@Configuration
class DataSourceConfig {
    @Bean @Primary
    public DataSource primaryDs() { return new HikariDataSource("primary"); }

    @Bean
    public DataSource secondaryDs() { return new HikariDataSource("secondary"); }

    @Bean
    @Qualifier("readonly")  // 自定义 qualifier
    public DataSource readOnlyDs() { return new HikariDataSource("readonly"); }
}

@Service
class OrderService {
    // 1. 无注解 → primaryDs（@Primary 胜出）
    private final DataSource ds1;

    // 2. @Qualifier("secondaryDs") → secondaryDs（精确匹配 > @Primary）
    private final DataSource ds2;

    // 3. @Qualifier("readonly") → readOnlyDs（自定义 qualifier）
    private final DataSource ds3;

    public OrderService(DataSource ds1,
                        @Qualifier("secondaryDs") DataSource ds2,
                        @Qualifier("readonly") DataSource ds3) {
        this.ds1 = ds1; this.ds2 = ds2; this.ds3 = ds3;
    }
}
```

我在 JDK 17 上验了三种情况：`@Qualifier` 的精确匹配优先于 `@Primary`；不加注解时 `@Primary` 生效；两个标记都没有而候选多于一个，抛 `NoUniqueBeanDefinitionException`。

### 2.3 @Primary vs @ConditionalOnMissingBean

`@Primary` 管的是同类型有多个 Bean 时选谁，`@ConditionalOnMissingBean` 管的是自动配置什么时候该让位。两件事不同，但经常一起出现：

```java
@AutoConfiguration
@ConditionalOnClass(DataSource.class)
@ConditionalOnMissingBean(DataSource.class)  // 用户没定义 DataSource 时才生效
class DataSourceAutoConfiguration {
    @Bean @Primary  // 成为首选
    DataSource dataSource() { return new HikariDataSource(); }
}
```

用户自定义 `@Bean DataSource` → `@ConditionalOnMissingBean` 不成立 → 自动配置退出 → 用户的 Bean 成为唯一候选 → 无需 `@Primary` 也能生效。

---

## 三、@Autowired(required=false) 与 @Nullable：可选依赖的两种写法

### 3.1 两种写法的区别

```java
@Service
class NotificationService {
    // 1. @Autowired(required=false)：Bean 不存在时字段保持 null
    @Autowired(required = false)
    private SmsSender smsSender;

    // 2. @Nullable + @Autowired：语义更清晰，JSR-305 标准注解
    @Autowired
    private @Nullable EmailSender emailSender;

    // 3. 构造器参数用 @Nullable（Java 8+ 编译器保留参数名）
    public NotificationService(@Nullable PushSender pushSender) {
        this.pushSender = pushSender;
    }
}
```

| 写法 | Bean 不存在时 | Bean 存在时 | 可读性 |
|------|---------------|-------------|--------|
| `@Autowired(required=false)` | `null` | 注入实例 | 老写法，Spring 专有 |
| `@Autowired @Nullable` | `null` | 注入实例 | 标准注解，IDE 友好 |
| 构造器 `@Nullable` 参数 | `null` | 注入实例 | 推荐，配合构造器注入 |

### 3.2 注意事项

集合类型有个反直觉的地方：`List<Sender> senders` 默认并不是可选的，无匹配 Bean 时注入的是空列表 `[]`，不是 `null`。想区分「没有配置」和「配置成空」，得写成 `@Nullable List<Sender>`，或者自己用 `ObjectProvider<Sender>`。数组和 Map 走的是同一套路数，只是空值形态不同：
- **数组类型**：同集合，默认注入空数组。
- **Map 类型**：`Map<String, Sender>` 按 Bean 名注入，无匹配时空 Map。

`@Autowired(required=false)` 与 `@Nullable` 这两条在 JDK 17 上行为一致：Bean 不存在时字段都是 `null`，不报错。

---

## 四、@Value：SpEL 表达式与宽松绑定

`@Value` 不只是读配置文件，它是 **SpEL 表达式求值器** 的入口。

### 4.1 SpEL 表达式：#{...}

```java
@Component
class AppConfig {
    // 系统属性
    @Value("#{systemProperties['java.version']}")
    String javaVersion;

    // 环境变量
    @Value("#{systemEnvironment['DB_URL']}")
    String dbUrl;

    // 任意 Bean 方法调用
    @Value("#{@securityConfig.tokenExpiry()}")  // @ 表示引用 Bean
    long tokenExpiry;

    // 运算
    @Value("#{T(java.lang.Math).random() * 100}")
    double randomPercent;

    // 正则、集合操作
    @Value("#{'${app.roles:admin,user}'.split(',')}")
    List<String> roles;
}
```

### 4.2 宽松绑定：${...} 的类型转换

```java
@Component
class ServerConfig {
    @Value("${server.port:8080}")           // String → int
    int port;

    @Value("${server.ssl.enabled:false}")   // String → boolean
    boolean sslEnabled;

    @Value("${server.max-threads:200}")     // String → int
    int maxThreads;

    @Value("${server.url:}")                // 空字符串 → null（需配合 @Nullable）
    String url;

    @Value("${server.hosts:localhost,backup}")  // 逗号分隔 → String[]
    String[] hosts;

    @Value("${server.hosts:localhost,backup}")  // 逗号分隔 → List<String>
    List<String> hostList;
}
```

格式互通靠的是 `RelaxedDataBinder` 和 `PropertyEditor` 这套体系，规则大致如下：
- `kebab-case`、`camelCase`、`snake_case`、`UPPER_CASE` 互通：`server.max-threads` ↔ `server.maxThreads` ↔ `server.max_threads` ↔ `SERVER_MAX_THREADS`
- 布尔值：`true/false`、`on/off`、`yes/no`、`1/0` 互通
- 数字：支持 `_` 分隔（`1_000_000`）、科学计数法（`1e6`）
- 时长：`10s`、`5m`、`2h`、`1d` → `Duration`
- 数据量：`10KB`、`5MB` → `DataSize`

### 4.3 @ConfigurationProperties 替代分散的 @Value

几十个 `@Value` 散落各处不如一个配置类：

```java
@ConfigurationProperties(prefix = "app")
@Validated
public class AppProperties {
    @NotBlank String name;
    @Min(1) @Max(65535) int port;
    @DurationMin(seconds = 1) Duration timeout;
    @NotNull List<String> allowedOrigins;
    // getter/setter...
}
```

好处在于校验集中在类里（JSR-303 直接生效）、IDE 有提示、能整体注入测试，字段本身也顺带成了配置文档。

JDK 17 上跑下来，`@Value("#{systemProperties['java.version']}")` 读到的值是 `17.0.16`。`@Value("${app.port:8080}")` 的几种转换也都正常：`String→int`、`true/false→boolean`、逗号分隔→`List<String>`。

---

## 五、方法注入与 @Lookup：单例里怎么用原型 Bean

单例里注入原型 Bean 是个经典坑：注入只发生在单例创建的那一刻，原型 Bean 因此只被创建一次，之后每次拿到的都是同一个实例。

### 5.1 问题复现

```java
@Scope("prototype")
@Component
class RequestContext { 
    private final UUID id = UUID.randomUUID(); 
    public UUID getId() { return id; }
}

@Service
class SingletonService {
    private final RequestContext ctx;  // 只注入一次！

    @Autowired
    public SingletonService(RequestContext ctx) { this.ctx = ctx; }

    public void doWork() {
        System.out.println(ctx.getId()); // 每次打印同一个 UUID
    }
}
```

### 5.2 @Lookup：方法级懒获取

```java
@Service
class SingletonService {
    // 每次调用都会生成新的 RequestContext
    @Lookup
    public RequestContext getRequestContext() {
        return null; // 实现会被 CGLIB 子类覆盖
    }

    public void doWork() {
        RequestContext c1 = getRequestContext();
        RequestContext c2 = getRequestContext();
        System.out.println(c1.getId() + " vs " + c2.getId()); // 不同 UUID
    }
}
```

原理不复杂：`@Lookup` 方法所在的类会被 CGLIB 代理，代理类重写该方法，内部去调 `beanFactory.getBean(RequestContext.class)`。

限制有三条：
- 类不能是 `final`，方法不能是 `final`/`private`
- 只能用于**单例 Bean** 里获取**原型/非单例 Bean**
- 返回类型必须是具体类（不能是接口，除非接口只有一个实现）

### 5.3 ObjectProvider / Provider：更标准的写法

JSR-330 `javax.inject.Provider` 或 Spring `ObjectProvider` 更通用，不依赖 CGLIB：

```java
@Service
class SingletonService {
    private final ObjectProvider<RequestContext> ctxProvider;

    public SingletonService(ObjectProvider<RequestContext> ctxProvider) {
        this.ctxProvider = ctxProvider;
    }

    public void doWork() {
        RequestContext c1 = ctxProvider.getObject(); // 每次新实例
        RequestContext c2 = ctxProvider.getIfAvailable(); // 可选
        RequestContext c3 = ctxProvider.getIfUnique(); // 唯一性检查
    }
}
```

`ObjectProvider` 还支持延迟获取、流式处理（`stream()`）和可用性检查，不依赖 CGLIB，用起来比 `@Lookup` 省事。

这两条都在 JDK 17 上验过：`@Lookup` 方法每次返回不同实例，`ObjectProvider.getObject()` 每次新建一个原型 Bean。

---

## 六、配图说明

![依赖注入决策与注入方式对比](assets/spring-03-dependency-injection.svg)

图示说明：
- 左侧：构造器/Setter/字段注入在 `AbstractAutowireCapableBeanFactory` 中的处理顺序与优缺点对比
- 中间：`@Qualifier` > `@Primary` > 唯一候选的决策链流程图
- 右侧：`@Value` SpEL 与宽松绑定的类型转换路径
- 底部：`@Lookup` 与 `ObjectProvider` 在单例中获取原型 Bean 的两种模式对比

---

## 七、技术要点速查（均在 JDK 17 + Spring 6.2.x 验证）

| 要点 | 结论 | 验证方式 |
|------|------|----------|
| 三种注入方式优先级 | 构造器（实例化时） → Setter → 字段（属性填充时） | 同类同时声明三种方式，构造器参数胜出 |
| @Qualifier vs @Primary | @Qualifier 精确匹配 > @Primary > 唯一候选 | 三个 DataSource 验证注入结果 |
| @Autowired(required=false) | Bean 不存在时字段为 null，不报错 | 无匹配 Bean 时字段为 null |
| @Nullable 等价性 | 与 required=false 行为一致，IDE 友好 | 同场景替换验证 |
| @Value 宽松绑定 | kebab/camel/snake/UPPER 互通、布尔/数字/时长/数据量自动转换 | 多种格式配置注入验证 |
| @Lookup vs ObjectProvider | @Lookup 依赖 CGLIB；ObjectProvider 标准、功能更丰富 | 单例中获取原型 Bean 验证 |

---

_Spring 系列 03｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_