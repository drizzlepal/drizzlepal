# 事务边界：七种传播行为、REQUIRES_NEW 与失效清单

> 标签：Spring、事务、传播行为

`grep -rn "@Transactional" backend --include=*.java | wc -l` 在本仓是 18。数量不算多，但每一个都意味着一条边界：一条连接什么时候拿到、什么时候还回去、异常从哪一层冒出来、提交发生在谁的线程上。

事务真正难的地方不在注解本身。注解只是把 `TransactionInterceptor` 挂进代理链的入口，剩下全是"边界画在哪"的判断。这篇按执行顺序把它拆开：先看管理器怎么决定开不开事务，再看七种传播行为各自适合什么场景，最后把失效场景列全。

## 一、三件套：Manager、Definition、Status

`PlatformTransactionManager` 只有三个方法：`getTransaction(TransactionDefinition)`、`commit(TransactionStatus)`、`rollback(TransactionStatus)`。真正的主干在 `AbstractPlatformTransactionManager`：

```text
getTransaction(def)
  → doGetTransaction()                    // 当前线程是否已有事务
  → isExistingTransaction(txObject)
      ├─ 有 → handleExistingTransaction()  // 七种传播行为在这里分叉
      └─ 无 → startTransaction() → doBegin()
```

`DataSourceTransactionManager#doBegin` 只做两件事，但这两件事解释了一半的失效场景：

1. `DataSourceUtils.getConnection(dataSource)` 从池里取连接，关掉自动提交；
2. `TransactionSynchronizationManager.bindResource(dataSource, holder)` 把连接绑到 **ThreadLocal**。

所以事务是**线程绑定**的。跨线程、跨线程池、跨 `@Async`，都没有事务——不是因为注解不生效，是因为那个线程的 ThreadLocal 里没有 `ConnectionHolder`。

`TransactionDefinition` 装的是四个参数：传播行为、隔离级别、超时、是否只读。`TransactionStatus` 装的是运行期状态：是否新事务、是否 rollback-only、是否已有保存点。看源码时把这三个类分清，后面就不会乱。

## 二、七种传播行为，逐个给场景

| 传播行为 | 已有事务时 | 无事务时 | 适合的场景 |
| --- | --- | --- | --- |
| `REQUIRED`（默认） | 加入 | 新建 | 绝大多数写操作 |
| `SUPPORTS` | 加入 | 非事务执行 | 查询：被事务调用时共享快照，单独调用不占连接 |
| `MANDATORY` | 加入 | 抛 `IllegalTransactionStateException` | 必须由上层控制边界的内部方法 |
| `REQUIRES_NEW` | 挂起外层，新建 | 新建 | 审计日志、发件箱：主事务回滚也要留痕 |
| `NOT_SUPPORTED` | 挂起外层，非事务 | 非事务 | 长耗时外部调用，不想占着连接和行锁 |
| `NEVER` | 抛异常 | 非事务 | 极少用，语义是"这里绝不能在事务里" |
| `NESTED` | 建保存点 | 等价 `REQUIRED` | 批处理里每条独立失败，外层回滚时全回滚 |

逐条补几句：

**`REQUIRED`** 是默认值，也是最多人误以为"每个方法各开一个事务"的那个。它不是。外层已经开了，内层直接加入，用的是同一个连接、同一个提交点。

**`SUPPORTS`** 的价值在只读路径：被事务方法调用时跟着走，单独被调用时不占连接。很多查询接口标 `SUPPORTS` 或 `readOnly = true`，前者是"看情况"，后者是"声明不写"。

**`MANDATORY`** 是防御性的。它把"忘了开事务"从"数据少了一半、几天后才发现"变成"启动后第一次调用就抛异常"。内部方法用它比用注释靠谱。

**`REQUIRES_NEW`** 会 `suspend()`：把连接从 ThreadLocal 解绑，但**不归还连接池**（`SuspendedResourcesHolder` 拿着它），然后新事务再要一条连接。所以嵌套的 `REQUIRES_NEW` 对连接数的需求是叠加的。池子小的时候，外层占 N 条、内层还要 N 条，很容易耗干，表现是"卡住不动"而不是报错——这类问题在压测里才暴露，很难和事务联系起来。

**`NOT_SUPPORTED`** 常见于"事务里调了一个 30 秒的第三方接口"。挂起事务不是性能优化，是别让行锁跟着等 30 秒。

**`NEVER`** 基本只在框架内部用，业务代码里出现通常意味着设计上想禁止某条调用路径进事务。

**`NESTED`** 单独说，见下一节。

## 三、REQUIRES_NEW 与 NESTED：新连接还是保存点

这两个最容易被当成"差不多"，差别其实在资源层。

| | `REQUIRES_NEW` | `NESTED` |
| --- | --- | --- |
| 资源 | 新事务，通常另一条连接 | 同一连接上的 `Connection.setSavepoint` |
| 内层回滚 | 只回滚自己 | `rollbackToSavepoint`，外层继续 |
| 外层回滚 | 不影响已提交的内层 | 连带内层一起回滚 |
| 支持范围 | 所有管理器，含 JTA | 基本只有 `DataSourceTransactionManager`；JTA 抛 `NestedTransactionNotSupportedException` |
| 异常传播 | 内层异常可以吞掉，外层照常提交 | 内层异常后外层状态变 rollback-only |

一个具体的坑：`NESTED` 内层抛异常、外层 `catch` 住继续跑，Spring 会 `rollbackToSavepoint`，但内层 `TransactionStatus` 已经被标成 rollback-only。外层如果继续走到提交，`AbstractPlatformTransactionManager#processCommit` 发现全局 rollback-only，抛 `UnexpectedRollbackException`——你明明 catch 了异常，事务还是没了。要"部分失败可继续"，通常该用 `REQUIRES_NEW`，或者干脆把每条记录拆成独立调用，别依赖保存点。

仓库里的选择很直接：`SpringTransactionInfraPort` 只暴露 `execute`、`executeReadOnly`、`executeRequiresNew`，没有 NESTED。不是漏了，是保存点语义在"多条记录各自独立"的场景里不如独立事务好推理，而且它绑定具体管理器，换 JTA 就废。

## 四、默认只回滚 RuntimeException 和 Error

`DefaultTransactionAttribute#rollbackOn` 就一行逻辑：

```java
public boolean rollbackOn(Throwable ex) {
    return (ex instanceof RuntimeException || ex instanceof Error);
}
```

也就是说，`throws IOException` 的方法抛了 `IOException`，事务**提交**。这是"异常抛了但数据还在"最常见的原因，也是最容易被误判成"事务没生效"的原因——事务生效了，只是规则不认为该回滚。

改法：`@Transactional(rollbackFor = Exception.class)`。`rollbackFor` 是数组，可以写多个类。反过来 `noRollbackFor` 用于"业务异常但不想回滚"，这种需求出现时先怀疑设计，再考虑用它。

编程式事务规则完全一样：`TransactionTemplate` 默认的 `rollbackOn` 也是 RuntimeException/Error，回调里抛 checked exception 一样提交。要改只能 `template.setRollbackRules(...)`，而本仓 `SpringTransactionInfraPort` 没改，所以它和注解式的行为一致——这一点挺重要，否则同一个业务用两种写法会有两种回滚行为。

还有两个隐蔽情况：异常在 `finally` 里被覆盖；或者 `catch` 之后 `return` 了一个正常值。事务管理器只看到"正常返回"，它没有别的判断依据。

## 五、只读与超时

`readOnly = true` 一路传下去会变成三件不同的事：

- `DataSourceTransactionManager` → `Connection.setReadOnly(true)`。MySQL 下连接进入只读模式，写操作直接报错；
- JPA/Hibernate → `FlushMode.MANUAL`，不自动 flush，但**不阻止**你显式 `persist`；
- PostgreSQL 会真的执行 `SET TRANSACTION READ ONLY`，写入报 `cannot execute INSERT in a read-only transaction`。

所以 `readOnly` 是声明加部分场景的硬约束，不是性能开关。它的收益主要是让驱动和数据库知道不需要写，省掉一些检查；别指望它带来数量级的变化，也别在只读事务里偷偷写——要么报错，要么数据留在 session 里没落库。

超时的实现比名字窄：`@Transactional(timeout = 3)` 在 `doBegin` 记下开始时间，之后每次 `prepareStatement` 用**剩余时间**去设 `setQueryTimeout`。它不是"整段代码 3 秒后被中断"，一段纯 CPU 循环跑 30 秒也不会被它打断。慢 SQL 会被它掐断，慢代码不会。

## 六、afterCommit：提交之后，连接还没还

`TransactionSynchronization` 有四个回调：`beforeCommit`、`beforeCompletion`、`afterCommit`、`afterCompletion`。顺序是 `beforeCommit` → 提交 → `afterCommit` → `afterCompletion`（清理连接、解绑 ThreadLocal）。

用途很明确：缓存失效、发消息、写发件箱。这些动作必须在数据对其他事务可见之后做，否则消费方查不到刚写的那行。

两个坑：

1. `afterCommit` 执行时连接**还没归还**。此时再开一个 `REQUIRES_NEW` 会多占一条连接；池子刚好耗尽时，这里会阻塞，而且阻塞在提交路径上，看起来像"事务提交卡住"。
2. `afterCommit` 里抛异常不会回滚（已经提交了），只会往上冒，可能把调用方搞崩，而数据其实已经落库。所以回调里要么吞异常并打日志，要么保证它不会失败。

仓库把这层封成了 `TransactionPort#afterCommit`，实现里有个分支值得记：没有活动事务时**直接执行**，而不是静默跳过。`ContentPortUnitTest` 显式覆盖了这个分支（`afterCommit_shouldRunDirectlyWhenNoActiveTransaction`）。语义是"提交后执行，或者现在就执行"，不是"没事务就算了"——这个选择决定了调用方不需要关心自己有没有在事务里。

## 七、失效场景全景

| 现象 | 机制 | 怎么确认 |
| --- | --- | --- |
| 自调用不回滚 | `this.x()` 不走代理，`TransactionInterceptor` 没进 | 断点看 `this` 是不是代理；或 `AopUtils.isAopProxy` |
| 非 public 方法 | 代理模式下只对 public 生效；Spring 6.0 起类代理也支持 protected 与包可见，`private`/`static` 始终不行 | 改可见性再试 |
| `final` 类或方法 | CGLIB 生成子类，`final` 不能覆写；`final` 类不能继承 | 去 `final`，或改接口 + JDK 代理（`final` 方法仍不行） |
| 异步线程里没事务 | 连接绑在 ThreadLocal，跨线程就断 | `TransactionSynchronizationManager.isActualTransactionActive()` |
| 异常被吞 | `catch` 不抛、`finally` 里 return、抛了 checked exception | 看 `rollbackOn` 规则，加 `rollbackFor` |
| 多数据源没指定管理器 | 容器里多个 `PlatformTransactionManager`，不写名字就按类型找 | 启动期 `NoUniqueBeanDefinitionException`，或有 `@Primary` 时静默用错 |
| 类不是 Spring Bean | 自己 `new` 的对象没有代理 | 确认注解在容器管理的类上 |
| 存储引擎不支持 | MySQL 的 MyISAM 没有事务，`rollback` 是空操作 | 建表语句看 `ENGINE` |
| 只读事务里写 | 数据库层报错，或 Hibernate 静默不 flush | 去掉 `readOnly` 复现 |
| 传播行为写错 | 内层 `REQUIRES_NEW` 已提交，外层回滚 | 画一遍提交点，确认谁负责补偿 |

多数据源那条展开一下，因为它最隐蔽：`@Transactional` 不写 `transactionManager` 时，`TransactionAspectSupport#determineTransactionManager` 按类型去容器里找。找到一个就用，找到多个就抛异常；如果其中一个带 `@Primary`，那就静默用 primary。于是"给 A 库写的代码，事务开在 B 库上"这种情况不会报错，只会让 A 库的写操作变成自动提交。查的时候先看事务管理器，再看 `@Transactional` 有没有写名字。

## 八、在本仓怎么用

- **18 处 `@Transactional`** 分布在两类位置：`*InfraRepository` 和 `*AppServiceImpl`。仓储层保证"一次聚合保存"的原子性，比如 `backend/domains/content/infrastructure/src/main/java/com/drizzlepal/domains/content/infrastructure/persistence/repository/ContentInfraRepository.java` 的 `save` 里 `saveOrUpdate` 加 `replaceTags` 两步；应用服务层保证"多个聚合一起改"的原子性，比如 `backend/domains/medgo/registration/application/src/main/java/com/drizzlepal/domains/medgo/registration/application/service/RegistrationAdminAppServiceImpl.java` 的 `refundByShift`，循环退号同时释放号源。
- **需要精确边界时用 `TransactionPort`**：`execute` / `executeReadOnly` / `executeRequiresNew` / `afterCommit`。编程式的好处是边界写在调用点，读代码时不用去猜注解在哪一层、有没有被自调用绕过去。实现类 `SpringTransactionInfraPort` 用三个 `TransactionTemplate` 分别持有读写、只读、新事务三种配置，构造时一次性设好，避免每次调用都新建模板。
- **没有 `@EnableTransactionManagement`**：Boot 的 `TransactionAutoConfiguration` 会自动开，classpath 上有 `spring-boot-starter-jdbc` 或 `-data-jpa` 就注册 `DataSourceTransactionManager`。只有自己配多数据源时才需要手动声明 `@Bean` 并显式指定名字。

![getTransaction 的分支：七种传播行为在 handleExistingTransaction 里分叉](assets/spring-07-tx-propagation.svg)

![四类边界：代理、线程、异常、管理器](assets/spring-07-tx-boundaries.svg)

事务的难点从来不在注解。四个问题答不上来的时候——谁的线程、谁的连接、谁的异常、谁负责提交——加注解只是让问题更晚暴露。

---

_Spring 系列 07｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_
