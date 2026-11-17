# AOP 与代理：切面从哪里挤进方法调用

> 标签：Spring、AOP、动态代理

`@TraceLog` 加了，日志没打；`@Transactional` 加了，异常之后数据还在。两个现象看着无关，排查到最后经常落到同一句话上：这次调用没有经过代理。

代理是 Spring 里最容易被当成"魔法"的一层，但它其实很朴素——容器里注册的那个 Bean 不是你的对象，而是一个包着你的对象的壳。切面、事务、缓存、异步、权限，全都挂在这个壳上。壳没被经过，注解就只是注解。

## 一、容器里的 Bean 可能不是你写的那个对象

```java
Object bean = ctx.getBean(ContentAppService.class);
AopUtils.isAopProxy(bean);                 // true
AopProxyUtils.ultimateTargetClass(bean);   // 真实类
bean.getClass().getName();                 // ...$$SpringCGLIB$$0
```

`wrapIfNecessary` 在初始化之后把原始对象包进代理，容器注册的是代理，原始对象挂在 `Advised.target` 上。由此带出几个日常会碰到的事：

- `bean.getClass() == ContentAppService.class` 是 `false`，日志里打印类名会多一截后缀；
- JDK 代理下 `bean instanceof ContentAppService` 是 `false`（它只实现了接口），`@Autowired` 按实现类注入会在启动期失败；
- 断点打在方法体里，看到的 `this` 是原始对象，不是代理——这一点在第五节会变得很重要。

## 二、两种代理，选择标准只有一条

| | JDK 动态代理 | CGLIB |
| --- | --- | --- |
| 生成方式 | `Proxy.newProxyInstance`，运行时生成实现同一批接口的类 | 生成目标类的子类 |
| 拦截入口 | `InvocationHandler#invoke` | `MethodInterceptor#intercept` |
| 前提 | 目标类至少实现一个接口 | 目标类不能是 `final`，方法不能是 `final`/`private`/`static` |
| 依赖 | JDK 自带 | Spring 内置，6.x 起打包在 spring-core |

Spring Framework 6 把 CGLIB 与 Objenesis 重新打包进 `spring-core`，6.1 起代理类改用 `MethodHandles.Lookup#defineClass` 定义，不再依赖 `--add-opens java.base/java.lang=ALL-UNNAMED` 这类启动参数。以前为了"让 CGLIB 在 JDK 17 上能跑"加的一堆 JVM 参数，现在可以删掉了。

两种代理的差异不在性能，在**类型**：JDK 代理只能"是接口"，CGLIB 代理"是子类"。所以 CGLIB 能代理没有接口的类，代价是不能代理 `final` 类、不能覆写 `final` 方法，也拦不到 `private` 和 `static` 方法。

## 三、proxyTargetClass 与 Boot 的默认值

Spring Framework 原生 `@EnableAspectJAutoProxy` 的 `proxyTargetClass` 默认是 `false`：有接口就用 JDK 代理。Spring Boot 从 2.0 起把 `spring.aop.proxy-target-class` 的默认值改成 `true`，`AopAutoConfiguration` 里那个 `CglibAutoProxyConfiguration` 分支就是干这个的。所以在 Boot 3 项目里，**默认全是 CGLIB**，哪怕你的 Bean 实现了接口。

三个开关各管各的，别当成一个：

- `spring.aop.proxy-target-class`：Boot 自动配置读它，影响 `@Aspect` 这类自动代理；
- `@EnableAspectJAutoProxy(proxyTargetClass = true)`：手动开自动代理时用；
- `@EnableTransactionManagement(proxyTargetClass = true)`：事务代理自己的开关。

改其中一个，另外两个不会跟着变。自己写 `@Configuration`、或者接多数据源的项目，这里最容易出偏差。

反过来说，把 `proxy-target-class` 设成 `false` 的破坏力比想象大：所有"注入实现类"的地方都会在启动期抛 `BeanNotOfRequiredTypeException`，因为 JDK 代理不是那个类的实例。好在这种错足够响，不是运行期偶发。

## 四、代理生成在哪个时刻

`AbstractAutoProxyCreator` 是个 `BeanPostProcessor`，干活的位置是 `postProcessAfterInitialization`：

```text
doCreateBean
  → populateBean                     // 属性填充，注入发生在这里
  → initializeBean
      → applyBeanPostProcessorsBeforeInitialization
      → invokeInitMethods            // @PostConstruct、InitializingBean
      → applyBeanPostProcessorsAfterInitialization
          → AbstractAutoProxyCreator#postProcessAfterInitialization
              → wrapIfNecessary
                  → getAdvicesAndAdvisorsForBean   // 切点匹配，没匹配到就返回原对象
                  → createProxy                    // JDK 还是 CGLIB，在这里定
```

三个直接推论：

1. **`@PostConstruct` 里的自调用一定不走代理**。那时代理还没生成，`this` 就是原始对象。
2. **属性填充早于代理生成**，但别人注入你的时候你已经创建完了，所以注入到字段里的是代理——循环依赖除外。循环依赖时 Spring 用 `getEarlyBeanReference` 提前把代理暴露出去，否则 A 拿到原始对象、B 拿到代理，同一个 Bean 两个身份。这也是三级缓存里 `singletonFactories` 存 `ObjectFactory` 而不是直接存对象的原因之一。
3. **多个 Advisor 合并进同一个代理**，不是套多层。`@Transactional` + `@TraceLog` 落在同一个方法上，只有一个代理，两条通知按 `@Order` 排。真正会套两层的是另一类情况：注入点上的 `@Lazy` 生成一个代理，它的 target 又是事务代理，一次调用要穿两层壳。

## 五、自调用：方法体里的 `this` 是 target

代理对象持有一个 target 引用。`proxy.method()` 进 `intercept`，`intercept` 再 `invoke(target, args)`。方法体里再调 `this.other()`，`this` 是 target，字节码直接跳过去，`intercept` 一次都没进。Advisor 链没走，注解等于没写。

三种绕法，按推荐顺序：

1. **拆类**。把内层方法挪到另一个 Bean，让它成为一次真正的跨对象调用。最干净，review 时也最好解释。
2. **自注入**。`@Autowired @Lazy private SelfService self;` 或注入 `ObjectProvider<SelfService>`。注意别在构造器里自注入，那会变成构造器循环依赖。
3. **`AopContext.currentProxy()`**。需要 `@EnableAspectJAutoProxy(exposeProxy = true)`，Spring 会把当前代理放进 `ThreadLocal`。代价是每次调用多一次 ThreadLocal 查找、业务代码里出现了 AOP 的 API，而且异步线程里拿不到。

仓库里选了第四条路：`backend/domains/common/application/src/main/java/com/drizzlepal/domains/common/application/port/TransactionPort.java` 定义 `execute` / `executeReadOnly` / `executeRequiresNew` / `afterCommit`，实现类 `SpringTransactionInfraPort` 用 `TransactionTemplate` 编程式开事务。应用服务内部需要"再开一个独立事务"时，边界直接写在代码里，既不用跨 Bean 调用，也不用 `AopContext`。07 篇会展开这个封装。

## 六、@Async 和 @Transactional 的边界不是同一条

两个注解都靠代理，但拦截之后干的事完全不同：

- `@Transactional` 在**当前线程**从连接池取连接，绑到 `TransactionSynchronizationManager` 的 ThreadLocal，方法返回后提交；
- `@Async` 把调用打包成任务丢给 `TaskExecutor`，在**另一个线程**执行。

同一个方法上挂两个注解，结果取决于 Advisor 的顺序，两种都不会得到"同一个事务"：

- `@Async` 在外：任务在线程池里执行剩下的链，事务在异步线程里才开，调用方的连接、ThreadLocal、`TransactionSynchronization` 一概不传；
- `@Transactional` 在外：事务在调用线程开，异步任务在另一个线程拿不到这条连接，写操作跑在自动提交模式下。

具体后果：调用方回滚，异步任务照跑；异步线程里 `TransactionSynchronizationManager.isSynchronizationActive()` 是 `false`，`afterCommit` 这类逻辑如果在异步线程注册，会走"没有事务就直接执行"的分支（本仓 `SpringTransactionInfraPort.afterCommit` 就有这个分支）；`@Async` 方法返回 `void` 时异常进 `AsyncUncaughtExceptionHandler`，既回不到调用方，也触发不了任何回滚——异常根本没离开那个线程。

本仓目前没有用 `@Async`（`grep -rn "@Async" backend --include=*.java` 为空），异步都走消息和调度域。但边界规则一样：**跨线程就没有事务**。要一致，靠的是消息表、补偿和幂等键，不是注解。

## 七、一个真实切面：@TraceLog

`backend/commons/logging/src/main/java/com/drizzlepal/commons/logging/sink/LogAspect.java` 是本仓自写的切面，结构很典型：

```java
@Aspect
@Component
public class LogAspect {

    @Pointcut("@annotation(traceLog)")
    public void traceLog(TraceLog traceLog) {}

    @Around("traceLog(traceLog)")
    public Object around(ProceedingJoinPoint pjp, TraceLog traceLog) throws Throwable {
        long start = System.currentTimeMillis();
        try {
            // 按 recordPolicy 决定是否记录，按 recordResult 决定是否序列化返回值
            return pjp.proceed();
        } finally {
            // 落库；序列化失败不影响业务
        }
    }
}
```

几个值得注意的点：

- `@annotation(traceLog)` 是运行期切点，靠反射读注解，所以 `TraceLog` 必须是 `RetentionPolicy.RUNTIME`（`backend/commons/logging/src/main/java/com/drizzlepal/commons/logging/annotation/TraceLog.java` 里正是这样声明的）。改成 `CLASS` 保留，切点会静默失效——不报错，只是不生效。
- 切面只对 Spring Bean 生效。Controller 里 `this.xxx()` 调自己，一样白写。
- `recordResult()` 默认 `false`，因为返回值可能很大、也可能带敏感字段；序列化包在 `try/catch` 里，失败不影响业务。
- 切面自己不打业务日志，避免被自己的 Appender 再采集一次，形成递归。
- 和 `@Transactional` 同时存在时，两条通知在同一个代理链里，顺序由 `@Order` 决定。日志在外、事务在内，记到的是"事务已提交"的结果；反过来，日志记的是提交之前的状态。这个顺序不会自己变对，得显式写。

## 八、排查清单

1. **它是代理吗**：`AopUtils.isAopProxy(bean)`，或者看类名有没有 `$$`。
2. **调用是从外面进来的吗**：同类内 `this.x()` 不走代理，`@PostConstruct` 里也不走。
3. **能被代理吗**：方法是 `public` 吗？类或方法是 `final` 吗？是 `static`/`private` 吗？
4. **切点匹配上了吗**：临时把切点放宽成 `execution(* com.drizzlepal..*(..))`，如果这时生效了，问题在表达式，不在代理。
5. **是 JDK 代理却注入了实现类吗**：`BeanNotOfRequiredTypeException` 基本就是这个。
6. **`exposeProxy` 开了吗**：没开时 `AopContext.currentProxy()` 抛 `IllegalStateException`。

![代理生成时机：后置处理器链上的最后一次包装](assets/spring-06-proxy-creation.svg)

![调用边界：走代理与 this 直连是两条路](assets/spring-06-proxy-boundary.svg)

下一篇讲事务。它是 AOP 最常被误解的消费者：注解写在哪、边界画在哪、什么情况下根本不生效。

---

_Spring 系列 06｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_
