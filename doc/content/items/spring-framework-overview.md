# Spring、Spring MVC、Spring Boot 三层关系与请求完整旅程

> 归档自 `drizzlepal-tech-blog` | 标签：Spring、Spring MVC、Spring Boot、IoC、AOP、过滤器、拦截器、AOP

Spring、Spring MVC、Spring Boot 是三层关系：Spring 提供 IoC 和 AOP 这个内核，Spring MVC 是建立在 Spring 之上的 Web 框架，Spring Boot 则通过自动装配 + 起步依赖 + 内嵌容器，把前两者的配置工作自动化。过滤器（Filter）属于 Servlet 规范，拦截器（Interceptor）属于 Spring MVC，两者处在请求处理链路的不同位置。本文按「各自是什么 → 怎么串起来 → 一个请求的完整旅程」来讲，并在对应处标注 Spring Boot 2.x 与 3.x、javax 与 jakarta 的版本差异。

系列：Java 持久层系列 · 第 2 篇

## 一、三个框架的关系

| 框架 | 定位 | 解决什么 |
|------|------|----------|
| Spring Framework | 基础框架 | 对象的创建和依赖管理（IoC/DI）、面向切面编程（AOP）、事务、数据访问整合等 |
| Spring MVC | Spring 中的 Web 模块 | 基于 Servlet 的 MVC 架构：请求映射、参数绑定、视图、REST 接口 |
| Spring Boot | 开发效率工具 | 约定优于配置：自动配置、起步依赖、内嵌 Tomcat、监控（Actuator），不是新框架，不取代 Spring |

![Spring 三层架构嵌套关系：Spring Framework → Spring MVC → Spring Boot](assets/spring-01-layering.drawio.svg)

一句话：Boot 不是 Spring 的替代，是对 Spring 使用方式的封装；MVC 是 Spring 的一个模块，Boot 默认帮你把它配好。

二、Spring 核心：IoC 与 AOP

### 1. IoC 容器

控制反转：对象的创建和依赖关系交给容器管理，而不是在代码里 new。

依赖注入（DI）：容器把依赖的对象注入进来（构造器、setter、字段）。

核心接口：BeanFactory（基础）、ApplicationContext（常用，增加事件、国际化、资源加载等）。

Bean 的生命周期（简化）：

实例化（构造器） → 属性填充（依赖注入） → Aware 回调（BeanNameAware、ApplicationContextAware 等） → BeanPostProcessor.postProcessBeforeInitialization → 初始化（@PostConstruct → InitializingBean.afterPropertiesSet → init-method） → BeanPostProcessor.postProcessAfterInitialization（AOP 代理在这里生成） → 使用 → 销毁（@PreDestroy → DisposableBean.destroy → destroy-method）

![Spring Bean 生命周期：从实例化到销毁](assets/spring-02-bean-lifecycle.drawio.svg)

三级缓存解决循环依赖（单例 + setter 或字段注入）：

| 缓存 | 内容 |
|------|------|
| 一级 singletonObjects | 完整的成品 Bean |
| 二级 earlySingletonObjects | 提前暴露的半成品（可能是代理对象） |
| 三级 singletonFactories | 生成早期引用的工厂（ObjectFactory），需要 AOP 时在这里创建代理 |

![Spring 三级缓存：一级成品 Bean / 二级半成品 / 三级早期引用工厂](assets/spring-03-three-level-cache.drawio.svg)

构造器注入的循环依赖解决不了；Spring Boot 2.6 起默认禁止循环依赖。

### 2. 配置方式的演进

| 阶段 | 方式 |
|------|------|
| 早期 | XML 配置 `<bean>` |
| Spring 2.5+ | 注解：@Component、@Service、@Autowired、组件扫描 |
| Spring 3.0+ | Java 配置：@Configuration + @Bean |
| Spring Boot | 自动装配 + 少量配置（application.yml） |

### 3. AOP

基于动态代理：目标类有接口用 JDK 动态代理，没有接口用 CGLIB（Spring Boot 2.x 起默认优先 CGLIB）。

在 Bean 初始化后，由 AnnotationAwareAspectJAutoProxyCreator（一个 BeanPostProcessor）判断是否需要代理，需要则返回代理对象替换原 Bean。

事务（@Transactional）就是 AOP 的典型应用。

自调用、private/final/static 方法会导致失效。

## 三、Spring MVC

### 1. 核心组件

| 组件 | 作用 |
|------|------|
| DispatcherServlet | 前端控制器，统一入口，协调所有组件 |
| HandlerMapping | 根据请求找到对应的处理器（Controller 方法），返回 HandlerExecutionChain（处理器 + 拦截器链） |
| HandlerAdapter | 适配并调用处理器（如 RequestMappingHandlerAdapter 调用 @RequestMapping 方法） |
| HandlerMethodArgumentResolver | 解析方法参数（@RequestParam、@RequestBody、@PathVariable 等） |
| HttpMessageConverter | 请求体和响应体的转换（JSON ↔ 对象，如 Jackson） |
| HandlerMethodReturnValueHandler | 处理返回值（@ResponseBody、视图名等） |
| ViewResolver | 视图名到视图的解析（前后端分离项目基本不用） |
| HandlerExceptionResolver | 异常处理（@ControllerAdvice + @ExceptionHandler 通过它生效） |

### 2. DispatcherServlet 处理请求的流程

1. 请求到达 DispatcherServlet.doDispatch
2. HandlerMapping 找到 Handler，得到 HandlerExecutionChain（含拦截器）
3. 获取对应的 HandlerAdapter
4. 执行拦截器 preHandle（按顺序，任一返回 false 则中断）
5. HandlerAdapter 调用 Controller 方法：
   - 参数解析（ArgumentResolver） → 调用方法 → 返回值处理（ReturnValueHandler / MessageConverter）
6. 执行拦截器 postHandle（逆序）
7. 渲染视图（REST 接口直接写响应，无此步）
8. 执行拦截器 afterCompletion（逆序，无论是否异常都会执行）

![Spring MVC 处理请求流程：DispatcherServlet → HandlerMapping → HandlerAdapter → Controller → 响应](assets/spring-04-mvc-flow.drawio.svg)

异常：由 HandlerExceptionResolver 处理（@ControllerAdvice）。

### 3. 它和 Spring 的关系

DispatcherServlet 内部持有一个专用的 WebApplicationContext（子容器），Controller 等 Web 层 Bean 在其中。

传统的 Spring 项目有父子容器：ContextLoaderListener 创建根容器（Service、DAO），DispatcherServlet 创建子容器（Controller），子容器能看到父容器的 Bean，反之不行。Spring Boot 里通常只有一个容器，不再区分。

## 四、Spring Boot：自动装配

### 1. 要解决什么问题

传统 Spring 整合每个技术都要写大量配置（数据源、事务管理器、视图解析器、MVC 配置……）。Spring Boot 的思路：根据类路径里有什么、配置文件里写了什么，自动注册合理的默认 Bean，用户需要时再覆盖。

### 2. 启动类与核心注解

```java
@SpringBootApplication
public class App {
    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
    }
}
```

@SpringBootApplication 是三个注解的组合：

| 注解 | 作用 |
|------|------|
| @SpringBootConfiguration | 本质是 @Configuration，标明这是配置类 |
| @ComponentScan | 扫描启动类所在包及子包的组件（@Component 系列），所以启动类要放在根包 |
| @EnableAutoConfiguration | 开启自动装配，核心 |

### 3. 自动装配原理

![Spring Boot 自动装配原理：@SpringBootApplication → AutoConfigurationImportSelector → 清单文件 → 各 jar 自动配置类 → @Conditional 过滤 → 注册 Bean](assets/spring-05-autoconfig.drawio.svg)

@EnableAutoConfiguration 上有 @Import(AutoConfigurationImportSelector.class)：

容器启动，处理配置类时遇到 @Import → AutoConfigurationImportSelector.selectImports() 被调用 → 通过 SpringFactoriesLoader / ImportCandidates 读取各 jar 里的自动配置类清单 → 去重、排除（exclude）、过滤（按 @Conditional 条件）→ 把剩下的自动配置类注册到容器，里面的 @Bean 方法按条件生效。

清单文件的位置（随版本变化）：

| 版本 | 位置 |
|------|------|
| Spring Boot 2.6 及之前 | META-INF/spring.factories 中 EnableAutoConfiguration 键 |
| Spring Boot 2.7 起（支持新方式，旧方式标记废弃） | META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports |
| Spring Boot 3.x | 只支持 .imports 文件 |

spring-boot-autoconfigure 这个 jar 里内置了上百个自动配置类（DataSourceAutoConfiguration、WebMvcAutoConfiguration、RedisAutoConfiguration 等）。

### 4. 条件注解：决定"配不配"

自动配置类上带着各种 @Conditional，满足才生效：

| 注解 | 条件 |
|------|------|
| @ConditionalOnClass | 类路径上有某个类 |
| @ConditionalOnMissingClass | 类路径上没有某个类 |
| @ConditionalOnBean | 容器里有某个 Bean |
| @ConditionalOnMissingBean | 容器里没有某个 Bean（用户自定义优先的关键） |
| @ConditionalOnProperty | 配置文件里有某个属性且值匹配 |
| @ConditionalOnWebApplication | 是 Web 应用（Servlet 或 Reactive） |
| @ConditionalOnResource | 存在某个资源文件 |

典型示例（简化）：

```java
@AutoConfiguration
@ConditionalOnClass({DataSource.class, EmbeddedDatabaseType.class})
@EnableConfigurationProperties(DataSourceProperties.class)
public class DataSourceAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean          // 用户自己定义了 DataSource，这里就不创建
    public DataSource dataSource(DataSourceProperties props) { ... }
}
```

### 5. 配置属性绑定

```java
@ConfigurationProperties(prefix = "spring.datasource")
public class DataSourceProperties { private String url; private String username; ... }
```

application.yml 里的 spring.datasource.url 自动绑定到这个类，自动配置类再用它创建 Bean。

### 6. 起步依赖（Starter）

spring-boot-starter-web 这类"起步依赖"本身几乎没有代码，只是依赖聚合：

spring-boot-starter-web
├── spring-webmvc
├── spring-boot-starter-tomcat（内嵌 Tomcat）
├── spring-boot-starter-json（Jackson）
└── spring-boot-starter（核心 + 自动配置 + 日志）

依赖进来 → 类路径上有了某些类 → 条件注解满足 → 对应的自动配置生效，这就是"引入 starter 就能用"的原因。版本由 spring-boot-dependencies（BOM）统一管理，避免版本冲突。

### 7. 自定义 Starter

my-spring-boot-starter
├── MyServiceAutoConfiguration（@AutoConfiguration + 条件注解）
├── MyProperties（@ConfigurationProperties）
└── META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports

命名约定：官方是 spring-boot-starter-xxx，第三方是 xxx-spring-boot-starter。

### 8. 内嵌容器

spring-boot-starter-web 默认带内嵌 Tomcat，应用打成可执行 jar，java -jar 即可运行。

ServletWebServerFactoryAutoConfiguration 根据类路径选择 Tomcat、Jetty 或 Undertow，创建 WebServer。

启动时，Boot 把 DispatcherServlet 注册进内嵌容器（DispatcherServletAutoConfiguration），同时把容器里的 Filter、Servlet、Listener 类型的 Bean 也自动注册进去（通过 ServletContextInitializer 机制）。这是自动装配和过滤器之间的关键联系。

### 9. 启动流程概要

![Spring Boot 启动流程：SpringApplication.run() → 刷新容器 → 创建 Web 容器 → 实例化 Bean → 执行 Runner](assets/spring-08-startup.drawio.svg)

SpringApplication.run()
1. 创建 SpringApplication，推断应用类型（Servlet / Reactive / None）
2. 准备环境 Environment（加载 application.yml、命令行、系统属性）
3. 创建 ApplicationContext
4. refresh()：
   - 处理配置类（@ComponentScan、@Import → 自动装配在这里发生）
   - 注册 BeanPostProcessor
   - 创建内嵌 Web 容器并启动（onRefresh）
   - 实例化所有单例 Bean
5. 发布事件、执行 Runner（CommandLineRunner、ApplicationRunner）

## 五、过滤器（Filter）与拦截器（Interceptor）

### 1. 过滤器 Filter

来自 Servlet 规范（javax.servlet.Filter，Spring Boot 3 / Servlet 6 起是 jakarta.servlet.Filter），与 Spring 无关，由 Web 容器（Tomcat）管理和调用。

作用于所有进入容器的请求（可按 URL 模式配置），包括静态资源和非 Spring MVC 的请求。

在请求到达 DispatcherServlet 之前执行，也在响应离开之前执行。

```java
@Component
public class LogFilter implements Filter {
    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        // 请求前处理
        chain.doFilter(req, resp);      // 放行，调用链上的下一个
        // 响应后处理
    }
}
```

典型用途：字符编码、跨域（CORS）、认证鉴权（Spring Security 本质就是一条过滤器链）、请求日志、请求体包装（解决流只能读一次）、XSS 过滤、限流。

Spring Boot 里注册：@Component（自动注册）、@WebFilter + @ServletComponentScan、FilterRegistrationBean（可设置顺序、URL 范围，最灵活）。

### 2. 拦截器 Interceptor

属于 Spring MVC（HandlerInterceptor），由 Spring 容器管理，可以直接注入 Spring Bean。

只拦截进入 DispatcherServlet 的请求（Controller 方法调用前后，静态资源映射处理器处理的请求也可以拦截，视配置而定）。

能拿到处理器信息（handler，如 Controller 方法、注解），这是过滤器拿不到的。

```java
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse resp, Object handler) {
        // Controller 方法执行前；返回 false 则中断请求
        return true;
    }

    @Override
    public void postHandle(HttpServletRequest req, HttpServletResponse resp, Object handler, ModelAndView mv) {
        // Controller 方法执行后、视图渲染前（Controller 抛异常则不执行）
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse resp, Object handler, Exception ex) {
        // 整个请求完成后，无论是否异常（前提是 preHandle 返回过 true）
    }
}

@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor())
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/login");
    }
}
```

典型用途：登录校验、权限判断（结合自定义注解）、接口耗时统计、接口幂等或防重复提交、设置请求上下文（如把用户信息放进 ThreadLocal，并在 afterCompletion 清理）。

### 3. 两者对比

| 对比项 | 过滤器 Filter | 拦截器 Interceptor |
|--------|--------------|-------------------|
| 规范归属 | Servlet 规范 | Spring MVC |
| 管理者 | Web 容器（Tomcat） | Spring 容器 |
| 作用范围 | 容器内所有请求（含静态资源） | 进入 DispatcherServlet 的请求 |
| 执行时机 | DispatcherServlet 之前和之后 | Controller 方法前、后、完成时 |
| 能否获取 handler | 不能 | 能（知道将调用哪个 Controller 方法） |
| 能否修改请求 / 响应体 | 能，可包装 Request、Response | 一般不能直接替换，主要做判断和放行 |
| 能否注入 Spring Bean | 作为 Bean 注册时可以 | 可以 |
| 异常处理 | 抛出异常不会被 @ControllerAdvice 捕获 | Controller 里的异常可被 @ControllerAdvice 处理，拦截器自己 preHandle 抛出的异常也会交给 HandlerExceptionResolver |
| 粒度 | 粗（URL 级） | 细（可结合 handler 和注解） |
| 典型用途 | 编码、跨域、安全、日志、请求体包装 | 登录权限校验、耗时统计、上下文设置 |

### 4. 执行顺序

请求 → Filter1 前半 → Filter2 前半 → DispatcherServlet → Interceptor1.preHandle → Interceptor2.preHandle → Controller 方法 ← Interceptor2.postHandle ← Interceptor1.postHandle ← Interceptor2.afterCompletion ← Interceptor1.afterCompletion ← Filter2 后半 ← Filter1 后半 → 响应

规则：

Filter 和 Interceptor 都是洋葱模型：pre 按注册顺序，post 和 afterCompletion 按逆序。

某个拦截器 preHandle 返回 false：后面的拦截器和 Controller 不执行；已经执行过 preHandle 并返回 true 的拦截器，其 afterCompletion 仍会执行。

Filter 的顺序：FilterRegistrationBean.setOrder、@Order，数字越小越先执行。

### 5. 还有一个常被忽略的"第三层"：AOP

Filter → Interceptor → （进入 Controller）→ AOP 切面 → 业务方法

![Filter / Interceptor / AOP 洋葱模型：由外到内的拦截层次](assets/spring-06-filter-interceptor-aop.drawio.svg)

三者拦截的层次不同：

| 拦截对象 | 粒度 |
|----------|------|
| Filter | HTTP 请求（Servlet 层） | 请求 |
| Interceptor | Controller 方法调用（MVC 层） | 处理器 |
| AOP | 任意 Spring Bean 的方法（含 Service、DAO，不限于 Web） | 方法 |

选择原则：与 Web 请求强相关、需要改写请求响应的用 Filter；需要结合 Controller 信息做判断的用 Interceptor；与 Web 无关的横切逻辑（事务、日志、缓存）用 AOP。

## 六、知识点之间的关联：把它们串起来

### 1. 一次启动里它们怎么协作

java -jar app.jar

↓
SpringApplication.run（Spring Boot）

↓
创建 ApplicationContext（Spring IoC）

↓ 处理配置类

@ComponentScan 扫描 Controller、Service、Filter、Interceptor 配置等

@EnableAutoConfiguration 自动装配：
- WebMvcAutoConfiguration → 注册 HandlerMapping、HandlerAdapter、消息转换器、WebMvcConfigurer 的钩子
- DispatcherServletAutoConfiguration → 创建 DispatcherServlet
- ServletWebServerFactoryAutoConfiguration → 内嵌 Tomcat
- AopAutoConfiguration → 开启 AOP 自动代理
- TransactionAutoConfiguration → 事务管理

↓
创建并启动内嵌 Tomcat

↓
把 DispatcherServlet 和容器中的 Filter Bean 注册进 Tomcat

↓
Web 服务就绪，等待请求

关系总结：

Spring Boot 自动装配 → 把 Spring MVC 的组件（DispatcherServlet、各种解析器和转换器）自动配置好。

Spring MVC 的拦截器 → 通过 WebMvcConfigurer（Boot 保留的扩展点）注册，最终交给 HandlerMapping 组装成拦截器链。

过滤器 → 作为 Bean 被 Boot 发现，注册到内嵌 Tomcat 的过滤器链。

AOP → 由 Boot 自动开启，作用在 Spring 管理的 Bean 上，包括 Controller。

### 2. 一个请求的完整旅程

![请求完整旅程：客户端 → Tomcat → Filter → DispatcherServlet → Controller → 响应](assets/spring-07-request-journey.drawio.svg)

客户端请求

↓
Tomcat 接收（Connector → 线程池分配线程）

↓
Filter 链（编码、跨域、Spring Security 过滤器链……）

↓
DispatcherServlet

↓
HandlerMapping 找到 Controller 方法，组装拦截器链

↓
Interceptor.preHandle

↓
HandlerAdapter：参数解析（@RequestBody 用 Jackson 转对象）

↓
AOP 代理（事务、日志、权限注解等）→ Controller → Service → DAO

↓
返回值处理（@ResponseBody 用 Jackson 转 JSON）

↓
Interceptor.postHandle → afterCompletion

↓
Filter 链后半段

↓
响应返回客户端

异常处理路径：Controller 或 Service 抛异常 → HandlerExceptionResolver（@ControllerAdvice + @ExceptionHandler）→ 统一返回错误响应；Filter 中抛出的异常不走这条路径，需要在 Filter 内自行处理，或借助 Boot 的 BasicErrorController 兜底。

### 3. 常见问题（把知识点串起来考）

| 问题 | 答案要点 |
|------|----------|
| Filter 能注入 Spring Bean 吗 | 通过 @Component 或 FilterRegistrationBean 注册的 Filter 是 Spring Bean 可以注入；用 @WebFilter 注册的由容器创建，需要配合 @ServletComponentScan，注入情况要留意 |
| 为什么拦截器里注入 Bean 是 null | 用 new AuthInterceptor() 创建的对象不受 Spring 管理，要把拦截器声明为 Bean 再注册，或在配置类里注入后传入 |
| Spring Security 在哪一层 | Filter 层（DelegatingFilterProxy / FilterChainProxy），所以鉴权发生在 DispatcherServlet 之前 |
| 全局异常处理能捕获 Filter 里的异常吗 | 不能，因为 Filter 在 DispatcherServlet 之外 |
| Controller 的参数为什么能直接拿到 JSON 对象 | RequestResponseBodyMethodProcessor + HttpMessageConverter（Jackson），由 Boot 自动配置 |
| 想自定义 MVC 配置怎么做 | 实现 WebMvcConfigurer，不要加 @EnableWebMvc（加了会让 Boot 的 MVC 自动配置失效） |
| 自己定义的 Bean 和自动配置冲突 | 自动配置用 @ConditionalOnMissingBean，用户的 Bean 优先；可用 exclude 排除某个自动配置 |
| 怎么知道哪些自动配置生效了 | 启动加 --debug，或 Actuator 的 conditions 端点，会输出条件评估报告（Positive matches、Negative matches） |
| 请求体只能读一次怎么办 | 在 Filter 里用 HttpServletRequestWrapper 包装并缓存请求体，因为拦截器拿到的是 Filter 传下来的 Request |
| 为什么 @Transactional 加在 Controller 上不一定有效 | 取决于事务注解是否被 AOP 代理处理，且要走代理调用；通常建议放在 Service 层 |

### 4. 版本差异提醒

| 点 | 变化 |
|----|------|
| Spring Boot 3.x | 基于 Spring Framework 6，要求 JDK 17+，包名从 javax.* 改为 jakarta.*（Servlet、Validation、Persistence 等），升级时代码里的 import 要同步改 |
| 自动配置清单 | spring.factories → AutoConfiguration.imports |
| 循环依赖 | Boot 2.6 起默认禁止 |
| 路径匹配 | Boot 2.6 起默认 PathPatternParser，与旧的 AntPathMatcher 在个别路径写法上有差异 |
| 响应式 | 另有 Spring WebFlux（基于 Reactor，非 Servlet），其中过滤器是 WebFilter，拦截思路不同，这里讲的是 Servlet 栈的 Spring MVC |

## 七、一句话总结

Spring 提供 IoC（对象创建与依赖注入，Bean 生命周期里 BeanPostProcessor 在初始化后生成 AOP 代理，三级缓存解决单例循环依赖）和 AOP；Spring MVC 建立在其上，以 DispatcherServlet 为前端控制器，通过 HandlerMapping、HandlerAdapter、参数解析器和消息转换器处理请求，拦截器（HandlerInterceptor，preHandle、postHandle、afterCompletion）在 Controller 调用前后生效；Spring Boot 通过 @EnableAutoConfiguration 读取各 jar 中的自动配置清单，用 @ConditionalOnClass、@ConditionalOnMissingBean 等条件注解按需注册 Bean，加上 Starter 依赖聚合和内嵌 Tomcat，自动把 MVC、DispatcherServlet、AOP 和事务配置好；过滤器属于 Servlet 规范、由 Tomcat 管理，在 DispatcherServlet 之前后执行（Spring Security 即基于它），拦截器属于 Spring MVC、能拿到处理器信息，AOP 则作用于任意 Bean 的方法，三者构成"Filter → Interceptor → AOP"由外到内的拦截层次，一个请求依次穿过它们到达业务代码，再原路返回。
