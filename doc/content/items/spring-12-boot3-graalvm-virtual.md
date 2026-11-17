# Spring Boot 3.x / GraalVM / 虚拟线程：基线跃迁、AOT 编译与并发模型重构

> 标签：Spring Boot 3.x、GraalVM、虚拟线程、Jakarta EE 9+、AOT 编译

Spring Boot 3.0 不是常规小版本迭代。它把 JDK 基线拉到 17、把 Jakarta EE 基线拉到 9+、把内嵌容器最低版本推到 Tomcat 10.1 / Jetty 11，还把 GraalVM 原生镜像和虚拟线程从"实验性尝鲜"变成了"开箱可用"。这三件事彼此独立，但加在一起，把过去五年积累的技术债一次性清算干净——代价是你得一次性把包名、依赖坐标、构建流程、并发模型全过一遍。

这篇不讲"如何从 2.7 升到 3.0"的操作手册（官方迁移指南写得很清楚），而想把这三根主线的机制、边界、坑位摊开说：为什么 AOT 编译必须把反射、代理、序列化、动态类全收编？虚拟线程到底改变了 Spring MVC 与 Tomcat 的哪些契约？Pinning、StructuredTaskScope、Reactor Netty 的事件循环怎么共存？最后给一份落地清单，按模块逐项核对。

![GraalVM 原生镜像：AOT 编译流程与运行时限制](assets/spring-12-graalvm-aot.svg)

![虚拟线程：Spring MVC / Tomcat / Reactor Netty 的执行模型变化](assets/spring-12-virtual-threads.svg)

![javax → jakarta 命名空间迁移：Spring Boot 3.x 的基线变更](assets/spring-12-jakarta-migration.svg)

---

## 一、Jakarta EE 9+：包名换了，契约也变了

Spring Boot 3.0 的第一张门票是 Jakarta EE 9+。这不只是 `javax.*` 换成 `jakarta.*` 的批量替换，而是规范版本的整体跃升：

| 规范 | 旧版本 (javax) | 新版本 (jakarta) | 关键变化 |
|------|----------------|------------------|----------|
| Servlet | 4.0 | 5.0 | `HttpServletRequest` 新增 `getTrailerFields()`，`ServletContext` 方法签名变更 |
| JPA | 2.2 | 3.0 | `PersistenceProvider` 接口变更，`jakarta.persistence.spi` 包结构调整 |
| JTA | 1.2 | 2.0 | `TransactionManager`、`UserTransaction` 接口同步更新 |
| Bean Validation | 2.0 | 3.0 | `ClockProvider` 引入时间校验，`ConstraintValidator` 泛型细化 |
| Faces | 2.3 | 3.0 | 组件树、EL 解析器、资源处理全面 jakarta 化 |

Spring Framework 6.x 已经在内部完成了全量迁移，Spring Boot 3.x 直接继承这个基线。**没有兼容包、没有双模块、没有桥接器**——`spring-web` 里仍导出 Servlet 3.1/4.0 的接口签名供老代码编译通过，但运行时绑定的是 Jakarta Servlet 5.0 实现。这意味着：

1. **第三方库必须同步升级**。老版本 MyBatis（3.5.x 以前）、Shiro（1.x）、某些内部封装库若仍引用 `javax.servlet`、`javax.persistence`，会在运行时抛 `NoClassDefFoundError` 或 `ClassCastException`。排除传递依赖或升级库版本是唯一出路。
2. **`persistence.xml`、`web.xml`、注解全得改**。`<provider>org.hibernate.jpa.HibernatePersistenceProvider</provider>` 变成 `<provider>org.hibernate.jpa.HibernatePersistenceProvider</provider>`（类名没变但包名变了），`@WebServlet`、`@WebFilter`、`@MultipartConfig` 全在 `jakarta.servlet.annotation` 下。
3. **Maven 坐标要对齐**。`javax.servlet:javax.servlet-api` → `jakarta.servlet:jakarta.servlet-api`，`javax.transaction:jta` → `jakarta.transaction:jakarta.transaction-api`，`javax.validation:validation-api` → `jakarta.validation:jakarta.validation-api`。

自动化迁移可以用 OpenRewrite：

```yaml
# rewrite.yml
recipeList:
  - org.openrewrite.java.jakarta.JavaEE9Migration
  - org.openrewrite.java.jakarta.JavaEE9MigrationJavaX
  - org.openrewrite.java.dependencies.UpgradeDependencyVersion:
      groupId: "jakarta.*"
      version: "latest.release"
```

跑一遍 `mvn rewrite:run -Drewrite.configLocation=rewrite.yml`，再人工核对编译报错，能覆盖 90% 以上的机械替换。剩下的 10% 往往在反射字符串、SPI 配置文件、动态代理生成的类名里——这些 `grep -r "javax\."` 一个个确认。

---

## 二、GraalVM 原生镜像：把运行时动态行为前置到构建期

GraalVM `native-image` 的核心承诺是：闭包分析整个应用的可达代码图，AOT 编译成原生可执行文件，启动毫秒级、内存占用极低、无 JIT 预热。代价是**所有运行时动态行为必须在构建期显式声明**，否则闭包分析跑不到，运行时直接报错。

### 2.1 四大受限场景与 Reachability Metadata

| 场景 | 典型报错 | Spring AOT 的应对类 |
|------|----------|---------------------|
| 反射 `Class.forName`、`Method.invoke`、`Field.setAccessible` | `NoClassDefFoundError`、`AccessDeniedError` | `ReflectionHintsRegistrar`、`GraalVMNativeConfiguration` |
| 动态代理 `Proxy.newProxyInstance`、CGLIB `Enhancer` | `IllegalArgumentException: class not found` | `ProxyHintsRegistrar`、`JdkRuntimeHintsRegistrar` |
| 序列化 `ObjectInputStream.readObject` | `ClassNotFoundException`、`InvalidClassException` | `SerializationHintsRegistrar` |
| 动态类 `ClassLoader.defineClass`、JNI `RegisterNatives` | `UnsupportedOperationException` | `JniHintsRegistrar`、`ResourceHintsRegistrar` |

Spring AOT 的核心入口是 `SpringAotProcessor`（实现 `AnnotationProcessor`），在编译期运行，生成两类产物：

1. **AOT 代码生成**：把 `@Configuration` 类、自动配置条件评估、Bean 定义、代理类全部"降级"成普通 Java 类，写入 `META-INF/spring/aot/`。运行时直接加载这些类，不再走 `BeanFactoryPostProcessor`、`BeanPostProcessor` 的动态扫描与增强链路。
2. **RuntimeHints 注册**：收集应用用到的反射、代理、序列化、JNI、资源访问，生成 `reflect-config.json`、`proxy-config.json`、`serialization-config.json`、`jni-config.json`、`resource-config.json`，放在 `META-INF/native-image/<group>/<artifact>/`。

关键类在 `org.springframework.aot.hint` 包下：

```java
// GraalVMNativeConfiguration：收集并写入 hint 文件
public class GraalVMNativeConfiguration implements NativeConfiguration {
    private final ReflectionHints reflectionHints = new ReflectionHints();
    private final ProxyHints proxyHints = new ProxyHints();
    // ...
    public void write(OutputStream out) { /* 序列化为 JSON */ }
}

// ReflectionHintsRegistrar：注册反射 hint
public interface ReflectionHintsRegistrar {
    void registerReflectionHints(ReflectionHints hints, ClassLoader classLoader);
}

// JdkRuntimeHintsRegistrar：注册 JDK 运行时 hint（代理、序列化、JNI、资源）
public interface JdkRuntimeHintsRegistrar {
    void registerJdkRuntimeHints(JdkRuntimeHints hints, ClassLoader classLoader);
}
```

自定义库若用了反射/代理/序列化，必须提供 `META-INF/spring/aot.factories` 注册自定义 `ReflectionHintsRegistrar`/`JdkRuntimeHintsRegistrar`，否则原生镜像构建通过但运行时炸。Spring 官方 starter 已全量适配，第三方库看各家进度。

### 2.2 AotDetector：环境感知与降级

并非所有环境都跑原生镜像。`AotDetector`（`org.springframework.aot.context.bootstrap.generator`）在运行时判断：`System.getProperty("spring.aot.enabled")`、是否在 `native-image` 构建上下文、是否存在 `META-INF/spring/aot/` 产物。三种模式：

| 模式 | 触发条件 | 行为 |
|------|----------|------|
| AOT 运行时 | 存在预生成的 AOT 类 + hint 文件 | 直接加载 AOT 类，跳过自动配置扫描、条件评估、代理生成 |
| AOT 优先 + 回退 | 开发环境、`spring.aot.enabled=true` 但无预生成产物 | 启动时动态生成 AOT 类（较慢），缓存到目录供下次复用 |
| 纯 JVM | 默认 | 走完整 Spring 启动流程，`BeanPostProcessor`、`SmartInitializingSingleton` 全参与 |

本地开发建议关闭 AOT（`spring.aot.enabled=false`），享受热重载、完整条件评估日志、Actuator `/conditions` 端点。CI 构建原生镜像时开启 `spring.aot.enabled=true`，由 `spring-boot:build-image` 或 `native-image` 插件触发 `SpringAotProcessor`。

### 2.3 实测避坑清单

- **Jackson 模块**：`jackson-databind` 需注册所有 `@JsonTypeInfo` 子类的反射 hint，否则反序列化多态类型失败。Spring Boot 3.2+ 已内置 `JacksonRuntimeHintsRegistrar`，自动收集 `ObjectMapper` 注册的子类型。
- **MyBatis / JPA**：动态 SQL 解析、实体类增强涉及字节码操作。MyBatis 3.5.10+、Hibernate 6.2+ 已适配，但自定义 `TypeHandler`、`Interceptor` 需自行注册 hint。
- **配置文件加载**：`ClassPathResource` 读 `classpath:` 资源在原生镜像里不是文件系统路径，必须走 `getInputStream()`。`spring.config.import`、`spring.profiles.active` 等在构建期需显式指定或打包进镜像。
- **日志框架**：Logback `JoranConfigurator` 大量用反射解析 XML。Spring Boot 3.1+ 内置 `LogbackRuntimeHintsRegistrar`，但自定义 `Appender`、`Filter` 需手动注册。
- **测试**：`@SpringBootTest` 默认不启用 AOT。原生镜像测试用 `@NativeImageTest`（Spring Boot 3.2+），会在构建阶段跑测试，验证 hint 完整性。

---

## 三、虚拟线程：Thread-per-Request 回归，但不再贵

JDK 21 将虚拟线程（Virtual Thread，JEP 444）转正。Spring Framework 6.1 / Spring Boot 3.2 引入 `spring.threads.virtual.enabled`，一键把 Spring MVC 的请求处理线程从平台线程切到虚拟线程。这看似只是换个线程实现，实则重构了整个 Web 栈的并发契约。

### 3.1 平台线程 vs 虚拟线程：栈、调度与 Pinning

| 维度 | 平台线程 | 虚拟线程 |
|------|----------|----------|
| 栈内存 | 固定 ~1MB（-Xss 调整） | 动态伸缩，初始 ~几 KB，按需增长 |
| 创建/销毁开销 | 昂贵，需 OS 系统调用 | 极廉，用户态对象，无系统调用 |
| 并发上限 | 受限于 OS 线程数（通常几千） | 百万级可行，受限于堆内存 |
| 阻塞行为 | 占住内核线程，上下文切换 | `park` 时让出 Carrier 线程，不阻塞内核线程 |
| Pinning 风险 | 无 | `synchronized` / native 方法 / `FileSystem` 操作会把虚拟线程钉在 Carrier 上 |

**Pinning 是虚拟线程最大的隐患**。当虚拟线程执行 `synchronized` 块、调用 native 方法（如 `FileInputStream.read`）、访问 `FileSystem` 时，JVM 无法把它从 Carrier 线程上卸载，Carrier 被占住，相当于退化成平台线程。Spring 代码里大量用 `synchronized` 做懒加载、双重检查锁，第三方库更难保证无 `synchronized`。

检测手段：`-Djdk.tracePinnedThreads=full`（打印完整堆栈）或 `-Djdk.tracePinnedThreads=short`（只打印方法名）。生产环境建议开 `short` 采样一周，定位高频 Pinning 点，逐个替换为 `ReentrantLock`、去 native 调用、或改非阻塞 API。

### 3.2 Spring MVC + Tomcat：`spring.threads.virtual.enabled=true` 做了什么

配置开关后，`DispatcherServlet` 的 `doDispatch` 由 `VirtualThreadExecutor` 执行。Tomcat 10.1+ 的 `Connector` 用 `VirtualThreadExecutor`（实现 `Executor` 接口），每个请求分配一个虚拟线程。代码路径：

```java
// TomcatVirtualThreadExecutorFactory（Spring Boot 自动配置内部类）
public class TomcatVirtualThreadExecutorFactory implements TomcatConnectorCustomizer {
    @Override
    public void customize(Connector connector) {
        connector.setExecutor(new VirtualThreadExecutor());
    }
}

// VirtualThreadExecutor：包装 Thread.perTaskExecutor(Thread.ofVirtual().factory())
public class VirtualThreadExecutor implements Executor {
    private final Executor delegate = Thread.perTaskExecutor(Thread.ofVirtual().factory());
    @Override public void execute(Runnable command) { delegate.execute(command); }
}
```

**注意**：数据库连接池（HikariCP）仍受平台线程限制。虚拟线程不直接解决连接池瓶颈——100 个虚拟线程并发查询，最终还是要排队等 HikariCP 的 10-20 个物理连接。连接池大小仍按 CPU 核数、IO 延迟、事务时长计算，别指望虚拟线程"无限并发"就把 `maximumPoolSize` 设成 1000。

Undertow 用 `XnioWorker` 配置虚拟线程，Jetty 用 `VirtualThreadExecutor`，原理相同。Reactor Netty（WebFlux 底层）不同：**它仍以事件循环为主**，非阻塞 IO 不需要虚拟线程。但遇到必须阻塞的遗留库（JDBC、同步 HTTP 客户端、文件 IO），可用 `Schedulers.boundedElastic()` 替代为 `Schedulers.virtualThread()`（Reactor 3.6+），把阻塞任务卸载到虚拟线程，不阻塞事件循环。

### 3.3 `@Transactional` 与虚拟线程：事务边界随线程生命周期

Spring 事务管理基于 `ThreadLocal` 绑定 `ConnectionHolder`。虚拟线程也是 `Thread` 子类，有独立 `ThreadLocal`，所以**事务边界天然随虚拟线程生命周期**——请求进来开虚拟线程，`@Transactional` 方法执行时绑定连接，方法返回提交/回滚，虚拟线程结束，`ThreadLocal` 自动清理。无需额外配置。

但要警惕：**跨虚拟线程传播事务不生效**。`@Async` 方法若开新虚拟线程，事务上下文不会自动传播（除非显式用 `TransactionTemplate` 或 `Propagation.REQUIRES_NEW`）。这在平台线程池时代也是同样问题，虚拟线程没改变这个语义。

### 3.4 StructuredTaskScope：结构化并发的原生支持

JDK 21 `StructuredTaskScope`（JEP 453，预览；JDK 22+ 稳定）解决"并发子任务、任一失败全取消、异常聚合"的老问题。Spring 6.1+ 提供 `StructuredTaskScopeSupport`，集成到 `@Async`、`CompletableFuture` 体系。

```java
@Service
public class OrderService {
    private final StructuredTaskScopeSupport scopeSupport;

    public OrderResult placeOrder(OrderRequest req) {
        return scopeSupport.call(Joiner.allSuccessful(), scope -> {
            Subtask<PaymentResult> pay = scope.fork(() -> paymentService.charge(req.getPayment()));
            Subtask<InventoryResult> inv = scope.fork(() -> inventoryService.reserve(req.getItems()));
            Subtask<ShippingResult> ship = scope.fork(() -> shippingService.schedule(req.getAddress()));
            scope.join(); // 等全部成功或任一失败取消其余
            return new OrderResult(pay.get(), inv.get(), ship.get());
        });
    }
}
```

`Joiner` 预置三种：`allSuccessful()`（全成功才返回，任一失败取消其余）、`anySuccessful()`（任一成功即返回，取消其余）、`awaitAll()`（全完成收集结果，不自动取消）。这比手写 `CompletableFuture.allOf` + `exceptionally` 清晰得多，且取消传播是运行时保证的，不靠约定。

---

## 四、迁移与落地清单：按模块逐项核对

把上述三条主线落到项目里，建议按下表分模块核对。每项勾选后再进下一项，别一次性全开。

### 4.1 基线升级（必须最先做，阻断后续）

| 模块 | 动作 | 验证方式 |
|------|------|----------|
| JDK | 升级到 17 / 21 LTS，CI 构建节点同步 | `java -version`、`mvn -v` |
| Jakarta EE | 全项目 `javax.*` → `jakarta.*`，依赖坐标对齐 | `mvn compile` 无 `javax` 报错 |
| Servlet 容器 | Tomcat 10.1+ / Jetty 11+ / Undertow 2.3+ | 启动日志确认版本 |
| Spring Boot | 升级到 3.2+（虚拟线程稳定支持） | `spring-boot:run` 正常启动 |
| 第三方库 | MyBatis 3.5.10+、Hibernate 6.2+、Jackson 2.16+、Netty 4.1.100+ | `mvn dependency:tree` 确认版本 |
| 构建插件 | `spring-boot-maven-plugin` 3.2+、GraalVM `native-maven-plugin` 最新 | `mvn spring-boot:build-image` 可跑通 |

### 4.2 GraalVM 原生镜像（可选，按需开启）

| 场景 | 动作 | 验证方式 |
|------|------|----------|
| 反射/代理/序列化/JNI | 补全 `META-INF/spring/aot.factories` 注册自定义 `*HintsRegistrar` | `native-image --dry-run` 无报错 |
| 资源文件 | `spring.config.import` 显式列出、`ClassPathResource` 用 `getInputStream()` | 原生镜像启动读配置正常 |
| 日志 | 自定义 Appender/Filter 注册 hint | 原生镜像日志正常输出 |
| 测试 | 加 `@NativeImageTest`、CI 跑原生镜像测试 | `mvn -Pnative test` 通过 |
| 构建优化 | `--initialize-at-build-time`、`--initialize-at-run-time` 精细控制类初始化时机 | 启动时间 < 100ms、内存 < 50MB |

### 4.3 虚拟线程（建议开启，收益即时）

| 组件 | 配置 | 验证方式 |
|------|------|----------|
| Spring MVC | `spring.threads.virtual.enabled=true` | 启动日志 `VirtualThreadExecutor`、线程名 `VirtualThread-` |
| Tomcat | 10.1+ 自动适配，或显式 `server.tomcat.threads.virtual=true` | `jstack` 确认请求线程为虚拟线程 |
| Undertow/Jetty | 对应自动配置开启 | 同上 |
| Reactor Netty | 阻塞逻辑用 `Schedulers.virtualThread()` | 事件循环无阻塞告警 |
| Pinning 检测 | `-Djdk.tracePinnedThreads=short` 采样 | 日志无高频 `synchronized`/`native` Pinning |
| 连接池 | HikariCP `maximumPoolSize` 按物理连接计算，不盲目放大 | 压测无连接等待超时 |
| StructuredTaskScope | JDK 21+ 引入 `spring-context` 6.1+，用 `StructuredTaskScopeSupport` | 并发子任务取消传播验证 |

### 4.4 回滚与兼容策略

- **虚拟线程回滚**：改 `spring.threads.virtual.enabled=false` 即可，无代码改动。Tomcat 回退平台线程池，`server.tomcat.threads.max` 恢复生效。
- **GraalVM 回滚**：不打原生镜像，跑普通 Jar。AOT 产物不影响 JVM 模式（`AotDetector` 会跳过）。
- **Jakarta EE 回滚**：不可能。包名替换是单向的，只能回退 Spring Boot 2.7.x + JDK 11/17。

---

## 五、不得不提的灰度区

1. **虚拟线程不等于"无限并发"**。CPU 密集型任务（加密、压缩、图像处理）跑虚拟线程依然占满 CPU 核心，反而因调度开销变慢。这类任务仍用固定大小平台线程池（`Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors())`）。
2. **GraalVM 原生镜像不适合所有场景**。启动快、内存小是优势，但构建慢（几分钟到十几分钟）、调试难（无 JDI、需 `gdb`/`lldb`）、动态类加载受限（插件系统、热加载、JSP 都不行）。微服务、Serverless、CLI 工具适合；大型单体、插件化架构慎用。
3. **StructuredTaskScope 仍在预览/孵化**。JDK 21 预览、JDK 22 稳定、Spring 6.1 集成。生产用建议锁定 JDK 22+，或用 `CompletableFuture` 兜底。
4. **Reactor Netty + 虚拟线程是混合模式**。WebFlux 核心仍是事件循环，虚拟线程只处理阻塞边界。别把所有 `@Async` 都扔虚拟线程，IO 密集型才有收益。

---

## 六、如果继续往下读

- `SpringAotProcessor` 源码：`org.springframework.aot.context.bootstrap.generator` 包，看它如何遍历 `BeanDefinition` 生成 AOT 类。
- `GraalVMNativeConfiguration`：`org.springframework.aot.hint`，看 `reflect-config.json` 等 hint 文件的生成与合并逻辑。
- `VirtualThreadExecutor`：`org.springframework.boot.web.embedded.tomcat`，看它如何包装 `Thread.perTaskExecutor`。
- `StructuredTaskScopeSupport`：`org.springframework.core.task`，看 Spring 如何把 `StructuredTaskScope` 适配到 `AsyncTaskExecutor`。
- `AotDetector`：`org.springframework.aot.context.bootstrap`，看运行时如何三模式切换。

---

_Spring 系列 12｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_