# Spring 的代理边界：Bean 生命周期、循环依赖与事务失效

> 归档自 `content-014`｜标签：后端开发、框架机制

本仓有 18 处 `@Transactional`，散在 10 个文件里：12 处贴在 infrastructure 的仓储方法上，6 处贴在 application 的服务方法上。同一件事有两种落点，说明「事务边界该画在哪」在这里还没有统一答案。而它值得争，是因为注解本身不保证任何东西——它只对**经过代理的调用**生效。

这条前提摆正之后，事务失效、AOP 自调用失效、循环依赖为什么解不开，都是同一规则的推论，不必逐条背。

## 一、代理出现在生命周期的倒数第二步

Bean 的一生顺序固定：实例化 → 属性填充 → Aware 回调 → `BeanPostProcessor` 前置 → 初始化（`@PostConstruct`、`afterPropertiesSet`、init-method 三选一）→ **BPP 后置** → 使用 → 销毁回调。

分水岭在 BPP 后置。`AnnotationAwareAspectJAutoProxyCreator` 自己就是一个 `BeanPostProcessor`，AOP 代理在它的 `postProcessAfterInitialization` 里织入。结论是：容器最终持有的对象可能不是你 new 出来的那个，而是包着它的代理。调用方拿到代理引用，类内部的 `this` 仍指向原始对象——同一个类里同时存在两个身份，这是后面所有坑的总开关。

代理选型只有两条路：有接口走 JDK 动态代理（基于接口生成），无接口走 CGLIB（生成子类）。Spring Boot 2.x 起 `spring.aop.proxy-target-class` 默认 `true`，也就是无差别 CGLIB。

「非 public 方法上贴事务注解不生效」有两层原因，别混成一层：事务属性解析本身就跳过非 public 方法（`AbstractFallbackTransactionAttributeSource` 里直接返回空），这是第一层；就算解析到了，CGLIB 也覆写不了 `private`、`static`、`final` 方法，这是第二层。

![Bean 生命周期与三级缓存：代理在 BPP 后置织入](assets/11-proxy-lifecycle.svg)

## 二、三级缓存解决的是「成品还没造好就被要走了」

一级 `singletonObjects` 放成品；二级 `earlySingletonObjects` 放提前暴露的早期引用；三级 `singletonObjectFactories` 放 `ObjectFactory`。

流程是：A 实例化完成、属性还没填，就把一个能返回 A 的工厂放进三级；B 填充属性时要 A，一级二级都没有，于是调三级工厂拿到早期引用并升进二级；A 初始化完成后进一级，同时清掉二级三级。

三级缓存里放工厂而不是引用，是为了**代理的时机**。如果 A 需要被 AOP 代理，B 拿到的必须是代理而不是裸对象，否则 B 里注入的是个不会被拦截的壳。工厂把「要不要造代理」推迟到真正被索取的那一刻。

两类解不开的：

- **构造器循环依赖**。三级缓存的前提是「实例已经 new 出来、只是没填完」。构造器注入要求先有依赖才能 new，连可暴露的实例都不存在，Spring 直接抛 `BeanCurrentlyInCreationException`。
- **prototype 作用域**。Spring 不为 prototype 缓存早期引用，同样抛异常。

工程上的答案不是等框架变聪明，是换依赖方向，或者用 `@Lazy` 注入一个延迟解析的代理把环拆开。

## 三、八个失效场景，三个根因

把常见清单摊开，只有三类：

| 根因 | 对应现象 | 机制 |
| --- | --- | --- |
| 调用没经过代理 | 方法非 public；同类自调用 | 拦截器根本没被调用，注解等于注释 |
| 异常没到达拦截器 | 异常被 try 吞掉；抛的是 checked | 拦截器看不到异常，或看到了但默认不回滚 |
| 事务语义被误读 | 传播属性；事务内开线程；rollback-only 冲突 | 语义本身没错，是理解错了 |

再补一条本仓不适用的：存储引擎不支持事务（MyISAM）。本仓是 PostgreSQL，这条可以从清单里划掉——照抄清单的人常把它一起背下来，然后在自己的库上白找半天。

**checked 异常。** `@Transactional` 默认只对 `RuntimeException` 和 `Error` 回滚。本仓 18 处注解没有一处写 `rollbackFor`，这不必然是疏忽：`DomainException` 本身就继承 `RuntimeException`（`domains/common/domain`），全仓业务异常都是 unchecked。但只要哪天有人抛一个 checked 异常并指望回滚，它会静默提交，日志里不会有任何提示。要么补 `rollbackFor = Exception.class`，要么把「业务异常一律 unchecked」写进规范——现在这条只靠惯例存在。

**`REQUIRES_NEW`。** 它是挂起外层事务、开一条新连接，不是「嵌套」。所以内层回滚不影响外层；反过来，内层提交之后外层再回滚，内层写入也留下来了。把它当嵌套用，就会出现「明明外层失败了，审计日志却进去了」的现象。

**事务内开线程。** `@Transactional` 把连接绑在线程上（`ThreadLocal`），新线程拿不到那条连接，它跑的是自动提交的独立语句。这个坑和 `REQUIRES_NEW` 的区别是：前者你根本没想开新事务，它自己就开了。

## 四、本仓的答案：把边界写成代码

`domains/common/application` 里有个 `TransactionPort`：

```java
<T> T execute(Supplier<T> action);            // 读写事务
<T> T executeReadOnly(Supplier<T> action);    // 只读
<T> T executeRequiresNew(Supplier<T> action); // 如审计日志，不随主事务回滚
void afterCommit(Runnable action);            // 事务提交后再发消息
```

实现只有一处：`domains/content/infrastructure` 的 `SpringTransactionInfraPort`，用三个 `TransactionTemplate` 拼出来（读写、只读、`REQUIRES_NEW`），`afterCommit` 走 `TransactionSynchronizationManager.registerSynchronization`，没有活动事务时直接执行。

这不是为了「更优雅」。application 层调 domain 层、跨域调端口时，调用路径上根本没有代理，注解贴在哪都不生效。把事务写成 `transactionPort.execute(() -> {...})`，边界跟着代码走，不跟着容器走——`domains/port` 的 `PortAppServiceImpl` 就是这么用的。

代价说清楚：编程式事务没有声明式那么显眼，新人看不到方法头上那行注解，得点进 lambda 才知道这里有事务。另外 `afterCommit` 和 `executeRequiresNew` 目前只在测试里被 mock 过，生产路径上还没有调用点——它们是为将来留的口子，不是已在用的设施。

![两条入口：注解路径与 TransactionPort 路径](assets/11-transaction-paths.svg)

## 五、本地事务管不到的那一段

`RegistrationAppServiceImpl.create` 标了 `@Transactional`，方法体里依次调 `shiftBookingPort.findByShiftId`、`tryOccupy`，再落库。monolith profile 下这些都是本地调用，没问题。切到 microservice profile，`shiftBookingPort` 是 Dubbo 引用——`tryOccupy` 占的是号源服务的库，本地事务回滚不会把号退回去。

这个缺口我没有在集成环境里复现过，是读代码得出的判断。真要堵，只能靠补偿：`cancel` 里确实调了 `release`，说明设计上是拿补偿收口，不是拿事务收口。这种「跨边界操作 + 补偿」的组合在微服务里是常态，问题只在于补偿失败了没人重试——那是另一个话题。

## 六、排查时先问三句

1. 这次调用是从类外部进来的吗？`this.xxx()` 一定不是。
2. 抛出去的异常，拦截器看得见吗？是 unchecked 吗？
3. 这条路径上有代理吗？application → domain → 端口，通常没有。

顺序不要反。先确认代理在不在，再看异常，最后才怀疑传播属性——前两条能解释八成的现场。
