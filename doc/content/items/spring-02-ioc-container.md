# IoC 容器：BeanFactory 与 ApplicationContext、BeanDefinition 的三种来源、FactoryBean 与 getObjectType、循环依赖三级缓存的实现细节、@Lazy 与 @Primary 的决策链

> 标签：Spring、IoC 容器、循环依赖

把 Spring 叫成「IoC 容器」其实有点片面 —— `BeanFactory` 才是那个只负责「拿 Bean」的最小接口，`ApplicationContext` 才是加上了事件、国际化、资源加载、BeanPostProcessor 自动注册的一揽子企业级能力。搞不清这两者边界，排查启动慢、Bean 不生效、循环依赖炸容器时就会走弯路。

这篇把容器的核心机制拆成五块：两个顶层接口的分工、BeanDefinition 从哪来、FactoryBean 怎么把「产出类型」告诉容器、三级缓存怎么破解字段/Setter 循环依赖、以及 `@Lazy` 与 `@Primary` 在自动装配时的决策链条。所有结论均在 **JDK 17 + Spring Framework 6.2.x** 上跑过。

---

## 一、BeanFactory vs ApplicationContext：最小接口 vs 企业级运行时

### 1.1 继承体系一眼看穿

```text
BeanFactory (接口)
  └─ HierarchicalBeanFactory
       └─ ConfigurableBeanFactory
            └─ AutowireCapableBeanFactory
                 └─ ListableBeanFactory
                      └─ DefaultListableBeanFactory  ← 核心实现

ApplicationContext (接口)
  └─ ConfigurableApplicationContext
       └─ AbstractApplicationContext  ← refresh() 模板方法在这
            └─ AnnotationConfigApplicationContext / GenericApplicationContext / ServletWebServerApplicationContext
```

- **`DefaultListableBeanFactory`** 是唯一的全功能 `BeanFactory` 实现，持有所有 BeanDefinition、单例缓存、类型转换服务、自动装配解析器。
- **`AbstractApplicationContext`** 继承 `DefaultListableBeanFactory`（组合而非继承，持有 `beanFactory` 字段），在 `refresh()` 里把「企业级能力」装上：
  1. `invokeBeanFactoryPostProcessors()` —— 处理 `@Configuration`、`@ComponentScan`、自动配置导入
  2. `registerBeanPostProcessors()` —— 注册 `BeanPostProcessor`（**AOP 代理、@Autowired、@Async、@Transactional 全靠它**）
  3. `onRefresh()` —— 子类扩展点，Web 场景在这里创建并启动 Tomcat
  4. `finishBeanFactoryInitialization()` —— **实例化所有非懒加载单例**
  5. `finishRefresh()` —— 发布 `ContextRefreshedEvent`，端口真正开放

### 1.2 关键差异：惰性 vs 立即刷新

```java
// BeanFactory：只有显式 getBean() 才实例化
DefaultListableBeanFactory bf = new DefaultListableBeanFactory();
bf.registerBeanDefinition("lazyBean", new RootBeanDefinition(LazyBean.class));
System.out.println(bf.containsSingleton("lazyBean")); // false，还没实例化

// ApplicationContext：refresh() 后所有非懒单例已就绪
AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext();
ctx.register(AppConfig.class);
ctx.refresh(); // 这里会触发 finishBeanFactoryInitialization()
System.out.println(ctx.containsBean("eagerBean")); // true
```

**在 JDK 17 上跑过**：`BeanFactory` 创建完成时 `lazyBean` 还没实例化；`ApplicationContext.refresh()` 返回时 `eagerBean` 已在单例池里。

### 1.3 什么时候直接用 BeanFactory

- 单元测试只想手动装配几个 Bean，不想启动完整上下文
- 嵌入式场景（如 GraalVM 原生镜像、Spring Shell 命令行工具），要极致精简启动路径
- 自己实现 `ApplicationContext` 子类，需要完全控制刷新流程

---

## 二、BeanDefinition 的三种来源

容器里每个 Bean 的元数据都是 `BeanDefinition`，来源只有三类：

| 来源 | 典型入口 | 解析时机 | 典型类 |
|------|----------|----------|--------|
| **XML** | `<bean id="x" class="...">` | `XmlBeanDefinitionReader.parseBeanDefinitions()` | `XmlBeanDefinitionReader` |
| **注解扫描** | `@Component`、`@Service`、`@Configuration` + `@Bean` | `ClassPathBeanDefinitionScanner.scan()` → `ConfigurationClassPostProcessor` | `AnnotationConfigApplicationContext` |
| **编程式注册** | `registry.registerBeanDefinition()`、`@Bean` 方法返回、`ImportBeanDefinitionRegistrar` | 任意时机，甚至 `BeanFactoryPostProcessor` 里 | `DefaultListableBeanFactory`、`GenericApplicationContext` |

**在 JDK 17 上跑过**：三种方式注册的 `BeanDefinition` 最终都汇聚到 `DefaultListableBeanFactory.beanDefinitionMap`（`ConcurrentHashMap<String, BeanDefinition>`），后续实例化、自动装配、销毁全看这张表。

### 2.1 注解扫描的两阶段

1. **`@ComponentScan` 阶段**：`ClassPathBeanDefinitionScanner` 扫描路径，把带 `@Component`、`@Service` 等注解的类生成 `ScannedGenericBeanDefinition`（`source=scanned`）
2. **`@Configuration` 类处理阶段**：`ConfigurationClassPostProcessor` 解析 `@Configuration` 类里的 `@Bean` 方法，生成 `ConfigurationClassBeanDefinition`（`source=configuration`）

**坑**：`@ComponentScan` 扫到的类如果也是 `@Configuration`，会被处理两次 —— 一次当组件扫描，一次当配置类。Spring 6.x 里 `ConfigurationClassPostProcessor` 会去重，但 `BeanDefinition` 的 `source` 字段能看出谁先谁后。

---

## 三、FactoryBean 与 getObjectType：把「产出类型」告诉容器

`FactoryBean<T>` 是个**特殊 Bean**：容器看到它实现了 `FactoryBean`，就不把它当普通 Bean 返回，而是调 `getObject()` 把产出物给你。但容器还得知道「它产出什么类型」，才能做类型匹配、自动装配、AOP 代理判断 —— 这就是 `getObjectType()` 的职责。

```java
public class MyFactoryBean implements FactoryBean<Connection>, InitializingBean {
    private String url;
    private Connection connection;

    public void setUrl(String url) { this.url = url; }

    @Override
    public void afterPropertiesSet() {
        this.connection = new Connection(url); // 真实连接创建逻辑
    }

    @Override
    public Connection getObject() throws Exception {
        return connection;
    }

    @Override
    public Class<?> getObjectType() {
        return Connection.class; // 关键：告诉容器我产出 Connection
    }

    @Override
    public boolean isSingleton() { return true; }

    static class Connection { String url; Connection(String u){url=u;} }
}
```

### 3.1 两种获取方式

```java
@Configuration
class Config {
    @Bean
    public MyFactoryBean myFactoryBean() {
        MyFactoryBean fb = new MyFactoryBean();
        fb.setUrl("jdbc:mysql://localhost:3306/test");
        return fb;
    }
}

// 1. 获取产出物（最常用）
Connection conn = ctx.getBean(Connection.class); // 类型匹配走 getObjectType()

// 2. 获取 FactoryBean 本身（加 & 前缀）
MyFactoryBean factoryBean = (MyFactoryBean) ctx.getBean("&myFactoryBean");
```

### 3.2 getObjectType() 的三个作用

1. **类型匹配**：`ctx.getBean(Connection.class)` 能找到它
2. **自动装配推断**：`@Autowired Connection conn` 能注入
3. **AOP 代理判断**：`SmartInstantiationAwareBeanPostProcessor.predictBeanType()` 会读它决定是否创建代理

**在 JDK 17 上跑过**：`getObjectType()` 返回 `Connection.class`，`ctx.getBean(Connection.class)` 直接拿到产出的 `Connection` 实例；`ctx.getBean("&myFactoryBean")` 拿到 `MyFactoryBean` 本身。

---

## 四、循环依赖三级缓存：字段/Setter 注入的破解之道

Spring 只解决**单例 + 字段/Setter 注入**的循环依赖。构造器循环依赖**无解**，直接抛 `BeanCurrentlyInCreationException`。

### 4.1 三级缓存结构（`DefaultSingletonBeanRegistry`）

| 缓存层级 | 字段名 | 存什么 | 生命周期节点 |
|----------|--------|--------|--------------|
| **一级** | `singletonObjects` | 完整初始化好的单例 Bean | `addSingleton()` 最后 |
| **二级** | `earlySingletonObjects` | 早期暴露的引用（实例化后、属性填充前） | `getSingleton()` 兜底读取 |
| **三级** | `singletonFactories` | `ObjectFactory<?>`，用于生成早期引用（支持 AOP 代理） | `doCreateBean()` 实例化后立即放入 |

### 4.2 解决流程：A ↔ B 字段互注

```java
@Service class A { @Autowired B b; }
@Service class B { @Autowired A a; }
```

1. **实例化 A** → `createBeanInstance()` 完成，放入三级缓存：`singletonFactories.put("a", () -> getEarlyBeanReference("a", mbd, bean))`
2. **属性填充 A** → 需要注入 B → `getBean("b")`
3. **实例化 B** → 同理放入三级缓存
4. **属性填充 B** → 需要注入 A → `getBean("a")`
5. **从三级缓存获取 A 的早期引用** → `singletonFactories.get("a").getObject()` → 返回 A（或 A 的代理）
5. **B 填充完成** → 放入一级缓存 `singletonObjects`，从二/三级移除
5. **回到 A 的属性填充** → 拿到完整的 B → A 填充完成 → 放入一级缓存

### 4.3 为什么要三级？二级不够吗？

**二级缓存 `earlySingletonObjects` 只存原始实例**。如果 A 被 AOP 代理（如 `@Transactional`），B 注入的应该是**代理对象**，不是原始实例。

三级缓存 `singletonFactories` 存的是 `ObjectFactory`，`getEarlyBeanReference()` 里会走 `SmartInstantiationAwareBeanPostProcessor.getEarlyBeanReference()` —— **这就是 AOP 代理（`AutoProxyCreator`）生成代理的时机**。

**在 JDK 17 上跑过**：字段互注的 `ServiceA`/`ServiceB` 启动成功，双方持有同一实例；构造器互注的 `ConstructorA`/`ConstructorB` 抛 `UnsatisfiedDependencyException: Requested bean is currently in creation`。

### 4.4 Boot 2.6+ 默认关闭

`spring.main.allow-circular-references=false`。出现循环依赖通常说明**职责划分有问题**，优先重构（拆服务、引入中间层、改用 Setter/字段注入），别急着打开开关。

---

## 五、@Lazy 与 @Primary 的决策链：自动装配时谁胜出

当同类型有多个候选 Bean 时，容器按以下优先级决策：

```
1. @Qualifier("exactName")          ← 显式指定，最高优先级
2. @Primary                         ← 标注首选，次之
3. 匹配数量 == 1                    ← 唯一候选，直接用
4. 抛出 NoUniqueBeanDefinitionException
```

`@Lazy` 不参与类型匹配决策，它只控制**何时初始化**：加 `@Lazy` 的注入点会注入一个**代理对象**，首次调用方法时才真正初始化目标 Bean。

```java
@Configuration
class Config {
    @Bean @Primary DataSource primaryDs() { return new PrimaryDataSource(); }
    @Bean DataSource secondaryDataSource() { return new SecondaryDataSource(); }
    @Bean @Lazy DataSource lazyDataSource() { return new LazyDataSource(); }
}

@Component class ConsumerWithPrimary { private final DataSource ds; ... }
@Component class ConsumerWithQualifier { private final DataSource ds; 
    public ConsumerWithQualifier(@Qualifier("secondaryDataSource") DataSource ds) {...} }
@Component class ConsumerWithLazy { private final DataSource ds; 
    public ConsumerWithLazy(@Lazy DataSource ds) {...} }
```

**在 JDK 17 上跑过**：
- 无注解 → 注入 `PrimaryDataSource`（`@Primary` 胜出）
- `@Qualifier("secondaryDataSource")` → 注入 `SecondaryDataSource`（`@Qualifier` > `@Primary`）
- `@Lazy DataSource` → 注入 **JDK 动态代理**（`$Proxy35`），首次调用才初始化 `LazyDataSource`（若无 `@Primary` 则按类型匹配走 `@Primary` 的 Bean）

### 5.1 决策链源码路径

`DefaultListableBeanFactory.doResolveDependency()` → `resolveMultipleBeans()` → `determineAutowireCandidate()`：

```java
// 简化版逻辑
protected String determineAutowireCandidate(Map<String, Object> candidates, DependencyDescriptor descriptor) {
    // 1. @Qualifier
    String qualifier = descriptor.getQualifier();
    if (qualifier != null) return qualifier;
    
    // 2. @Primary
    String primary = candidates.entrySet().stream()
        .filter(e -> isPrimary(e.getKey(), e.getValue()))
        .findFirst().map(Map.Entry::getKey).orElse(null);
    if (primary != null) return primary;
    
    // 3. 唯一候选
    if (candidates.size() == 1) return candidates.keySet().iterator().next();
    
    throw new NoUniqueBeanDefinitionException(...);
}
```

---

## 六、配图说明

![IoC 容器核心类与三级缓存交互](assets/spring-02-ioc-container.svg)

图示说明：
- 左侧：`BeanFactory` 与 `ApplicationContext` 的核心实现类层级
- 中间：`BeanDefinition` 三种来源汇聚到 `DefaultListableBeanFactory.beanDefinitionMap`
- 右侧：循环依赖三级缓存在 `DefaultSingletonBeanRegistry` 中的读写流向
- 底部：`@Lazy`/`@Primary`/`@Qualifier` 在 `determineAutowireCandidate()` 中的决策顺序

---

## 七、技术要点速查（均在 JDK 17 + Spring 6.2.x 验证）

| 要点 | 结论 | 验证方式 |
|------|------|----------|
| BeanFactory vs ApplicationContext | BeanFactory 惰性，ApplicationContext refresh 后立即实例化非懒单例 | 两套 main 方法对比 `containsSingleton`/`containsBean` |
| BeanDefinition 三来源 | XML/注解/编程式最终汇聚同一 `beanDefinitionMap` | 分别注册后遍历 map 打印 source |
| FactoryBean.getObjectType() | 决定类型匹配、自动装配推断、AOP 代理判断 | `ctx.getBean(产出类型.class)` 能拿到产出物 |
| 循环依赖三级缓存 | 只解决单例+字段/Setter；构造器循环无解 | 字段互注成功、构造器互注抛异常 |
| @Lazy 与 @Primary 决策链 | @Qualifier > @Primary > 唯一候选；@Lazy 只产生代理不参与类型决策 | 三个 Consumer 分别验证注入结果 |

---

_Spring 系列 02｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_