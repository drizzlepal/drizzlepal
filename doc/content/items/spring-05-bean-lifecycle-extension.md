# Bean 生命周期与扩展点：从实例化到销毁的全部挂载位置

> 标签：Spring、Bean 生命周期、BeanPostProcessor、FactoryBean、Aware、扩展点

Spring 容器启动时，`refresh()` 里的一连串 `invokeBeanFactoryPostProcessors()` → `registerBeanPostProcessors()` → `finishBeanFactoryInitialization()`，把每个 Bean 从 `BeanDefinition` 变成可用实例，再到销毁。中间每一个钩子都藏着框架核心能力的实现入口：`@Autowired`、`@Transactional`、`@Async`、`@ConfigurationProperties`、甚至第三方库的自动装配。这篇把生命周期的每一站、每类扩展点的职责边界、以及最容易踩坑的**代理生成时机**拎清楚。

---

## 一、生命周期全景：两类后置处理器分工不同

```text
BeanDefinition 就绪
  → BeanFactoryPostProcessor（操作 BeanDefinition，还没实例）
  → 实例化（构造器 / 工厂方法 / FactoryBean.getObject()）
  → 属性填充（@Autowired / @Value / 构造器注入）
  → Aware 回调（BeanNameAware / ApplicationContextAware …）
  → BeanPostProcessor.postProcessBeforeInitialization（此时还没有 AOP 代理）
  → 初始化（@PostConstruct → InitializingBean.afterPropertiesSet → init-method）
  → BeanPostProcessor.postProcessAfterInitialization（AOP 代理在这里生成）
  → 使用（暴露给依赖方 / SmartInitializingSingleton 回调）
  → 销毁（@PreDestroy → DisposableBean.destroy → destroy-method）
```

**核心分工**：

| 扩展点 | 操作对象 | 生命周期阶段 | 典型实现 |
|--------|----------|--------------|----------|
| `BeanFactoryPostProcessor` | `BeanDefinition`（元数据） | 实例化**前** | `ConfigurationClassPostProcessor`（解析 `@Configuration`）、`PropertySourcesPlaceholderConfigurer`（`${…}` 占位符）、自定义扫描器 |
| `BeanPostProcessor` | **Bean 实例** | 初始化**前/后** | `AutowiredAnnotationBeanPostProcessor`、`CommonAnnotationBeanPostProcessor`（`@PostConstruct`/`@PreDestroy`）、`AsyncAnnotationBeanPostProcessor`、**`AnnotationAwareAspectJAutoProxyCreator`（AOP 代理）**、`CacheAnnotationBeanPostProcessor` |

**一眼看穿的规律**：所有“运行时对实例动手脚”的（注入、代理、校验、缓存），全是 `BeanPostProcessor`；所有“启动时改元数据”的（扫描、占位符、条件注册），全是 `BeanFactoryPostProcessor`。

---

## 二、BeanFactoryPostProcessor：元数据阶段的“立法者”

```java
public interface BeanFactoryPostProcessor {
    void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException;
}
```

**只能改 `BeanDefinition`**，拿不到实例。常见实现：

### 1. ConfigurationClassPostProcessor：`@Configuration` 类解析器

- 入口：`postProcessBeanFactory()` → `processConfigBeanDefinitions()`。
- 解析 `@ComponentScan`、`@Import`、`@Bean`、`@Conditional`。
- `@Bean` 方法会被转成 `ConfigurationClassBeanDefinition`，**方法本身不执行**，只登记元数据，实例化留给后续 `FactoryBean` 或工厂方法。

### 2. PropertySourcesPlaceholderConfigurer：`${…}` 占位符解析

- 实现 `BeanFactoryPostProcessor` + `PriorityOrdered`（优先执行）。
- 遍历所有 `BeanDefinition` 的属性值、`constructorArgumentValues`，用 `PropertyResolver` 替换占位符。
- **注意**：只处理 `String` 类型属性；`@Value("${x}")` 注入 `int` 时，先替换成字符串，再由类型转换器转 `int`。

### 3. 自定义：动态注册 BeanDefinition

```java
@Component
public class DynamicRegistry implements BeanFactoryPostProcessor {
    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory bf) {
        GenericBeanDefinition bd = new GenericBeanDefinition();
        bd.setBeanClass(MyService.class);
        bd.setScope(BeanDefinition.SCOPE_SINGLETON);
        bf.registerBeanDefinition("myService", bd);
    }
}
```

**坑**：`BeanFactoryPostProcessor` 里**不能**注入其他 Bean（容器还没实例化），也不能用 `@Autowired`。要用 `BeanFactoryAware` 拿 `beanFactory` 再 `getBean()`，但此时目标 Bean 可能还没注册 → 死锁。只能操作 `BeanDefinition`。

---

## 三、BeanPostProcessor：实例阶段的“修饰者”

```java
public interface BeanPostProcessor {
    Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException;
    Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException;
}
```

两个切点：
- **Before**：初始化回调（`@PostConstruct`、`afterPropertiesSet`、`init-method`）**之前**。此时 Bean 已注入依赖，**但还没被 AOP 代理包裹**。
- **After**：初始化完成**之后**。**AOP 代理就是在这里生成的** —— 这也是为什么 `@PostConstruct` 里拿不到代理对象（`AopContext.currentProxy()` 为 null）。

### 关键实现及执行顺序

`registerBeanPostProcessors()` 里按 `PriorityOrdered` → `Ordered` → 无序排序，**数值小先执行**：

| 处理器 | Order | 作用 | 关键点 |
|--------|-------|------|--------|
| `AutowiredAnnotationBeanPostProcessor` | `Ordered.HIGHEST_PRECEDENCE + 1` | 处理 `@Autowired`/`@Value`/`@Inject` | `postProcessProperties()` 注入，**不是** `postProcessBeforeInitialization` |
| `CommonAnnotationBeanPostProcessor` | `Ordered.HIGHEST_PRECEDENCE + 2` | `@PostConstruct`/`@PreDestroy`/`@Resource` | Before 里执行 `@PostConstruct` |
| `AnnotationAwareAspectJAutoProxyCreator` | `Ordered.HIGHEST_PRECEDENCE + 3` | **AOP 代理创建** | After 里 `wrapIfNecessary()` 生成代理 |
| `AsyncAnnotationBeanPostProcessor` | `Ordered.LOWEST_PRECEDENCE - 1` | `@Async` 代理 | After 里建代理，代理内部委托 `AsyncExecutionInterceptor` |
| `CacheAnnotationBeanPostProcessor` | 无序（靠后） | `@Cacheable`/`@CachePut` 代理 | 同理 After 里建代理 |
| `MethodValidationPostProcessor` | 无序（靠后） | `@Validated` 方法参数校验 | After 里建代理，委托 `MethodValidationInterceptor` |

**顺序推论**：
- `@Autowired` 注入发生在 **Before 之前**（`postProcessProperties` 是 `InstantiationAwareBeanPostProcessor` 方法，在属性填充阶段调用）。
- `@PostConstruct` 执行时，**还没有 AOP 代理** → 里面调用同类其他 `@Transactional` 方法**不生效**。
- 代理生成后，后续 BPP 拿到的已经是**代理对象** → `@Async`、`@Cacheable` 等代理能嵌套在 AOP 代理外层（洋葱模型）。

---

## 四、FactoryBean：把“造对象”委托给你

```java
public interface FactoryBean<T> {
    T getObject() throws Exception;
    Class<?> getObjectType();
    boolean isSingleton();
}
```

- 容器看到 `FactoryBean` 类型的 BeanDefinition，**不直接实例化它**，而是调 `getObject()` 拿真实对象注入给依赖方。
- `getObjectType()` 返回**注入类型**（泛型擦除后的类），决定依赖方注入什么类型。若返回 `null`，容器回退到 `FactoryBean` 本身类型。
- `isSingleton()` 决定是否缓存：`true` → 单例缓存 `getObject()` 结果；`false` → 每次注入都调 `getObject()`。

### 典型场景

```java
@Component
public class DataSourceFactoryBean implements FactoryBean<DataSource> {
    @Override
    public DataSource getObject() {
        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl("jdbc:mysql://...");
        return ds;
    }
    @Override public Class<?> getObjectType() { return DataSource.class; }
    @Override public boolean isSingleton() { return true; }
}
```

**坑**：
- `FactoryBean` 自身也是 Bean，**也会走完整生命周期**（包括 BPP 前后置处理）。若 `FactoryBean` 本身需要注入依赖，得在 `getObject()` 前完成注入。
- `getObject()` 抛异常 → 容器启动失败；若想延迟报错，用 `LazyInitTargetSource` 包装或改 `@Lazy`。

---

## 五、初始化回调三件套：顺序固定

```text
@PostConstruct 方法
  → InitializingBean.afterPropertiesSet()
  → @Bean(initMethod = "init") / <bean init-method="init">
```

**CommonAnnotationBeanPostProcessor.postProcessBeforeInitialization()** 里按此顺序调用。三者可共存，**全执行**，不互斥。

### 为什么要三种？

| 方式 | 优点 | 缺点 |
|------|------|------|
| `@PostConstruct` | JSR-250 标准，不依赖 Spring 接口，测试友好 | 需 `jakarta.annotation-api` 依赖 |
| `InitializingBean` | 纯 Spring，老版本兼容 | 耦合 Spring 接口，测试需 Mock |
| `initMethod` | XML/配置类声明，不侵入业务代码 | 重构时方法名易改错，无编译检查 |

**建议**：新代码首选 `@PostConstruct`；遗留 XML/配置类用 `initMethod`；别再写 `implements InitializingBean`。

---

## 六、Aware 接口族：把容器基础设施注入进 Bean

所有 `*Aware` 接口都是**标记接口**，对应的 `BeanPostProcessor` 在实例化后、初始化前回调 `setXxx()`：

| Aware 接口 | 注入内容 | 处理器 | 典型用途 |
|------------|----------|--------|----------|
| `BeanNameAware` | Bean 名称 | `ApplicationContextAwareProcessor` | 日志、Metrics 标签 |
| `BeanFactoryAware` | `ConfigurableListableBeanFactory` | 同上 | 手动 `getBean()`、动态注册 |
| `ApplicationContextAware` | `ApplicationContext` | 同上 | 发布事件、获取资源、查 Bean |
| `EnvironmentAware` | `Environment` | 同上 | 读配置、Profile 判断 |
| `EmbeddedValueResolverAware` | `StringValueResolver` | 同上 | 手动解析 `${…}`/`#{…}` |
| `ResourceLoaderAware` | `ResourceLoader` | 同上 | 加载 classpath/文件资源 |
| `MessageSourceAware` | `MessageSource` | 同上 | 国际化消息 |
| `ApplicationEventPublisherAware` | `ApplicationEventPublisher` | 同上 | 发布事件 |

**坑**：
- `BeanFactoryAware` 注入的是 `ConfigurableListableBeanFactory`，**不是** `ApplicationContext`。若需发布事件、加载资源，得用 `ApplicationContextAware`。
- `Aware` 回调在 **BeforeInitialization 之前**，此时 Bean 依赖已注入，**但 AOP 代理还没生成** → `Aware` 里拿到的 `this` 是原始对象。

---

## 七、MergedBeanDefinitionPostProcessor：合并后、实例化前

```java
public interface MergedBeanDefinitionPostProcessor extends BeanPostProcessor {
    void postProcessMergedBeanDefinition(RootBeanDefinition beanDefinition, Class<?> beanType, String beanName);
}
```

- 在**父子 BeanDefinition 合并后、实例化前**调用。
- 处理 `@Bean` 方法合并、`@Lookup` 方法替换、`@Autowired` 构造器参数解析。

```java
@Bean
public MyService myService() { return new MyService(); } // 父
@Bean
public MyService myServiceOverride() { return new MyServiceV2(); } // 子，同名覆盖
```

合并后只保留子定义。`MergedBeanDefinitionPostProcessor` 能看到最终合并结果。

**自定义场景**：动态修改合并后的 `RootBeanDefinition`（如根据条件换实现类、注入额外构造器参数）。

---

## 八、SmartInitializingSingleton：所有单例就绪后的回调

```java
public interface SmartInitializingSingleton {
    void afterSingletonsInstantiated();
}
```

- `finishBeanFactoryInitialization()` 结束前调用，**所有非懒加载单例已完全初始化完毕**（包括 AOP 代理）。
- 适合：**启动预热**、**注册运行时钩子**、**发布“容器就绪”事件**。

```java
@Component
public class WarmupRunner implements SmartInitializingSingleton {
    @Override
    public void afterSingletonsInstantiated() {
        // 此时所有 @Service/@Component 都已就绪，可安全调用
        searchService.rebuildIndex();
        cacheService.preloadHotKeys();
    }
}
```

**注意**：别在里面做耗时阻塞操作（会拖慢启动），或依赖尚未初始化的懒加载 Bean。

---

## 九、销毁回调：对称的三件套

```text
@PreDestroy 方法
  → DisposableBean.destroy()
  → @Bean(destroyMethod = "close") / <bean destroy-method="close">
```

`CommonAnnotationBeanPostProcessor` 注册 `DestructionCallback` 到 `DisposableBeanAdapter`，容器关闭时按**逆序**销毁（先创建的后销毁）。

**坑**：
- 原型 Bean（`@Scope("prototype")`）**不走容器销毁**，`@PreDestroy`/`DisposableBean` 都不调用。原型 Bean 销毁由调用方负责。
- `destroyMethod="inferred"`（默认）会自动推断 `close()`/`shutdown()`；显式 `destroyMethod=""` 可禁用推断。

---

## 十、代理生成时机深挖：AnnotationAwareAspectJAutoProxyCreator

这是全文最关键的一点：**AOP 代理在 `BeanPostProcessor.postProcessAfterInitialization()` 里生成**。

### 入口流程

```java
// AbstractAutoProxyCreator implements SmartInstantiationAwareBeanPostProcessor
@Override
public Object postProcessAfterInitialization(Object bean, String beanName) {
    if (bean != null) {
        Object cacheKey = getCacheKey(bean.getClass(), beanName);
        if (!this.earlyProxyReferences.contains(cacheKey)) {
            return wrapIfNecessary(bean, beanName, cacheKey);
        }
    }
    return bean;
}

protected Object wrapIfNecessary(Object bean, String beanName, Object cacheKey) {
    // 1. 找候选 Advisor（切点匹配）
    List<Advisor> advisors = findCandidateAdvisors();
    // 2. 筛选匹配当前 Bean 的 Advisor
    List<Advisor> matched = advisors.stream()
        .filter(a -> a.getPointcut().matches(bean.getClass()))
        .toList();
    if (matched.isEmpty()) {
        return bean; // 无切点匹配，返原对象
    }
    // 3. 创建代理
    return createProxy(bean.getClass(), beanName, matched);
}
```

### 关键细节

1. **切点匹配**：`Pointcut.matches(Class<?>)` 先匹配类，再匹配方法。`execution(* com..service..*.*(..))` 这种类级表达式在类加载时就能判定；方法级表达式延迟到调用时。
2. **代理类型**：同 `DefaultAopProxyFactory`，`proxyTargetClass` 决定 JDK/CGLIB。
3. **暴露代理给依赖方**：循环依赖时，`getEarlyBeanReference()` 返回**早期代理引用**：

```java
// SmartInstantiationAwareBeanPostProcessor
@Override
public Object getEarlyBeanReference(Object bean, String beanName) {
    return wrapIfNecessary(bean, beanName, beanName); // 提前建代理
}
```

- A 依赖 B，B 依赖 A → A 实例化 → `getEarlyBeanReference` 建代理 → 暴露给 B → B 注入 A 的代理 → B 完成 → A 完成后置处理（再次建代理，但缓存复用）。
- **结果**：循环依赖里注入的是**代理对象**，`@Transactional` 生效。

### TransactionInterceptor 不是 BeanPostProcessor

`TransactionInterceptor` 实现 `MethodInterceptor`，**不在 BPP 链里**。它是 `TransactionAttributeSourceAdvisor` 的 `Advice`，被 `AnnotationAwareAspectJAutoProxyCreator` 织入代理的拦截器链中：

```text
代理对象
  → Advisor 1 (Logging) → MethodInterceptor
  → Advisor 2 (Metrics) → MethodInterceptor
  → ...
  → TransactionAttributeSourceAdvisor → TransactionInterceptor (order = MAX_VALUE - 1)
  → 目标方法
```

**order = Integer.MAX_VALUE - 1** 意味着事务拦截器**最后执行，离目标方法最近** → 事务边界最内层。

---

## 十一、验证用的最小实验代码

```java
@SpringBootTest
class BeanLifecycleTest {

    @Autowired ConfigurableApplicationContext context;

    @Test
    void proxyGeneratedInAfterInitialization() {
        // @PostConstruct 里 AopContext.currentProxy() 为 null
        // AfterInitialization 后能拿到代理
        TestBean bean = context.getBean(TestBean.class);
        assertNotNull(AopContext.currentProxy()); // 需 expose-proxy=true
    }

    @Test
    void factoryBeanGetObjectTypeDeterminesInjectionType() {
        // FactoryBean.getObjectType() 返回接口，注入点类型为接口
        DataSource ds = context.getBean(DataSource.class);
        assertTrue(ds instanceof HikariDataSource);
    }

    @Test
    void mergedBeanDefinitionPostProcessorSeesMerged() {
        // 父子 BeanDefinition 合并后，子覆盖父
        MyService svc = context.getBean(MyService.class);
        assertTrue(svc instanceof MyServiceV2);
    }

    @Test
    void smartInitializingSingletonRunsAfterAllSingletons() {
        // 所有单例就绪后回调
        WarmupRunner runner = context.getBean(WarmupRunner.class);
        assertTrue(runner.isWarmedUp());
    }

    @Test
    void prototypeNoDestroyCallback() {
        PrototypeBean p1 = context.getBean(PrototypeBean.class);
        PrototypeBean p2 = context.getBean(PrototypeBean.class);
        assertNotSame(p1, p2);
        // 关闭上下文，@PreDestroy 不调用
        context.close();
        // 验证需在单独测试里用 ApplicationListener 监听 ContextClosedEvent
    }
}
```

---

## 十二、排查清单：扩展点不生效时按顺序查

1. **`BeanFactoryPostProcessor` 不生效** → 是否实现了 `PriorityOrdered`/`Ordered`？是否被 `@ComponentScan` 扫到？是否在 `META-INF/spring.factories` / `AutoConfiguration.imports` 注册？
2. **`BeanPostProcessor` 顺序不对** → 检查 `getOrder()` 返回值；同 Order 按定义顺序，`@ComponentScan` 扫描顺序不稳定，显式 `@Order` 更靠谱。
3. **`@PostConstruct` 里事务不生效** → 代理在 After 生成，Before 里拿不到代理。改 `@EventListener(ApplicationReadyEvent.class)` 或 `SmartInitializingSingleton`。
4. **`FactoryBean` 注入类型不对** → 检查 `getObjectType()` 返回值；泛型擦除时显式返回接口 `Class`。
5. **`Aware` 注入为 null** → 对应的 `Aware` 处理器是否注册？（`ApplicationContextAwareProcessor` 默认注册，自定义 `BeanFactory` 需手动加）。
6. **销毁回调不调用** → 是否原型 Bean？是否 `destroyMethod=""` 禁用？容器是否正常关闭（`ConfigurableApplicationContext.close()`）？

---

![Bean 生命周期完整扩展点](assets/spring-05-bean-lifecycle.svg)

![BeanPostProcessor 代理生成时机与顺序](assets/spring-05-postprocessor-proxy.svg)

---

_Spring 系列 05｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_