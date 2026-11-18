# Bean 生命周期与扩展点：在哪个钩子里做事才是安全的

> 标签：Spring、Bean 生命周期、扩展点

生命周期图到处都有，真正卡住人的却是另一个问题：我想做的那件事，该写在哪个钩子里。

在 `@PostConstruct` 里调 `@Transactional` 方法不生效、在构造器里用 `ApplicationContext` 拿到 null、`@PreDestroy` 对 prototype 根本不触发。这几件事跟记没记住 API 关系不大，问题出在代码被放到了还做不到这件事的阶段。下面按"能不能做"的角度重走一遍生命周期。

## 一、主干：`doCreateBean` 的五个阶段

```java
// AbstractAutowireCapableBeanFactory#doCreateBean 的骨架
Object bean = createBeanInstance(beanName, mbd, args);         // ① 实例化
populateBean(beanName, mbd, instanceWrapper);                  // ② 属性填充（@Autowired 在这里）
Object exposedObject = initializeBean(beanName, bean, mbd);    // ③ 初始化
registerDisposableBeanIfNecessary(beanName, bean, mbd);        // ④ 登记销毁回调
```

`initializeBean` 里再分三步，顺序不能错：

```java
invokeAwareMethods(beanName, bean);                                    // 3.1 Aware 回调
applyBeanPostProcessorsBeforeInitialization(wrappedBean, beanName);    // 3.2 BPP 前置
invokeInitMethods(beanName, wrappedBean, mbd);                         // 3.3 初始化方法
wrappedBean = applyBeanPostProcessorsAfterInitialization(...);         // 3.4 BPP 后置 → 代理在这里生成
```

`3.4` 的位置决定了一件被反复问的事：**`@PostConstruct` 里拿到的永远是自己，不是代理**。所以：

- 在 `@PostConstruct` 里调本类的 `@Transactional` 方法 → 没有事务（既没代理，又是自调用，两个原因叠加）；
- 在 `@PostConstruct` 里调**别的 Bean** 的 `@Transactional` 方法 → 有事务，因为那个 Bean 早就完成了自己的初始化。

## 二、扩展点清单：谁在什么时候被调用

| 扩展点 | 时机 | 典型用途 | 坑 |
| --- | --- | --- | --- |
| `BeanFactoryPostProcessor` | 所有 BeanDefinition 就绪、实例化之前 | 改定义（占位符、作用域） | 此时拿不到任何 Bean 实例 |
| `BeanDefinitionRegistryPostProcessor` | 更早，可注册新定义 | Mapper 扫描、动态注册 | 不能依赖业务 Bean |
| `InstantiationAwareBeanPostProcessor` | 实例化前后、属性填充前 | 返回代理替代原始实例（AOP 的一种实现路径） | 过早生成代理会破坏属性填充 |
| `BeanPostProcessor#postProcessBeforeInitialization` | 初始化前 | 校验、埋点 | 还没有代理 |
| `BeanPostProcessor#postProcessAfterInitialization` | 初始化后 | **生成 AOP 代理** | 这里返回的对象才是容器最终暴露的 |
| `SmartInitializingSingleton` | **所有**单例创建完成之后 | "全局就绪"型初始化（注册表、预热） | 只在单例上触发 |
| `ApplicationRunner` / `CommandLineRunner` | 上下文刷新完成、事件发布之后 | 启动后任务 | 失败会让启动失败 |
| `DestructionAwareBeanPostProcessor` | 销毁前 | 释放外部资源 | — |

本仓的真实例子：

- `backend/commons/logging/src/main/java/com/drizzlepal/commons/logging/LogOutputStrategyBeanRegistrar.java` 实现 `SmartInitializingSingleton`，原因是它要在所有输出策略 Bean 都就绪之后再统一挂载；换成 `@PostConstruct` 会早于其它策略的创建。
- `backend/commons/security/src/main/java/com/drizzlepal/commons/security/spring/SecurityAutoConfiguration.java` 用 `@Bean + @ConditionalOnMissingBean` 注册安全组件。这属于定义层的活，比任何生命周期回调都早。

![Bean 生命周期与各类扩展点的插入位置](assets/spring-04-lifecycle-anchor.svg)

## 三、四个"就绪"钩子，别混用

经常被当成同一个东西的四个钩子，时序与语义完全不同：

| 钩子 | 触发时机 | 此时能做什么 | 不能做什么 |
| --- | --- | --- | --- |
| `@PostConstruct` | 单个 Bean 初始化时 | 校验自身字段、初始化内部状态 | 依赖别的 Bean 已就绪（不保证） |
| `SmartInitializingSingleton` | 全部单例创建完 | 跨 Bean 的注册/汇总 | 不能再创建新的单例 |
| `ApplicationListener<ContextRefreshedEvent>` | 上下文刷新完成 | 同上，但可能被多次触发（子上下文） | 不要重复初始化 |
| `ApplicationRunner` | 启动末尾（事件之后） | 启动后任务（拉配置、预热缓存） | 抛异常会导致启动失败 |

`ContextRefreshedEvent` 有个经典坑：父子容器（如 Spring Cloud 场景）里**每个上下文都会发一次**，如果你的监听器做的是"只该执行一次"的事（比如注册定时任务），就会重复。要么加幂等判断，要么改用 `ApplicationRunner`。

![四个就绪钩子的时序](assets/spring-04-ready-hooks.svg)

## 四、Aware 回调：能拿到容器里的什么

按 `invokeAwareMethods` 的顺序，能拿到的能力是递进的：

```text
BeanNameAware            → 自己的名字
BeanClassLoaderAware     → 类加载器
BeanFactoryAware         → 当前 BeanFactory（能 getBean，但要小心提前初始化）
EnvironmentAware         → 配置
EmbeddedValueResolverAware → 能解析 ${}
ResourceLoaderAware      → 读 classpath/文件资源
ApplicationEventPublisherAware → 发事件
MessageSourceAware       → 国际化
ApplicationContextAware  → 完整上下文（最后，能力最强）
```

`ApplicationContextAware` 常被当成"万能的逃生门"（拿来 `getBean` 动态取依赖），但它是**服务定位器模式**，会绕开依赖注入的所有好处：依赖变得不可见、循环依赖不可查、单测必须塞一个上下文。真正需要延迟获取时，`ObjectProvider` 是更好的选择（见 03 篇）。

## 五、销毁：谁先谁后，以及 prototype 为什么不管

销毁阶段有两条规则：

1. **依赖先销毁**：容器维护 `dependentBeanMap`，销毁某 Bean 前先销毁依赖它的那些（否则被依赖方先没了，依赖方销毁时会 NPE）。
2. **prototype 不归容器管**：`registerDisposableBeanIfNecessary` 里有 `if (!mbd.isPrototype())`。prototype 的 `@PreDestroy` **永远不会被调用**，对象回收完全靠 GC。需要释放资源请自己 try-with-resources 或提供显式 `close()`。

```java
@PreDestroy
public void shutdown() { ... }   // singleton：容器关闭时调用；prototype：不会调用
```

还有一条容易忘：**非 Web 应用必须 `context.close()`**（或注册 shutdown hook），否则 `@PreDestroy` 不会执行。Boot 默认注册了 `SpringApplicationShutdownHook`，所以 `kill -15` 能触发；`kill -9` 什么都触发不了。

## 六、几个把代码放错位置的典型症状

| 症状 | 真实原因 | 该放哪 |
| --- | --- | --- |
| `@PostConstruct` 里 `@Transactional` 不生效 | 代理还没生成 + 自调用 | 放进公开业务方法，由外部调用 |
| 构造器里 `applicationContext` 是 null | 构造器阶段还没做 Aware 回调 | 改字段注入或 `@PostConstruct` |
| 启动时 `getBean` 拿到半初始化对象 | 在 `BeanPostProcessor` 里提前 `getBean` 了目标 Bean | 用 `ObjectProvider` 延迟到真正需要时 |
| 初始化顺序偶发失败 | 依赖了"碰巧先创建"的 Bean | 用 `@DependsOn` 或构造器注入把顺序变成显式 |
| 关闭时资源泄漏 | 用了 prototype，或没 `close()` 上下文 | 改单例 + 实现 `DisposableBean` / 加 shutdown hook |

## 七、一句话总结

把"初始化"和"就绪"分开看，能解释这类问题的大部分来源。`@PostConstruct` 只保证当前这个 Bean 自己准备好了，`SmartInitializingSingleton` 和 `ApplicationRunner` 才保证整个应用准备好了。需要全局状态的逻辑如果写在 `@PostConstruct` 里，能不能跑起来就取决于别的 Bean 恰好已经创建完，而这个顺序容器并不保证。

下一篇专门讲循环依赖：它是这套生命周期里唯一需要"提前暴露半成品"的场景，也是三级缓存存在的全部理由。
