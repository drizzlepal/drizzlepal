# Spring 与 Spring Boot：地基、装修方案，以及装修方案盖住了什么

> 标签：Spring、Spring Boot、自动配置、Bean 生命周期

入行 Java 后端的人几乎都从 Spring Boot 起步，于是很容易把它当成"Spring 的升级版"。这个误解本身不致命，但它会在两个时刻咬人：一是启动失败却看不出是哪一层的问题，二是照抄网上的配置把自动配置整段关掉了，还以为是"框架有 bug"。

这篇想讲清三件事：Spring 到底解决了什么、Boot 在此之上加了什么、以及那些"魔法"背后的四个扩展点。最后给一张逐项对照表和几个高频坑。

## 一、Spring 解决的不是"写代码方便"

2000 年代初的企业 Java 基本等于 EJB：一个业务类要实现一堆接口、写一堆部署描述符，测试必须跑在容器里。Rod Johnson 在 2002 年的书里提了一个当时很"冒犯"的想法——业务类应该是普通 Java 对象，容器负责组装。

这个主张落地成 Spring 1.0，核心就两条：

- **IoC（控制反转）**：对象的创建与依赖关系由容器决定，业务代码不再 `new`。
- **AOP（面向切面）**：事务、日志、鉴权这类横跨多个方法的逻辑，从业务代码里抽出去，运行时织入。

```java
@Service
public class OrderService {
    private final OrderRepository repository;

    // 构造器注入：依赖在创建时由容器传入，字段可以是 final
    public OrderService(OrderRepository repository) {
        this.repository = repository;
    }
}
```

**为什么优先构造器注入**，不是风格偏好：字段注入拿不到 `final`，对象可能处于"半初始化"状态；构造器注入让依赖在编译期就固定下来，单元测试直接 `new OrderService(mockRepo)`，不需要启动容器；循环依赖也会在启动时就暴露，而不是等到某个请求进来才炸。

AOP 的实现是动态代理——有接口可用 JDK Proxy，没有就用 CGLIB，Spring Boot 默认倾向 CGLIB。`@Transactional` 就是这么来的：容器给你的 Bean 套了个代理，调用进来时先开事务。

这也直接解释了那个经典坑：**同类内部方法互相调用，`@Transactional` 不生效**。因为 `this.method()` 走的是原始对象，压根没经过代理。

## 二、Bean 生命周期：所有扩展点的挂载位置

看懂这张图，Spring 的大部分行为都能解释：`BeanPostProcessor` 在初始化前后各插一刀，**AOP 代理就是在"初始化后"这一步生成的**——这也是为什么在 `@PostConstruct` 里拿不到代理对象。

```text
实例化（构造器）
  → 属性填充（依赖注入 / @Autowired）
  → Aware 回调（BeanNameAware、ApplicationContextAware…）
  → BeanPostProcessor.postProcessBeforeInitialization
  → 初始化（@PostConstruct → InitializingBean.afterPropertiesSet → init-method）
  → BeanPostProcessor.postProcessAfterInitialization   ← AOP 代理在这里生成
  → 使用
  → 销毁（@PreDestroy → DisposableBean → destroy-method）
```

两类扩展点分工明确：`BeanFactoryPostProcessor` 操作的是**BeanDefinition**（还没实例化），`BeanPostProcessor` 操作的是**实例**。`@Autowired`、`@Value`、`@Async`、`@Transactional` 全都是靠 `BeanPostProcessor` 实现的。

![Bean 生命周期与两类后置处理器的插入点](assets/spring-01-bean-lifecycle.svg)

## 三、没有 Boot 的那些年

Spring 本身没问题，问题在**配置成本**。搭一个带数据源和事务的 JSON 服务，要手写：

```text
web.xml（或 WebApplicationInitializer）注册 DispatcherServlet
+ @EnableWebMvc 与视图/消息转换器配置
+ DataSource、TransactionManager、SqlSessionFactory 的 Bean 定义
+ pom 里逐个声明 spring-webmvc / spring-jdbc / jackson / hikari / 驱动，自己保证版本兼容
+ 打成 WAR，部署到一台配置好的 Tomcat
```

这些配置对 90% 的项目是雷同的样板。Boot 2014 年做的事，就是把这 90% 的默认值预置好。

## 四、Boot 加的四件事

| 能力 | 实质 | 不是魔法的地方 |
| --- | --- | --- |
| Starter | 依赖聚合 + 自动配置入口 | 它本身是空 jar，只是 pom 里一串依赖 |
| 自动配置 | 按条件决定注册哪些 Bean | 用的还是 `@Conditional` + `@Import` |
| 内嵌服务器 | 容器变成库，`java -jar` 能跑 | Tomcat 还是那个 Tomcat，只是启动顺序反了 |
| Actuator / 外部化配置 | 健康检查、指标、多来源配置与优先级 | 本质是若干约定好的端点与 `PropertySource` |

![Spring Framework 与 Spring Boot 的层次与职责](assets/spring-01-layers.svg)

## 五、启动时到底发生了什么

一行 `SpringApplication.run(App.class, args)`，展开是：

1. 推断应用类型（SERVLET / REACTIVE / NONE），据此选 `ApplicationContext` 实现；
2. 加载 `ApplicationContextInitializer` 与 `ApplicationListener`；
3. 准备 `Environment`（命令行、系统属性、环境变量、配置文件……顺序见第八节）；
4. 创建上下文，调用 `refresh()`；
5. `refresh()` 里的关键几步：`invokeBeanFactoryPostProcessors`（解析 `@Configuration`、`@ComponentScan`、导入自动配置）→ `registerBeanPostProcessors` → `onRefresh()`（**内嵌服务器在这里创建并启动**）→ `finishBeanFactoryInitialization`（实例化所有非懒加载单例）→ `finishRefresh`（**端口到这里才真正开放**）；
6. 执行 `CommandLineRunner` / `ApplicationRunner`。

第 5 步的顺序解释了一个很常见的疑惑：**Tomcat 端口在 `onRefresh` 就已经在监听了，但业务 Bean 还没全部实例化完**。所以"端口通了"不等于"服务可用"，就绪探针必须真的发一次业务请求。

![两种启动顺序：WAR 里是 Tomcat → Spring，Boot 里是 Spring → Tomcat](assets/spring-01-startup.svg)

纯 Spring 的 WAR 部署，控制权在 Servlet 容器：Tomcat 启动 → SPI 找到 `SpringServletContainerInitializer` → 调你的 `WebApplicationInitializer` → 创建上下文 → 注册 `DispatcherServlet`。Boot 把这条链倒过来了：`SpringApplication` 自己创建 `ServletWebServerApplicationContext`，在 `onRefresh` 里用 `ServletWebServerFactory` 造一个 Tomcat，再把 `DispatcherServlet` 包成 `DispatcherServletRegistrationBean` 注册进去。

## 六、自动配置的四段链路

```text
@EnableAutoConfiguration
  → @Import(AutoConfigurationImportSelector.class)
  → 读取所有 jar 的 META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
  → AutoConfigurationImportFilter 依据 spring-autoconfigure-metadata.properties 预过滤（不加载类）
  → 条件评估（@ConditionalOnClass / OnBean / OnProperty / OnMissingBean）后注册
```

三个细节值得记住：

1. **`AutoConfigurationImportSelector` 是 `DeferredImportSelector`**：Spring 会先把用户自己的配置类全部解析完，才处理自动配置。这正是 `@ConditionalOnMissingBean` 能成立的前提——条件评估时，你已经声明的 BeanDefinition 都在。
2. **预过滤不是优化细节**：每个 jar 里有个构建期生成的 `spring-autoconfigure-metadata.properties`，记录了各自动配置类的 `@ConditionalOnClass` 条件。运行时据此**不加载类**就能淘汰一大批候选，这是 Boot 启动能压到几秒的原因之一。
3. **清单文件换过位置**：Boot 2.7 起是 `AutoConfiguration.imports`，Boot 3.0 起不再支持用 `spring.factories` 注册自动配置。老教程照抄会得到一个"自动配置不生效且没有任何报错"的诡异局面。

![自动配置从候选清单到条件评估的链路](assets/spring-01-autoconfig.svg)

## 七、一个具体的退让：`@EnableWebMvc` 为什么会关掉整个 MVC 自动配置

```java
@AutoConfiguration(after = DispatcherServletAutoConfiguration.class)
@ConditionalOnWebApplication(type = Type.SERVLET)
@ConditionalOnClass({ Servlet.class, DispatcherServlet.class, WebMvcConfigurer.class })
@ConditionalOnMissingBean(WebMvcConfigurationSupport.class)   // 关键
public class WebMvcAutoConfiguration { … }
```

`@EnableWebMvc` 会 `@Import(DelegatingWebMvcConfiguration.class)`，而它继承自 `WebMvcConfigurationSupport`。于是 `@ConditionalOnMissingBean(WebMvcConfigurationSupport.class)` 不成立，**整套 `WebMvcAutoConfiguration` 退出**——静态资源映射、Jackson 定制、`spring.mvc.*` 属性全部失效。

正确姿势：在 Boot 里只实现 `WebMvcConfigurer` 接口扩展 MVC，不要加 `@EnableWebMvc`。这类"条件退让"是 Boot 的设计核心，也是自动配置冲突的第一大来源。

## 八、配置优先级与打包

**优先级（Boot 2.4 起的 ConfigData 模型，由高到低）**：

```text
命令行参数
> Java 系统属性（-D）
> 操作系统环境变量
> jar 外部的 application.{properties,yml}（含 config/ 子目录）
> jar 内部的 application.{properties,yml}
> @PropertySource
> 默认属性（SpringApplication.setDefaultProperties）
```

线上用环境变量覆盖打包内配置，依赖的就是这个顺序。注意 2.4 改过一次 profile-specific 文件的加载规则，跨版本升级时"优先级反了"的体感多半来自这里。

**可执行 Jar 的结构**：

```text
app.jar
├── META-INF/MANIFEST.MF      # Main-Class=JarLauncher，Start-Class=你的主类
├── BOOT-INF/classes/         # 你的代码与资源
├── BOOT-INF/lib/             # 依赖 jar 嵌套在 jar 里
└── org/springframework/boot/loader/   # 启动器
```

标准 `URLClassLoader` 读不了"jar 里的 jar"，所以 `JarLauncher` 先构造专用类加载器读嵌套 jar，再反射调用 `Start-Class`。**推论**：不要在 Boot 里用 `File` 直接读 classpath 里的资源——它在 fat jar 里不是文件系统路径，只能走 `getResourceAsStream`。

## 九、逐项对照

| 对比项 | Spring Framework | Spring Boot |
| --- | --- | --- |
| 依赖管理 | 逐个声明、自行协调版本 | Starter 聚合 + BOM 统一版本 |
| 容器启动 | 手动创建上下文，或由 Servlet 容器触发 | `SpringApplication.run` 一行 |
| Bean 装配 | 显式：XML / `@Configuration` / `@ComponentScan` | 显式之上叠加自动配置 |
| Web 层 | 手写 `DispatcherServlet`、`@EnableWebMvc`、转换器 | `DispatcherServletAutoConfiguration` + `WebMvcAutoConfiguration` |
| Web 服务器 | 外部 Tomcat，WAR 部署 | 内嵌服务器，fat jar |
| 配置绑定 | `@Value`、`Environment` | `@ConfigurationProperties`（宽松命名、校验、IDE 提示） |
| 日志 | `spring-jcl` 桥接，自行配置实现 | `LoggingSystem` 抽象，默认 Logback，可运行时调级别 |
| 监控 | 无统一方案 | Actuator：`health`/`metrics`/`env`/`conditions`/`threaddump` |
| 测试 | `spring-test` + `@ContextConfiguration` | `@SpringBootTest` 与各类测试切片 |
| 能否独立使用 | 能 | 不能，依赖 Spring Framework |

一句话概括差异的落点：**Spring 把每个决定交给你，Boot 先替你做一套默认决定，你想改时再接管**。

## 十、六个高频坑

1. **循环依赖**：Spring 用三级缓存解决单例 setter/字段注入的循环，但 **Boot 2.6 起默认禁止**（`spring.main.allow-circular-references`）。出现循环依赖通常说明职责划分有问题，优先重构，别急着打开开关。
2. **`@Transactional` 失效**：自调用、方法非 `public`、异常被 catch 吞掉、抛受检异常却没配 `rollbackFor`、切到别的线程执行——五类原因占绝大多数。
3. **自动配置冲突**：引入多个同类库时 Bean 冲突，先看 `--debug` 或 Actuator 的 `conditions` 端点，再决定 `exclude` 还是自己声明。
4. **启动慢**：`spring.main.lazy-initialization=true` 只是把成本推到第一次调用，适合本地开发不适合线上；真要优化，用启动耗时分析找出慢 Bean（例如某些 `JPA` 映射、远程配置拉取）。
5. **配置绑定**：几十个 `@Value` 散落各处不如一个 `@ConfigurationProperties` 类——有校验、有 IDE 提示、能整体注入测试。
6. **自研组件不按 Starter 规范**：自动配置类 + 条件注解 + `@ConfigurationProperties`，三件套齐了，团队使用体验才和官方组件一致。

## 十一、什么时候没必要用 Boot

- 作为**库**嵌入别人的容器或框架，不需要自带运行环境与自动配置；
- 对启动时间、内存极敏感（可考虑 GraalVM 原生镜像，但要接受反射/代理的 AOT 限制与更长的构建时间；或评估 Quarkus、Micronaut）；
- 只需要一个 IoC 容器的小工具，引入整套 Boot 是负担。

## 十二、如果继续往下读

四个地方读完，Spring 家族的大部分行为都能解释：

1. `AbstractApplicationContext#refresh()` 的十几个方法名与顺序；
2. `BeanPostProcessor` 的执行时机（尤其代理在哪一步生成）；
3. 自动配置的条件评估（`ConditionEvaluator` 的两个阶段）；
4. AOP 代理的创建时机与自调用失效的边界。

---

_Spring 系列 01｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_
