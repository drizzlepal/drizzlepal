# Bean 生命周期与扩展点：从实例化到销毁的全部挂载位置

> 标签：Spring、Bean 生命周期、BeanPostProcessor、FactoryBean、Aware、扩展点

Spring 容器启动时，`refresh()` 里的 `invokeBeanFactoryPostProcessors()` → `registerBeanPostProcessors()` → `finishBeanFactoryInitialization()` 一串调用，把每个 Bean 从 `BeanDefinition` 变成可用实例，用完再销毁。`@Autowired`、`@Transactional`、`@Async`、`@ConfigurationProperties`、甚至第三方库的自动装配，全都挂在这条链的不同位置上。

钩子的名字好记，难的是判断每个钩子执行时容器处在什么状态：哪些 Bean 已经存在，代理生成了没有，此刻能不能安全地 `getBean`。下面按执行顺序走一遍，重点放在谁在什么时候做什么，以及代理生成那一步为什么决定了后面很多问题的答案。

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

这两族接口的差别不在名字，在它们手里拿到什么。`BeanFactoryPostProcessor` 拿到的是 `BeanFactory`，能改的只有 `BeanDefinition`，碰不到实例，因为容器这时还没创建它们。`BeanPostProcessor` 拿到的是刚创建出来的 Bean 实例，只能在实例上动手。

| 扩展点 | 操作对象 | 生命周期阶段 | 典型实现 |
|--------|----------|--------------|----------|
| `BeanFactoryPostProcessor` | `BeanDefinition`（元数据） | 实例化**前** | `ConfigurationClassPostProcessor`（解析 `@Configuration`）、`PropertySourcesPlaceholderConfigurer`（`${…}` 占位符）、自定义扫描器 |
| `BeanPostProcessor` | **Bean 实例** | 初始化**前/后** | `AutowiredAnnotationBeanPostProcessor`、`CommonAnnotationBeanPostProcessor`（`@PostConstruct`/`@PreDestroy`）、`AsyncAnnotationBeanPostProcessor`、**`AnnotationAwareAspectJAutoProxyCreator`（AOP 代理）**、`CacheAnnotationBeanPostProcessor` |

分界其实很干净。运行时对实例动手脚的，注入、代理、校验、缓存，都是 `BeanPostProcessor`；启动时改元数据的，扫描、占位符、条件注册，都是 `BeanFactoryPostProcessor`。选错的情况并不少见：想在启动阶段按条件注册一个 Bean，却写了 `BeanPostProcessor`，结果它自己被实例化得太晚，该赶上的时机全错过了。

---

## 二、BeanFactoryPostProcessor：元数据阶段的“立法者”

```java
public interface BeanFactoryPostProcessor {
    void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException;
}
```

接口只有一个方法，参数是 `ConfigurableListableBeanFactory`。下面三个实现分别代表一种典型用法，前两个框架自带。

### 1. ConfigurationClassPostProcessor：`@Configuration` 类解析器

入口是 `postProcessBeanFactory()` → `processConfigBeanDefinitions()`，负责解析 `@ComponentScan`、`@Import`、`@Bean`、`@Conditional`。`@Bean` 方法在这一步被转成 `ConfigurationClassBeanDefinition`，方法体本身不执行，只登记元数据，真正的实例化留给后面的工厂方法调用。

这解释了一个容易困惑的现象：`@Bean` 方法里打断点，在 `BeanFactoryPostProcessor` 执行期间断不下来。那时容器只是知道了“有这么个方法可以产出这个 Bean”，还没打算调它。

### 2. PropertySourcesPlaceholderConfigurer：`${…}` 占位符解析

它同时实现 `BeanFactoryPostProcessor` 和 `PriorityOrdered`，所以排在最前面执行。做的事是遍历所有 `BeanDefinition` 的属性值和 `constructorArgumentValues`，用 `PropertyResolver` 把 `${…}` 换成实际值。

有个细节容易忽略：它只替换 `String` 类型的属性值。`@Value("${x}")` 注入 `int` 时，先替换成字符串，再由类型转换器转成 `int`，两步不是一次完成的。所以占位符解析失败报的是字符串层面的事，类型转换失败是另一条报错路径。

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

这段代码在启动阶段把 `myService` 注册进容器，适合条件装配和插件式扩展。坑在于它自己不是普通 Bean：`BeanFactoryPostProcessor` 不参与常规依赖注入，`@Autowired` 在它里面拿不到东西，因为所有普通 Bean 都还没实例化。想通过 `BeanFactoryAware` 拿 `beanFactory` 再 `getBean()` 也不是不行，但那个调用会提前触发目标 Bean 的创建，一旦目标又依赖别的后置处理器，就会卡在注册流程里，严重时是死锁。稳妥做法是只操作 `BeanDefinition`，把实例化的活留给容器。

---

## 三、BeanPostProcessor：实例阶段的“修饰者”

```java
public interface BeanPostProcessor {
    Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException;
    Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException;
}
```

两个方法对应初始化前后的两个切点。

`postProcessBeforeInitialization` 在初始化回调（`@PostConstruct`、`afterPropertiesSet`、`init-method`）之前触发。此时依赖已经注入完毕，Bean 还是原始对象，没有被 AOP 代理包裹。`postProcessAfterInitialization` 在初始化之后触发，AOP 代理就在这里生成。

这个先后关系解释了一类很常见的困惑：`@PostConstruct` 里调本类的 `@Transactional` 方法不生效，`AopContext.currentProxy()` 返回 null。注解没写错，问题在于那时壳还不存在。

### 关键实现及执行顺序

`registerBeanPostProcessors()` 按 `PriorityOrdered` → `Ordered` → 无序三档排序，同一档内数值小的先执行。

| 处理器 | Order | 作用 | 关键点 |
|--------|-------|------|--------|
| `AutowiredAnnotationBeanPostProcessor` | `Ordered.HIGHEST_PRECEDENCE + 1` | 处理 `@Autowired`/`@Value`/`@Inject` | `postProcessProperties()` 注入，**不是** `postProcessBeforeInitialization` |
| `CommonAnnotationBeanPostProcessor` | `Ordered.HIGHEST_PRECEDENCE + 2` | `@PostConstruct`/`@PreDestroy`/`@Resource` | Before 里执行 `@PostConstruct` |
| `AnnotationAwareAspectJAutoProxyCreator` | `Ordered.HIGHEST_PRECEDENCE + 3` | **AOP 代理创建** | After 里 `wrapIfNecessary()` 生成代理 |
| `AsyncAnnotationBeanPostProcessor` | `Ordered.LOWEST_PRECEDENCE - 1` | `@Async` 代理 | After 里建代理，代理内部委托 `AsyncExecutionInterceptor` |
| `CacheAnnotationBeanPostProcessor` | 无序（靠后） | `@Cacheable`/`@CachePut` 代理 | 同理 After 里建代理 |
| `MethodValidationPostProcessor` | 无序（靠后） | `@Validated` 方法参数校验 | After 里建代理，委托 `MethodValidationInterceptor` |

按这张表的顺序读，三个位置决定了三件事。

`@Autowired` 的注入发生在 Before 之前。它走的是 `postProcessProperties`，属于 `InstantiationAwareBeanPostProcessor` 的方法，在属性填充阶段就被调用，根本没等到初始化。所以进 `@PostConstruct` 时字段一定是齐的。

`CommonAnnotationBeanPostProcessor` 排在 `AnnotationAwareAspectJAutoProxyCreator` 前面，意味着 `@PostConstruct` 里调用同类其他 `@Transactional` 方法时，代理还没有生成，事务不会开，也不会有任何报错。

代理生成之后，排在后面的 BPP 拿到的已经是代理对象。`@Async`、`@Cacheable` 的代理因此套在 AOP 代理外层，一次调用要穿过几层壳，顺序由各自的 Order 决定。

---

## 四、FactoryBean：把“造对象”委托给你

```java
public interface FactoryBean<T> {
    T getObject() throws Exception;
    Class<?> getObjectType();
    boolean isSingleton();
}
```

容器看到 `FactoryBean` 类型的 `BeanDefinition`，不会把它本身当 Bean 暴露给依赖方，而是调 `getObject()` 拿真实对象注入。`getObjectType()` 返回的是注入类型，泛型擦除后拿不到具体类型时，按接口注入就会失败，显式返回接口的 `Class` 最稳；返回 `null` 则回退到 `FactoryBean` 自身的类型。`isSingleton()` 决定缓存策略：`true` 时结果进单例缓存，`false` 时每次注入都重新调一次 `getObject()`。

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

两个坑值得记一下。`FactoryBean` 自身也是 Bean，会走完整的生命周期，包括 BPP 的前后置处理；如果它自己需要注入依赖，注入必须发生在 `getObject()` 被调用之前，否则 `getObject()` 里用到的字段还是 null。另一个是 `getObject()` 抛异常会直接让容器启动失败，想推迟到首次使用时再报错，得用 `LazyInitTargetSource` 包一层，或者加 `@Lazy`。

---

## 五、初始化回调三件套：顺序固定

```text
@PostConstruct 方法
  → InitializingBean.afterPropertiesSet()
  → @Bean(initMethod = "init") / <bean init-method="init">
```

三个回调都由 `CommonAnnotationBeanPostProcessor.postProcessBeforeInitialization()` 按这个顺序调用。它们可以共存，全部执行，互不排斥，所以同一个 Bean 上写三种也不会只跑一种。

### 为什么要三种？

| 方式 | 优点 | 缺点 |
|------|------|------|
| `@PostConstruct` | JSR-250 标准，不依赖 Spring 接口，测试友好 | 需 `jakarta.annotation-api` 依赖 |
| `InitializingBean` | 纯 Spring，老版本兼容 | 耦合 Spring 接口，测试需 Mock |
| `initMethod` | XML/配置类声明，不侵入业务代码 | 重构时方法名易改错，无编译检查 |

能力上三种差别不大，差别在侵入性和可测性。`@PostConstruct` 是 JSR-250 标准，业务类不绑 Spring 接口，单测里可以直接 new 出来调。`InitializingBean` 老项目兼容性好，代价是类上多了个框架接口，测试得 Mock。`initMethod` 让业务代码保持干净，代价是方法名改了编译器不会提醒，上线才发现回调没跑。

新代码首选 `@PostConstruct`；遗留的 XML 配置继续用 `initMethod`；`implements InitializingBean` 除了框架内部实现，业务里没必要再写。

---

## 六、Aware 接口族：把容器基础设施注入进 Bean

`*Aware` 接口本身都是标记接口，没有方法。真正干活的是 `ApplicationContextAwareProcessor` 这类后置处理器，它在实例化之后、初始化之前回调对应的 `setXxx()`。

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

两处容易出问题。`BeanFactoryAware` 注入的是 `ConfigurableListableBeanFactory`，不是 `ApplicationContext`，想发布事件、加载资源得改用 `ApplicationContextAware`；如果注入结果是 null，多半是处理器没注册，自定义 `BeanFactory` 时 `ApplicationContextAwareProcessor` 不会自动加。另一个是时机：Aware 回调发生在 BeforeInitialization 之前，代理还没生成，回调里拿到的 `this` 是原始对象，把它存起来传给别处，传出去的就是没有切面能力的引用。

---

## 七、MergedBeanDefinitionPostProcessor：合并后、实例化前

```java
public interface MergedBeanDefinitionPostProcessor extends BeanPostProcessor {
    void postProcessMergedBeanDefinition(RootBeanDefinition beanDefinition, Class<?> beanType, String beanName);
}
```

调用点在父子 `BeanDefinition` 合并完成、实例化开始之前。合并的含义是子定义覆盖父定义的同名属性，处理完只剩一份最终结果。`@Bean` 方法合并、`@Lookup` 方法替换、`@Autowired` 构造器参数解析，都在这个阶段完成。

```java
@Bean
public MyService myService() { return new MyService(); } // 父
@Bean
public MyService myServiceOverride() { return new MyServiceV2(); } // 子，同名覆盖
```

合并之后只保留子定义，`MergedBeanDefinitionPostProcessor` 能看到最终结果，拿到的是 `RootBeanDefinition`。这也是自定义实现唯一能改到合并后状态的位置，比如按条件换实现类，或者往构造器参数里塞额外的值。

---

## 八、SmartInitializingSingleton：所有单例就绪后的回调

```java
public interface SmartInitializingSingleton {
    void afterSingletonsInstantiated();
}
```

`finishBeanFactoryInitialization()` 结束前回调一次，触发时所有非懒加载单例都已完全初始化，包括 AOP 代理。启动预热、注册运行时钩子、发布容器就绪事件，适合放在这里。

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

这个回调仍然在 `refresh()` 里面，做耗时阻塞操作会直接拖慢启动，依赖懒加载 Bean 也不行，那些还没创建。

---

## 九、销毁回调：对称的三件套

```text
@PreDestroy 方法
  → DisposableBean.destroy()
  → @Bean(destroyMethod = "close") / <bean destroy-method="close">
```

`CommonAnnotationBeanPostProcessor` 把 `@PreDestroy` 包成 `DestructionCallback` 注册到 `DisposableBeanAdapter`，容器关闭时按创建顺序的逆序销毁，先创建的后销毁。

销毁这块有两个坑。原型 Bean（`@Scope("prototype")`）不走容器销毁，`@PreDestroy` 和 `DisposableBean` 都不会被调用，资源释放得调用方自己做。`destroyMethod="inferred"` 是默认值，会自动推断 `close()`/`shutdown()`，这个推断偶尔会误伤第三方对象，显式写 `destroyMethod = ""` 可以关掉。

---

## 十、代理生成时机深挖：AnnotationAwareAspectJAutoProxyCreator

前面几节反复提到代理在 `BeanPostProcessor.postProcessAfterInitialization()` 里生成，这一节把这条链展开。`AbstractAutoProxyCreator` 的入口很短：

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

`earlyProxyReferences` 那个判断是为了避免重复建代理：循环依赖时已经通过 `getEarlyBeanReference` 建过一次，这里直接返回原 Bean，最终落单例缓存时用早期引用替换掉。

`wrapIfNecessary` 分三步走。先找出所有候选 Advisor，再按切点筛出匹配当前 Bean 的那几个，一个都没匹配上就原样返回，匹配上了才 `createProxy`。没有切面命中的 Bean 到此为止，不会被包壳。

### 关键细节

切点匹配先看类再看方法。`execution(* com..service..*.*(..))` 这类类级表达式在类加载时就能判定；方法级表达式要等到调用时才知道，所以 `Pointcut.matches(Class<?>)` 只能判到类这一层。代理类型交给 `DefaultAopProxyFactory`，`proxyTargetClass` 决定 JDK 还是 CGLIB。

循环依赖时暴露给依赖方的是 `getEarlyBeanReference()` 的返回值，它内部同样调 `wrapIfNecessary`，等于把建代理的时机提前到实例化之后：

```java
// SmartInstantiationAwareBeanPostProcessor
@Override
public Object getEarlyBeanReference(Object bean, String beanName) {
    return wrapIfNecessary(bean, beanName, beanName); // 提前建代理
}
```

于是 A 依赖 B、B 依赖 A 的链路变成：A 实例化 → `getEarlyBeanReference` 建代理 → 代理暴露给 B → B 注入到代理 → B 完成 → A 走完后置处理，缓存里已有，复用同一个代理。结果是循环依赖里注入的也是代理对象，`@Transactional` 照样生效。

### TransactionInterceptor 不是 BeanPostProcessor

`TransactionInterceptor` 常被误认为后置处理器。它实现的是 `MethodInterceptor`，不在 BPP 链里，而是作为 `TransactionAttributeSourceAdvisor` 的 `Advice` 被织进代理的拦截器链：

```text
代理对象
  → Advisor 1 (Logging) → MethodInterceptor
  → Advisor 2 (Metrics) → MethodInterceptor
  → ...
  → TransactionAttributeSourceAdvisor → TransactionInterceptor (order = MAX_VALUE - 1)
  → 目标方法
```

order 是 `Integer.MAX_VALUE - 1`，在链里排最后，离目标方法最近。事务边界因此在最内层：日志、监控这类切面在它外面，事务提交之后才轮到它们记录结果。

---

## 十一、验证用的最小实验代码

几个关键结论可以照着验，下面是骨架。`TestBean`、`WarmupRunner`、`PrototypeBean` 这些是示意类，跑之前得自己补上。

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
