# SpringApplication.run 到 refresh()：启动链路的每一步都在决定什么

> 标签：Spring、启动流程、BeanFactoryPostProcessor

`SpringApplication.run(App.class, args)` 这一行代码，展开后决定了应用的完整启动形态。大多数人只知道"它启动了 Spring"，却不知道这行里藏着一串"如果你不显式配置，我就帮你决定"的默认行为。下面按执行顺序把启动链路拆开，逐个看决定点和扩展点。

## 一、SpringApplication.run 的十步曲

```java
// SpringApplication.run 的简化主线
public ConfigurableApplicationContext run(String... args) {
    StopWatch stopWatch = new StopWatch();
    stopWatch.start();
    DefaultBootstrapContext bootstrapContext = createBootstrapContext();  // 1. 准备启动上下文
    ConfigurableApplicationContext context = null;
    try {
        context = createApplicationContext();                              // 2. 创建上下文
        prepareContext(context, environment, listeners, args);             // 3. 准备环境
        refreshContext(context);                                           // 4. refresh() 核心
        afterRefresh(context, args);                                       // 5. 刷新后扩展
        stopWatch.stop();
        listeners.started(context);                                        // 发布 ApplicationStartedEvent
        return context;
    } catch (Throwable ex) {
        handleRunFailure(context, ex, listeners);
        throw new IllegalStateException(ex);
    }
}
```

每一步都值得停下来看：

| 步骤 | 关键类/方法 | 关键决策点 |
|---|---|---|
| 1 | `createBootstrapContext` | 记录启动参数、应用类型、启动时间 |
| 2 | `createApplicationContext` | **推断应用类型**（SERVLET / REACTIVE / NONE），据此选 `AnnotationConfigServletWebServerApplicationContext` 还是 `AnnotationConfigReactiveWebServerApplicationContext` |
| 3 | `prepareContext` | 加载 `ApplicationContextInitializer`、注册 `ApplicationListener`、准备 `Environment`（PropertySource 顺序见下） |
| 4 | `refreshContext` | **核心**：`refresh()` 的十几个子步骤（见下节） |
| 5 | `afterRefresh` | 执行 `CommandLineRunner` / `ApplicationRunner` |

## 二、Environment 的 PropertySource 顺序（Boot 2.4+ ConfigData 模型）

这是线上"配置怎么被覆盖"的唯一真相。Boot 2.4 引入 `ConfigDataEnvironmentPostProcessor` 重写了加载逻辑，优先级从高到低：

```text
1. 命令行参数（--server.port=8081）
2. Java 系统属性（-Dserver.port=8081）
3. 操作系统环境变量（SERVER_PORT=8081）
4. jar 外部的 application.{properties,yml}（含 config/ 子目录）
5. jar 内部的 application.{properties,yml}
6. @PropertySource 声明的文件
7. SpringApplication.setDefaultProperties 设置的默认值
```

2.4 改过一件事：profile-specific 文件（如 `application-prod.yml`）不再按"基础文件先加载"处理，而是按优先级插入到基础文件之后、更高优先级之前。跨版本升级时"优先级反了"的体感，多半来自这里。

## 三、refresh() 的完整子流程

`AbstractApplicationContext.refresh()` 是 Spring 容器初始化的总开关，源码里十几个步骤按序执行，顺序改不得：

```text
1. prepareRefresh()
   → 记录启动时间、校验 required 属性、初始化 property source

2. obtainFreshBeanFactory()
   → 创建 DefaultListableBeanFactory，设置序列化 ID、allowBeanDefinitionOverriding

3. prepareBeanFactory(beanFactory)
   → 注册内建后置处理器、忽略自动装配的接口、设置临时 ClassLoader

4. postProcessBeanFactory(beanFactory)           // 子类扩展点
5. invokeBeanFactoryPostProcessors(beanFactory)  // 关键：解析 @Configuration、@ComponentScan、导入自动配置
6. registerBeanPostProcessors(beanFactory)       // 注册 BeanPostProcessor（含 AOP、Autowired、Async 等）

7. initMessageSource()
8. initApplicationEventMulticaster()
9. onRefresh()                                     // 子类扩展：Web 应用在这里创建内嵌服务器
10. registerListeners()
11. finishBeanFactoryInitialization(beanFactory)   // 实例化所有非懒加载单例 Bean
12. finishRefresh()                                // 发布 ContextRefreshedEvent、开启 Web 服务器端口
```

![refresh() 完整子流程与关键扩展点](assets/spring-02-refresh-flow.svg)

最容易踩坑的顺序有三个。

1. `invokeBeanFactoryPostProcessors` 先于 `registerBeanPostProcessors`。所以 `@Configuration` 里的 `@Bean` 方法里拿不到后置处理器生成的代理。
2. `onRefresh()` 在 `finishBeanFactoryInitialization` 之前。内嵌 Tomcat 在业务 Bean 全部实例化之前就已启动并监听端口，端口通了不等于服务可用，就绪探针必须发真实业务请求。
3. `registerBeanPostProcessors` 会按 `@Order`、`PriorityOrdered`、`Ordered` 排序。自定义 `BeanPostProcessor` 想插到 `@Autowired` 之前，得实现 `PriorityOrdered` 并给一个小的 `getOrder()` 值。

## 四、内嵌服务器的创建时机

在 `onRefresh()` 里，`ServletWebServerApplicationContext` 调用 `createWebServer()`：

```java
// ServletWebServerApplicationContext.onRefresh()
protected void onRefresh() {
    super.onRefresh();
    createWebServer();   // 关键：这里才真正创建并启动 Tomcat/Jetty/Undertow/Reactor Netty
}
```

创建流程：

```text
ServletWebServerFactory factory = getWebServerFactory();  // 默认 TomcatServletWebServerFactory
this.webServer = factory.getWebServer(this::selfInitialize);  // 启动内嵌 Tomcat
```

`DispatcherServlet` 不再由 Servlet 容器 SPI 发现，而是包装成 `DispatcherServletRegistrationBean`，通过 `ServletContextInitializer` 注册进内嵌 Tomcat。它的初始化完全在 Spring 控制下，不再依赖 web.xml 或 WebApplicationInitializer。

![Spring 启动顺序：WAR 里 Tomcat → Spring，Boot 里 Spring → Tomcat](assets/spring-02-startup-order.svg)

## 五、finishRefresh：端口通了 ≠ 服务可用

```java
protected void finishRefresh() {
    // 清理上下文级缓存
    clearResourceCaches();

    // 初始化生命周期处理器
    initLifecycleProcessor();

    // 刷新生命周期处理器
    getLifecycleProcessor().onRefresh();

    // 发布 ContextRefreshedEvent
    publishEvent(new ContextRefreshedEvent(this));

    // 关键：真正开放端口接收请求
    LiveBeansView.registerApplicationContext(this);
}
```

真正把内嵌服务器拉到可接受请求状态的是它上游那行 `getLifecycleProcessor().onRefresh()`，`WebServerStartStopLifecycle` 在这一步才把连接器启动起来。在这之前端口可能已经在监听，但请求会被拒绝或挂起。这也是 Kubernetes 的 `readinessProbe` 必须发真实业务请求（如 `/actuator/health`）、而不能只探测端口的原因。

![Environment PropertySource 优先级（Boot 2.4+ ConfigData 模型）](assets/spring-02-property-source.svg)

## 六、本机验证（JDK 17.0.16）

```bash
# 启动时的类型推断日志
2024-01-15 10:30:12.123  INFO 12345 --- [main] o.s.b.SpringApplication: The following 1 profile is active: "dev"
2024-01-15 10:30:12.234  INFO 12345 --- [main] o.s.b.w.e.t.TomcatWebServer: Tomcat initialized with port(s): 8080 (http)
2024-01-15 10:30:12.345  INFO 12345 --- [main] o.s.c.s.PostProcessorRegistrationDelegate$BeanPostProcessorChecker: Bean 'configurationPropertiesRebinderAutoConfiguration' of type [org.springframework.cloud...] is not eligible for getting processed by all BeanPostProcessors
```

在 `AbstractApplicationContext.refresh` 上打断点，单步跑过 `onRefresh()` → `finishRefresh()`，看到的是这个顺序：

1. `onRefresh()` 结束时，Tomcat 已在 `8080` 监听（`ss -ltnp | grep 8080` 可见）
2. `finishBeanFactoryInitialization` 还在跑（业务 Bean 还在实例化）
3. `finishRefresh` 结束后，`/actuator/health` 才返回 `UP`

三次观察对上了：端口先开，业务 Bean 后到，`ContextRefreshedEvent` 发布完 `/actuator/health` 才可能是 UP。

---

_Spring 系列 02｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_
