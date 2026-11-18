# AOP 与事务：代理机制、切点顺序、传播行为与只读优化

> 标签：Spring、AOP、事务、动态代理、切点表达式

`@Transactional` 加在方法上，跑起来却不回滚；同一个类里互调，事务边界全失效；嵌套调用外层回滚、内层却提交了。这三个现象看着无关，根因却落在同一处：AOP 代理怎么生成、切点怎么匹配、事务管理器怎么把连接绑到线程。下面按这三条线索拆，重点是谁在什么时机做了什么。

---

## 一、代理是谁造的：DefaultAopProxyFactory 的二选一

Spring 6.x / Boot 3.x 里，`DefaultAopProxyFactory` 是代理工厂的默认实现。它的 `createAopProxy(AdvisedSupport config)` 只做一件事：**按条件决定用 JDK 动态代理还是 CGLIB**。

```java
public class DefaultAopProxyFactory implements AopProxyFactory, Serializable {

    @Override
    public AopProxy createAopProxy(AdvisedSupport config) throws AopConfigException {
        if (config.isOptimize() || config.isProxyTargetClass() || hasNoUserSuppliedProxyInterfaces(config)) {
            return new CglibAopProxy(config);
        }
        return new JdkDynamicAopProxy(config);
    }

    private boolean hasNoUserSuppliedProxyInterfaces(AdvisedSupport config) {
        return config.getProxiedInterfaces().isEmpty();
    }
}
```

三个条件任意一个为真 → CGLIB：
1. `optimize=true`（历史遗留，强制 CGLIB 以便激进内联）
2. `proxyTargetClass=true`（Boot 3.x 默认开启，`spring.aop.proxy-target-class=true`）
3. 目标类**没有实现任何用户接口**（`getProxiedInterfaces()` 为空）

反过来，只有同时满足两个条件才会走 JDK Proxy：显式配置 `proxy-target-class=false`，并且目标类至少实现了一个接口。这也解释了 Boot 3.x 里 `@Service` 类不加接口也能让 `@Transactional` 生效的原因，它默认就是 CGLIB。

### JDK 动态代理：JdkDynamicAopProxy

```java
final class JdkDynamicAopProxy implements AopProxy, InvocationHandler, Serializable {

    private final AdvisedSupport advised;

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        MethodInvocation invocation = new ReflectiveMethodInvocation(
            advised.getTargetSource().getTarget(), method, args);
        return invocation.proceed();
    }
}
```

- 实现 `InvocationHandler`，代理对象是 `Proxy.newProxyInstance()` 生成的**接口实例**。
- 只能代理接口方法。`this.method()` 走的是原始对象，绕过代理，这就是同类内部调用 `@Transactional` 失效的直接原因。
- 反射调用开销在 JDK 17+ 已极小，但依然比 CGLIB 的 FastClass 索引调用慢一丢丢。

### CGLIB 子类代理：CglibAopProxy

```java
class CglibAopProxy implements AopProxy, Serializable {

    private final AdvisedSupport advised;
    private Object[] constructorArgs;
    private Class<?>[] constructorArgTypes;

    @Override
    public Object getProxy(ClassLoader classLoader) {
        Enhancer enhancer = new Enhancer();
        enhancer.setSuperclass(advised.getTargetClass());
        enhancer.setInterfaces(AopProxyUtils.completeProxiedInterfaces(advised));
        enhancer.setCallbackFilter(new ProxyCallbackFilter(advised.getAdvisors()));
        enhancer.setCallbacks(new Callback[] {
            new DynamicAdvisedInterceptor(this),   // 拦截器
            NoOp.INSTANCE,                         // 非拦截方法直通
            FixedValue.INSTANCE,                   // toString/equals/hashCode
            Dispatcher.INSTANCE,                   // 懒加载目标
        });
        return enhancer.create(constructorArgTypes, constructorArgs);
    }
}
```

- `Enhancer` 生成目标类的**子类**，重写非 final 方法植入拦截逻辑。
- `DynamicAdvisedInterceptor.intercept()` 里用 `FastClass` 索引调用目标方法，**无反射开销**。
- **限制**：`final` 类、`final` 方法、`private` 方法、`static` 方法都无法重写 → 无法代理。Boot 里碰到这类方法加 `@Transactional` 直接不生效，**也不报错**。

---

## 二、切点表达式怎么匹配、怎么排序

切点（Pointcut）决定“哪些方法被拦截”。Spring 把表达式解析成 `Pointcut`，运行时调 `matches(Method, Class<?>)` 判断。

### 常用表达式与优先级

| 表达式 | 含义 | 典型场景 |
|--------|------|----------|
| `execution(* com..service..*.*(..))` | 匹配 service 包下所有方法 | 业务层统一切面 |
| `within(com..service..*)` | 匹配 service 包下所有类的所有方法 | 比 execution 粗，性能稍好 |
| `@annotation(org.springframework.transaction.annotation.Transactional)` | 带此注解的方法 | 声明式事务的标准切点 |
| `bean(orderService)` | Bean 名为 orderService | 极少数只针对单 Bean |

解析时，`PointcutParser.parsePointcutExpression()` 先把字符串交给 `AspectJExpressionPointcut`，编译成 `PointcutExpression`，运行时再由 `ShadowMatch` 判定是否匹配。

### 执行顺序：@Order 数值小 → 先执行

多个切面匹配同一方法时，**先匹配的切面外层包裹后匹配的**（洋葱模型）。排序规则：

1. 实现 `Ordered` 接口或标 `@Order`：**数值越小越靠外**（先执行）。
2. 同 Order 值：**按 Bean 定义顺序**（`BeanFactory` 解析顺序，`@ComponentScan` 扫描顺序、配置类声明顺序）。
3. 无序 Bean：在所有有序 Bean 之后，按定义顺序。

```java
@Aspect
@Order(1)  // 最外层：先进最后出
public class LoggingAspect { … }

@Aspect
@Order(2)  // 中间层
public class MetricsAspect { … }

// @Transactional 内部用的 TransactionInterceptor
// order = Integer.MAX_VALUE - 1（几乎最后执行，离目标方法最近）
```

同一个方法上同时挂 `@Transactional` 和自定义 `@Around`，日志打出来的顺序是这样的：
```
LoggingAspect 前 → MetricsAspect 前 → TransactionInterceptor 开事务 → 目标方法 → TransactionInterceptor 提交/回滚 → MetricsAspect 后 → LoggingAspect 后
```

---

## 三、事务拦截器：TransactionInterceptor 与 TransactionAspectSupport

`@Transactional` 不是魔法，它是 `TransactionAttributeSourceAdvisor` 持有一个 `TransactionInterceptor`。拦截器继承 `TransactionAspectSupport`，核心逻辑在 `invokeWithinTransaction()`：

```java
protected Object invokeWithinTransaction(Method method, Class<?> targetClass,
                                         final InvocationCallback invocation) throws Throwable {

    TransactionAttributeSource tas = getTransactionAttributeSource();
    TransactionAttribute txAttr = tas.getTransactionAttribute(method, targetClass);
    if (txAttr == null) {
        return invocation.proceedWithInvocation(); // 无事务属性，直接执行
    }

    PlatformTransactionManager tm = determineTransactionManager(txAttr);
    String joinpointIdentification = methodIdentification(method, targetClass);

    if (txAttr.getPropagationBehavior() == TransactionDefinition.PROPAGATION_MANDATORY) {
        // MANDATORY：必须在事务中
        TransactionSynchronizationManager.requireTransaction(txAttr);
    }

    // 核心：获取或创建事务
    TransactionStatus status = tm.getTransaction(txAttr);
    try {
        Object result = invocation.proceedWithInvocation();
        // 正常返回 → 提交（或标记只读）
        commitTransactionAfterReturning(status);
        return result;
    } catch (Throwable ex) {
        // 异常 → 判断是否回滚
        completeTransactionAfterThrowing(status, ex);
        throw ex;
    } finally {
        cleanupTransactionInfo(status);
    }
}
```

关键点：
- `TransactionAttribute` 封装了**传播行为、隔离级别、只读标记、超时、回滚规则**。
- `PlatformTransactionManager.getTransaction()` 里，`DataSourceTransactionManager` 会从 `DataSource` 拿 `Connection`，关闭 `autoCommit`，绑定到 `TransactionSynchronizationManager`（ThreadLocal）。
- `TransactionSynchronizationManager` 还持有**同步资源**（Hibernate Session、MyBatis SqlSession）、**事务同步器**（`TransactionSynchronization` 回调：提交前/后、回滚前/后）。

---

## 四、七种传播行为：物理事务 vs 逻辑事务

| 传播行为 | 物理事务 | 典型用途 | 坑点 |
|----------|----------|----------|------|
| `REQUIRED`（默认） | 共用外层物理事务 | 绝大多数业务 | 内层抛异常标记 `rollbackOnly`，外层提交时会 `UnexpectedRollbackException` |
| `REQUIRES_NEW` | **新建物理事务**，挂起外层 | 审计日志、独立计费 | 外层回滚不影响内层已提交数据；需数据源支持多连接 |
| `NESTED` | **Savepoint 嵌套**（同一物理事务） | 部分回滚 | 需 JDBC 3.0 Savepoint 支持；MySQL/PostgreSQL OK，Oracle 需配置 |
| `SUPPORTS` | 有则加入，无则非事务 | 只读查询 | 非事务运行时读到脏数据 |
| `NOT_SUPPORTED` | 挂起事务，非事务运行 | 发短信、写外部日志 | 挂起/恢复有开销 |
| `MANDATORY` | 必须在事务中 | 强制事务上下文 | 无事务直接抛 `IllegalTransactionStateException` |
| `NEVER` | 必须非事务 | 明确禁止事务 | 有事务直接抛异常 |

### 嵌套 REQUIRED 的 `rollbackOnly` 陷阱

```java
@Transactional
public void outer() {
    inner(); // REQUIRED，同一物理事务
    // inner 抛 RuntimeException 被 catch 吞掉了
    // 但 inner 已把 TransactionSynchronizationManager 标记 rollbackOnly=true
}
@Transactional
public void inner() {
    try { risky(); } catch (Exception e) { log.warn("ignored"); }
}
```

`outer` 提交时抛 `UnexpectedRollbackException: Transaction silently rolled back because it has been marked as rollback-only`。**原因**：同一物理事务只有一个 `TransactionStatus`，`setRollbackOnly()` 是全局的。解法：
- 内层别吞异常，或显式 `TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()` 后再抛。
- 改 `REQUIRES_NEW`（新物理事务）或 `NESTED`（Savepoint）。

### NESTED 与 Savepoint

```java
@Transactional(propagation = Propagation.NESTED)
public void nestedSavepoint() {
    // 内层回滚到保存点，外层可继续提交
}
```

`DataSourceTransactionManager` 里 `doBegin()` 对 `NESTED` 调 `con.setSavepoint()`，回滚时 `con.rollback(savepoint)`。**前提**：连接池不缓存已关闭的 `Connection`，且驱动支持 `Savepoint`（HikariCP + MySQL/PostgreSQL 默认支持）。

---

## 五、隔离级别：数据库决定，框架只传参

`@Transactional(isolation = Isolation.READ_COMMITTED)` 最终调 `Connection.setTransactionIsolation()`。Spring 定义的五个级别对应 JDBC 常量：

| Spring 常量 | JDBC 常量 | 典型数据库默认 |
|-------------|-----------|----------------|
| `DEFAULT` | 无（用数据库默认） | MySQL: REPEATABLE_READ, PG: READ_COMMITTED |
| `READ_UNCOMMITTED` | `TRANSACTION_READ_UNCOMMITTED` | 脏读 |
| `READ_COMMITTED` | `TRANSACTION_READ_COMMITTED` | 不可重复读 |
| `REPEATABLE_READ` | `TRANSACTION_REPEATABLE_READ` | 幻读（MySQL 靠 Next-Key Lock 避免） |
| `SERIALIZABLE` | `TRANSACTION_SERIALIZABLE` | 串行化，性能最差 |

隔离级别只在物理事务开始时生效。`REQUIRED` 嵌套时，内层指定的隔离级别会被直接忽略，因为它复用的是外层那个 `Connection`；只有 `REQUIRES_NEW`、`NESTED` 能真正应用新隔离级别。

---

## 六、只读优化：readOnly=true 到底做了什么

```java
@Transactional(readOnly = true)
public List<Order> listOrders() { … }
```

`readOnly = true` 不等于把数据库切到只读事务。Spring 在这一层做三件事：

1. **标记 `TransactionDefinition.isReadOnly()`** → `DataSourceTransactionManager` 在 `getTransaction()` 里：
   - `connection.setReadOnly(true)`（JDBC 标准，但**多数驱动不生效**，MySQL Connector/J 8.0+ 仅作提示）。
   - `connection.setTransactionIsolation(READ_COMMITTED)`（可配置 `spring.datasource.hikari.transaction-isolation`）。
2. **Hibernate/JPA 层面**：`Session.setFlushMode(FlushMode.MANUAL)`，禁用脏检查与自动 flush，查询可走二级缓存。
3. **MyBatis 无感知**：除非自己在拦截器里读 `TransactionSynchronizationManager.isCurrentTransactionReadOnly()`。

嵌套时还有几种容易漏掉的情况：
- 外层 `readOnly=true`，内层 `REQUIRED` 无显式注解 → **继承外层只读**，内层若做写操作会在 flush 时抛异常（Hibernate）或静默失败（JDBC 只读连接）。
- 内层显式 `@Transactional(readOnly=false)` → **覆盖外层**，新建 `TransactionAttribute` 覆盖只读标记。
- `REQUIRES_NEW` 独立评估，不受外层只读影响。

---

## 七、回滚规则：rollbackFor 与 noRollbackFor

默认只回滚 `RuntimeException` 和 `Error`。**受检异常不回滚**：

```java
@Transactional(rollbackFor = {BizException.class, IOException.class})
public void transfer() throws BizException { … }
```

`TransactionAttribute.rollbackOn(Throwable ex)` 里按继承链匹配：`ex instanceof rollbackFor` → 回滚；`ex instanceof noRollbackFor` → 不回滚（优先级高于 rollbackFor）。

落到写法上，两条建议：
- 业务异常统一继承 `RuntimeException`（如 `BizRuntimeException`），省去 `rollbackFor`。
- 必须用受检异常时，显式声明 `rollbackFor`，**别靠 `Throwable` 兜底**（会把 `InterruptedException` 等系统异常也回滚，导致线程中断信号丢失）。

---

## 八、编程式事务：TransactionTemplate 与 TransactionCallback

声明式不够灵活时（需在事务中穿插非事务逻辑、动态决定提交/回滚），用 `TransactionTemplate`：

```java
@Autowired PlatformTransactionManager txManager;

public void complexFlow() {
    TransactionTemplate template = new TransactionTemplate(txManager);
    template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    template.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    template.setReadOnly(false);

    String result = template.execute(status -> {
        // 事务内逻辑
        orderRepo.save(new Order());
        if (needRollback()) {
            status.setRollbackOnly(); // 标记回滚，不抛异常
            return "rolled-back";
        }
        return "committed";
    });
}
```

和声明式相比，差别在这几处：
- `TransactionCallbackWithoutResult` 无返回值；`TransactionCallback<T>` 有返回值。
- `status.setRollbackOnly()` 只是打标，**不会抛异常**，代码继续执行；声明式靠抛异常触发回滚。
- `status.isRollbackOnly()` 可查询当前标记（嵌套 REQUIRED 时外层标记也可见）。
- `status.isNewTransaction()` / `status.hasSavepoint()` 判断物理边界。

---

## 九、声明式与编程式混用的坑

### 坑 1：同一方法里混用

```java
@Transactional
public void mixed() {
    // 声明式事务已开启
    template.execute(status -> { // 编程式嵌套
        // REQUIRED：复用外层物理事务
        // 这里 setRollbackOnly() 会影响外层
    });
}
```

编程式模板若不指定 `PROPAGATION_REQUIRES_NEW`，默认 `REQUIRED`，**复用同一物理事务**。`setRollbackOnly()` 会把外层也标记回滚。

### 坑 2：TransactionTemplate 里抛异常 vs setRollbackOnly

```java
template.execute(status -> {
    if (fail) {
        status.setRollbackOnly(); // 仅标记
        return "fail";            // 正常返回，模板不再回滚
    }
});
```

`TransactionTemplate.execute()` 捕获异常才回滚；`setRollbackOnly()` 后**正常返回**，模板会**提交**事务（因为没抛异常）。**要回滚必须抛异常**，或用 `TransactionCallbackWithoutResult` 配合 `status.setRollbackOnly()` 后再抛。

### 坑 3：跨线程传播不了

```java
@Transactional
public void asyncCall() {
    executor.submit(() -> {
        // 新线程无 TransactionSynchronizationManager 绑定的连接
        repo.save(...); // 无事务！
    });
}
```

`TransactionSynchronizationManager` 是 `ThreadLocal`，**事务上下文不跨线程**。跨线程需显式传 `TransactionStatus` 或用 `TransactionTemplate` 在新线程里开新事务（`REQUIRES_NEW`）。

---

## 十、验证用的最小实验代码

仓库里可直接跑的验证类（放在 `src/test`，用 `mvnd test` 跑）：

```java
@SpringBootTest
@Transactional // 测试类事务：每个测试方法跑完自动回滚
class TransactionPropagationTest {

    @Autowired OrderService orderService;
    @Autowired PlatformTransactionManager txManager;

    @Test
    void requiredNestRollbackOnly() {
        // outer REQUIRED → inner REQUIRED → inner 抛异常 catch 吞掉
        // outer 提交时应抛 UnexpectedRollbackException
        assertThrows(UnexpectedRollbackException.class, () -> orderService.outerWithCaughtInner());
    }

    @Test
    void requiresNewIndependent() {
        // outer REQUIRED → inner REQUIRES_NEW → inner 提交 → outer 回滚
        // inner 数据应保留
        orderService.outerRollbackInnerCommit();
        assertTrue(orderRepo.existsById("inner-committed"));
    }

    @Test
    void nestedSavepointPartialRollback() {
        // outer REQUIRED → inner NESTED 回滚到保存点 → outer 继续提交
        orderService.outerWithNestedPartialRollback();
        assertTrue(orderRepo.existsById("outer-committed"));
        assertFalse(orderRepo.existsById("nested-rolled-back"));
    }

    @Test
    void readOnlyInheritance() {
        // 外层 readOnly=true，内层 REQUIRED 无注解 → 继承只读
        // 内层写操作应在 flush 时失败（Hibernate）或静默无效（JDBC）
        assertThrows(Exception.class, () -> orderService.readOnlyOuterWriteInner());
    }

    @Test
    void programmaticRollbackOnlyNoException() {
        TransactionTemplate template = new TransactionTemplate(txManager);
        String result = template.execute(status -> {
            orderRepo.save(new Order("programmatic"));
            status.setRollbackOnly();
            return "done"; // 正常返回
        });
        assertEquals("done", result);
        // 事务已提交！因为没抛异常
        assertTrue(orderRepo.existsById("programmatic"));
    }
}
```

---

## 十一、排查清单：事务不生效时按顺序查

1. **方法是 `public` 吗？** 非 public 切点匹配不到（JDK/CGLIB 都拦截不到）。
2. **是同类内部调用吗？** `this.method()` 绕过代理 → 改 `AopContext.currentProxy()` 或拆类。
3. **切点匹配到了吗？** `--debug` 看 `AnnotationTransactionAttributeSource` 解析日志，或 Actuator `/actuator/conditions` 找 `TransactionAutoConfiguration`。
4. **异常被 catch 吞了吗？** 受检异常没配 `rollbackFor` → 不回滚。
5. **数据源是事务感知的吗？** `DataSourceTransactionManager` 绑定的 `Connection` 必须来自同一 `DataSource`；多库场景需 `ChainedTransactionManager` 或 JTA。
6. **连接池自动提交关了吗？** HikariCP 默认 `autoCommit=true`，事务管理器拿连接后会 `setAutoCommit(false)`；若手动拿连接绕过管理器，事务失效。

---

![AOP 代理选择与切点匹配](assets/spring-04-aop-transaction.svg)

![事务传播行为嵌套关系](assets/spring-04-tx-propagation.svg)

---

_Spring 系列 04｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_