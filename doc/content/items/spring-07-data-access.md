# 数据访问与事务：从 JdbcTemplate 到 Spring Data JPA，再到多数据源路由

> 标签：JdbcTemplate、NamedParameterJdbcTemplate、事务管理、@Transactional、PlatformTransactionManager、JPA、Hibernate、Spring Data JPA、QueryDSL、AbstractRoutingDataSource

数据访问层是业务代码最容易写成污水池的地方：SQL 散落在 Service 里、事务边界靠直觉划、多数据源靠 ThreadLocal 硬切。Spring 在这四件事上各给了一层抽象，`JdbcTemplate` 管怎么执行 SQL，事务抽象管哪里开、哪里提交，Spring Data JPA 管少写 CRUD，`AbstractRoutingDataSource` 管运行时切数据源。

这篇把每层的核心类、扩展点、常见坑过一遍。不列 API 表，讲机制：`JdbcTemplate` 怎么拿连接、怎么防漏、`PlatformTransactionManager` 怎么和连接绑定、`@Transactional` 传播/隔离/只读/回滚在 AOP 里怎么拦截、`SimpleJpaRepository` 怎么生成查询、`AbstractRoutingDataSource` 怎么在 `determineCurrentLookupKey` 里不踩坑。最后给两张图：一张是事务同步管理器与连接持有器的交互，一张是多数据源路由的决定链路。

---

## 一、JdbcTemplate：连接、语句、结果集的标准化包装

`JdbcTemplate` 是 Spring JDBC 的核心，**线程安全、无状态**，单例注入即可。它不管理连接池，只从 `DataSource` 拿连接、用完还回去。

```java
@Repository
public class OrderJdbcRepository {

    private final JdbcTemplate jdbc;

    public OrderJdbcRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Order> findById(Long id) {
        return Optional.ofNullable(jdbc.queryForObject(
                "SELECT id, user_id, total_amount, status, created_at FROM orders WHERE id = ?",
                (rs, rowNum) -> new Order(
                        rs.getLong("id"),
                        rs.getLong("user_id"),
                        rs.getBigDecimal("total_amount"),
                        rs.getString("status"),
                        rs.getTimestamp("created_at").toLocalDateTime()
                ),
                id
        ));
    }

    public List<Order> findByUserId(Long userId) {
        return jdbc.query(
                "SELECT id, user_id, total_amount, status, created_at FROM orders WHERE user_id = ? ORDER BY created_at DESC",
                (rs, rowNum) -> new Order(...),
                userId
        );
    }

    public Long insert(Order order) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO orders (user_id, total_amount, status, created_at) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, order.getUserId());
            ps.setBigDecimal(2, order.getTotalAmount());
            ps.setString(3, order.getStatus());
            ps.setTimestamp(4, Timestamp.valueOf(order.getCreatedAt()));
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    public int updateStatus(Long id, String status) {
        return jdbc.update(
                "UPDATE orders SET status = ? WHERE id = ?",
                status, id
        );
    }
}
```

`query` 走一遍 `execute` 的回调，最能看清这一层到底做了什么：

```java
public <T> List<T> query(String sql, RowMapper<T> rowMapper, Object... args) {
    return execute((Connection con) -> {
        PreparedStatement ps = con.prepareStatement(sql);
        try {
            new PreparedStatementSetterFactory(args).setValues(ps);
            ResultSet rs = ps.executeQuery();
            try {
                List<T> results = new ArrayList<>();
                int rowNum = 0;
                while (rs.next()) {
                    results.add(rowMapper.mapRow(rs, rowNum++));
                }
                return results;
            }
            finally {
                JdbcUtils.closeResultSet(rs);
            }
        }
        finally {
            JdbcUtils.closeStatement(ps);
        }
    });
}
```

```java
public <T> T execute(ConnectionCallback<T> action) {
    Connection con = DataSourceUtils.getConnection(getDataSource());
    try {
        Connection conToUse = con;
        if (isNativeJdbcExtractor() != null) {
            conToUse = nativeJdbcExtractor.getNativeConnection(con);
        }
        return action.doInConnection(conToUse);
    }
    catch (SQLException ex) {
        throw getExceptionTranslator().translate("execute", sql, ex);
    }
    finally {
        DataSourceUtils.releaseConnection(con, getDataSource());
    }
}
```

上面两个方法里有五处细节，后面几节还会反复碰到：

1. `DataSourceUtils.getConnection` / `releaseConnection` 是事务感知的。当前线程若已有事务绑定的连接（`TransactionSynchronizationManager.getResource(dataSource)`），直接复用，不从池里再拿；否则从池拿新连接，用完无事务就归还，有事务则绑定到事务同步管理器。
2. 异常翻译把 `SQLException` 收进 `DataAccessException` 体系（`DuplicateKeyException`、`DataIntegrityViolationException`、`CannotAcquireLockException` 等），原始 SQL 与错误码都留在异常里，上层不用再 `catch SQLException`。
3. `PreparedStatementCreator` 负责创建 `PreparedStatement`（可指定 `RETURN_GENERATED_KEYS`），`PreparedStatementSetter` 只管绑定参数；两者分开之后，`update(PreparedStatementCreator, KeyHolder)` 才能把自增键写回来。
4. `RowMapper` 逐行映射，`ResultSetExtractor` 拿整个 `ResultSet` 一次处理，复杂聚合和游标流式读取走后者。
5. `fetchSize`、`maxRows`、`queryTimeout` 可以在 `JdbcTemplate` 实例上全局设，也可以单次 `query(connection -> { ps.setFetchSize(100); ... })` 覆盖。

---

## 二、NamedParameterJdbcTemplate：具名参数与批量操作

`NamedParameterJdbcTemplate` 包装 `JdbcTemplate`，把 `:name` / `:name1, :name2` 占位符转成 `?`，再委托给底层 `JdbcTemplate`。

```java
@Repository
public class OrderNamedRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public OrderNamedRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Order> findByStatusAndDateRange(String status, LocalDateTime start, LocalDateTime end) {
        Map<String, Object> params = Map.of(
                "status", status,
                "start", start,
                "end", end
        );
        return jdbc.query(
                "SELECT * FROM orders WHERE status = :status AND created_at BETWEEN :start AND :end",
                params,
                (rs, rowNum) -> mapRow(rs)
        );
    }

    public int[] batchInsert(List<Order> orders) {
        SqlParameterSource[] batch = orders.stream()
                .map(o -> new MapSqlParameterSource()
                        .addValue("user_id", o.getUserId())
                        .addValue("total_amount", o.getTotalAmount())
                        .addValue("status", o.getStatus())
                        .addValue("created_at", o.getCreatedAt()))
                .toArray(SqlParameterSource[]::new);
        return jdbc.batchUpdate(
                "INSERT INTO orders (user_id, total_amount, status, created_at) VALUES (:user_id, :total_amount, :status, :created_at)",
                batch
        );
    }
}
```

批处理有几个细节绕不开：

- `batchUpdate` 返回 `int[]`，每条受影响行数；若驱动/JDBC 不支持真正批量，会回退逐条执行（`rewriteBatchedStatements=true` 在 MySQL URL 开启真批量）。
- `SqlParameterSource` 实现：`MapSqlParameterSource`（Map）、`BeanPropertySqlParameterSource`（JavaBean）、`ArraySqlParameterSource`（数组）。
- 单次 `batchUpdate` 超过 1000 条就建议分批，否则一个大事务会带来锁升级和 Binlog 膨胀。

```java
public void batchInsertLarge(List<Order> orders) {
    int batchSize = 500;
    for (int i = 0; i < orders.size(); i += batchSize) {
        List<Order> batch = orders.subList(i, Math.min(i + batchSize, orders.size()));
        jdbc.batchUpdate(sql, toParamSources(batch));
    }
}
```

---

## 三、SimpleJdbcInsert / SimpleJdbcCall：元数据驱动的插入与存储过程

不想写 `INSERT` 列名？`SimpleJdbcInsert` 读表元数据自动生成。

```java
@Repository
public class OrderSimpleRepository {

    private final SimpleJdbcInsert insertOrder;

    public OrderSimpleRepository(DataSource dataSource) {
        this.insertOrder = new SimpleJdbcInsert(dataSource)
                .withTableName("orders")
                .usingGeneratedKeyColumns("id");  // 自增键列名
    }

    public Long insert(Order order) {
        Number id = insertOrder.executeAndReturnKey(Map.of(
                "user_id", order.getUserId(),
                "total_amount", order.getTotalAmount(),
                "status", order.getStatus(),
                "created_at", order.getCreatedAt()
        ));
        return id.longValue();
    }
}
```

要调存储过程或函数时，`SimpleJdbcCall` 把参数声明和结果映射一起兜住：

```java
SimpleJdbcCall call = new SimpleJdbcCall(dataSource)
        .withProcedureName("calculate_order_total")
        .withoutProcedureColumnMetaDataAccess()  // 避免每次查元数据，手动声明
        .declareParameters(
                new SqlParameter("p_user_id", Types.BIGINT),
                new SqlOutParameter("p_total", Types.DECIMAL)
        );

Map<String, Object> result = call.execute(Map.of("p_user_id", 123L));
BigDecimal total = (BigDecimal) result.get("p_total");
```

---

## 四、事务抽象：PlatformTransactionManager 与 TransactionSynchronizationManager

Spring 事务的核心接口只有三个：

```java
public interface PlatformTransactionManager {
    TransactionStatus getTransaction(TransactionDefinition definition) throws TransactionException;
    void commit(TransactionStatus status) throws TransactionException;
    void rollback(TransactionStatus status) throws TransactionException;
}

public interface TransactionDefinition {
    int getPropagationBehavior();   // REQUIRED, REQUIRES_NEW, NESTED, SUPPORTS, NOT_SUPPORTED, NEVER, MANDATORY
    int getIsolationLevel();        // DEFAULT, READ_UNCOMMITTED, READ_COMMITTED, REPEATABLE_READ, SERIALIZABLE
    boolean isReadOnly();           // 只读优化提示
    int getTimeout();               // 超时秒数，-1 使用默认
    String getName();               // 事务名称（用于监控、嵌套事务标识）
}

public interface TransactionStatus extends SavepointManager, Flushable {
    boolean isNewTransaction();
    boolean hasSavepoint();
    void setRollbackOnly();
    boolean isRollbackOnly();
    void flush();                   // JPA/Hibernate 同步刷新
    // SavepointManager: createSavepoint(), rollbackToSavepoint(), releaseSavepoint()
}
```

`DataSourceTransactionManager` 开事务时依次做下面四件事，顺序不能换：

```java
@Override
protected Connection getTransactionalConnection(DataSource dataSource) throws DataAccessException {
    // 1. 从 TransactionSynchronizationManager 取当前线程绑定的 ConnectionHolder
    ConnectionHolder conHolder = (ConnectionHolder) TransactionSynchronizationManager.getResource(dataSource);
    if (conHolder != null && !conHolder.isSynchronizedWithTransaction()) {
        // 连接存在但未绑定到当前事务（如 REQUIRES_NEW 挂起外层事务）
        // ...
    }
    if (conHolder != null) {
        // 已有事务绑定的连接，直接复用
        conHolder.requested();
        return conHolder.getConnection();
    }
    // 2. 无绑定连接，从池拿新连接
    Connection con = DataSourceUtils.getConnection(dataSource);
    // 3. 设置隔离级别、只读、自动提交=false
    prepareTransactionalConnection(con, definition);
    // 4. 包装成 ConnectionHolder 绑定到事务同步管理器
    ConnectionHolder holder = new ConnectionHolder(con);
    holder.setSynchronizedWithTransaction(true);
    TransactionSynchronizationManager.bindResource(dataSource, holder);
    return con;
}
```

事务同步管理器本身就是一个 `ThreadLocal<Map<DataSource, Object>>`，键是 `DataSource` 实例（或其 `toString()`），值是 `ConnectionHolder` / `SessionHolder` / 自定义资源持有器。

> 多数据源时这里有个容易忽略的约束：**同一个 `DataSource` 实例**在同一线程只能绑定一个连接。两个 `DataSourceTransactionManager` 如果共享同一个 `DataSource` Bean，事务边界会互相干扰，必须每数据源一个 `PlatformTransactionManager` Bean，用 `@Transactional("orderTxManager")` 指定。

---

## 五、@Transactional：AOP 拦截与属性语义

`@Transactional` 由 `TransactionInterceptor`（`BeanFactoryTransactionAttributeSourceAdvisor`）拦截，**只对 public 方法生效**（非 public 需开启 `proxy-target-class=true` 且用 CGLIB，但仍不推荐）。

```java
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface Transactional {
    String value() default "";                    // 事务管理器 Bean 名
    String[] label() default {};                  // 标签，用于分类监控
    Propagation propagation() default Propagation.REQUIRED;
    Isolation isolation() default Isolation.DEFAULT;
    int timeout() default -1;
    boolean readOnly() default false;
    Class<? extends Throwable>[] rollbackFor() default {};
    String[] rollbackForClassName() default {};
    Class<? extends Throwable>[] noRollbackFor() default {};
    String[] noRollbackForClassName() default {};
}
```

### 传播行为

| 枚举 | 语义 | 典型场景 |
|------|------|----------|
| `REQUIRED` | 有事务加入，无则新建 | 90% 业务方法默认 |
| `SUPPORTS` | 有事务加入，无则非事务运行 | 只读查询、幂等校验 |
| `MANDATORY` | 必须在事务中运行，否则抛异常 | 核心写操作强制事务 |
| `REQUIRES_NEW` | **挂起当前事务，新建独立事务** | 审计日志、补偿记录、独立计数器 |
| `NOT_SUPPORTED` | 挂起当前事务，非事务运行 | 大批量只读导出、外部 API 调用 |
| `NEVER` | 不得在事务中运行，否则抛异常 | 禁用事务的迁移脚本 |
| `NESTED` | **JDBC Savepoint 嵌套事务**，回滚到保存点 | 单表多步操作部分回滚 |

两者的差别在连接和保存点，不在枚举名字上：

- `REQUIRES_NEW`：物理新连接、新事务，**外层事务挂起**（连接从 `TransactionSynchronizationManager` 解绑），内层提交/回滚不影响外层。需数据源支持多连接。
- `NESTED`：同一连接，`connection.setSavepoint()`，**仅 JDBC 支持**（`DataSourceTransactionManager`），JPA/Hibernate 不支持。内层回滚到 Savepoint，外层可继续。

### 隔离级别

| 级别 | 脏读 | 不可重复读 | 幻读 | 实现方式 |
|------|------|------------|------|----------|
| `READ_UNCOMMITTED` | 可能 | 可能 | 可能 | `SET TRANSACTION ISOLATION LEVEL READ UNCOMMITTED` |
| `READ_COMMITTED` | 不可能 | 可能 | 可能 | 多数据库默认（MySQL InnoDB、PostgreSQL、SQL Server） |
| `REPEATABLE_READ` | 不可能 | 不可能 | 可能 | MySQL InnoDB 默快照读实现（MVCC） |
| `SERIALIZABLE` | 不可能 | 不可能 | 不可能 | 表锁/范围锁，并发最低 |

> 实测下来，MySQL InnoDB `REPEATABLE_READ` 下 `SELECT ... FOR UPDATE` / `LOCK IN SHARE MODE` 会加**记录锁/间隙锁/Next-Key Lock**，幻读在“当前读”下被阻止，但“快照读”仍可能见到新插入行。Spring `@Transactional(isolation = Isolation.REPEATABLE_READ)` 只设置会话隔离级别，**不自动加锁**，业务需显式 `FOR UPDATE`。

### 只读优化

`readOnly = true` 落到三层，效果各不一样：

1. JDBC 层调 `connection.setReadOnly(true)`，驱动可能据此拒绝写操作、优化执行计划（MySQL 还要 `readOnlyPropagatesToServer=true`）。
2. Hibernate 把 `FlushMode` 设成 `MANUAL`，脏检查跳过，`Session` 不刷新。
3. `DataSourceTransactionManager` 在 `prepareTransactionalConnection` 里设置只读标志，但不强制回滚写操作，真正拦住写的是数据库。

### 回滚规则

默认只有未检异常和 `Error` 触发回滚，受检异常不回滚。

```java
@Transactional(rollbackFor = {BusinessException.class, IOException.class},
               noRollbackFor = {ValidationException.class})
public void process(Order order) { ... }
```

回滚规则上有两个年年有人踩的坑：

- `try-catch` 吞掉异常 → 事务**不回滚**（拦截器没见到异常）。要么不 catch、要么 `TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()`。
- `@Transactional` 在**同类内部调用**失效（代理不拦截 `this.method()`），解法：拆类、注入自己、或 `AopContext.currentProxy()`（需 `exposeProxy=true`）。

---

## 六、编程式事务：TransactionTemplate 与 TransactionOperator

不想用 AOP，或需在非 Spring Bean 里控制事务边界：

```java
@Service
public class OrderService {

    private final TransactionTemplate txTemplate;

    public OrderService(PlatformTransactionManager txManager) {
        this.txTemplate = new TransactionTemplate(txManager);
        this.txTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.txTemplate.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        this.txTemplate.setTimeout(30);
    }

    public Long createWithAudit(Order order) {
        return txTemplate.execute(status -> {
            Long id = orderRepository.insert(order);
            auditLogRepository.insert(new AuditLog("CREATE_ORDER", id, LocalDateTime.now()));
            return id;
        });
    }

    // 反应式：TransactionOperator (Spring 6+)
    private final TransactionOperator txOperator;

    public Mono<Long> createReactive(Order order) {
        return txOperator.transactional(
                TransactionDefinition.withDefaults()
                        .propagation(Propagation.REQUIRED)
                        .isolation(Isolation.READ_COMMITTED)
                        .readOnly(false),
                status -> orderRepository.insertReactive(order)
        );
    }
}
```

`TransactionTemplate.execute` 的返回值就是方法返回值，抛异常自动回滚；`setRollbackOnly()` 只打标记，不抛异常。

---

## 七、JPA / Hibernate 集成：EntityManagerFactory 与 LocalContainerEntityManagerFactoryBean

Spring 不强制用 JPA，但 `spring-boot-starter-data-jpa` 自动配置了：

```java
@Configuration
@EnableJpaRepositories(basePackages = "com.example.repository")
@EntityScan(basePackages = "com.example.domain")
public class JpaConfig {

    @Bean
    public LocalContainerEntityManagerFactoryBean entityManagerFactory(
            DataSource dataSource,
            JpaVendorAdapter jpaVendorAdapter,
            Map<String, Object> jpaProperties) {

        LocalContainerEntityManagerFactoryBean emf = new LocalContainerEntityManagerFactoryBean();
        emf.setDataSource(dataSource);
        emf.setJpaVendorAdapter(jpaVendorAdapter);  // HibernateJpaVendorAdapter
        emf.setPackagesToScan("com.example.domain");
        emf.setJpaPropertyMap(jpaProperties);
        return emf;
    }

    @Bean
    public PlatformTransactionManager transactionManager(EntityManagerFactory emf) {
        return new JpaTransactionManager(emf);
    }
}
```

这几个 Bean 的生命周期差别很大，弄混了后面全是麻烦：

- `EntityManagerFactory`：线程安全，重量级，应用启动创建一次
- `EntityManager`：**非线程安全**，对应一个持久化上下文（一级缓存），请求级/事务级
- `JpaTransactionManager`：`getTransaction` 时从 `EntityManagerFactory` 开 `EntityManager`，绑定到 `TransactionSynchronizationManager`（键是 `EntityManagerFactory`），`commit` 时 `flush` + `commit`，`rollback` 时 `rollback`，最后 `close`

`OpenEntityManagerInView` 在 Boot 里默认就开着（`spring.jpa.open-in-view=true`），它的代价值得单独说：

- 拦截器在 `preHandle` 开 `EntityManager` 绑定到线程，`postHandle`/`afterCompletion` 关闭
- 允许视图层（Thymeleaf、JSON 序列化）懒加载关联，**但延长了持久化上下文生命周期**，易导致 N+1、连接泄漏、长事务
- 一般建议关掉（`spring.jpa.open-in-view=false`），让 Service 层在 `@Transactional` 里把需要的关联 `fetch` 完，或者用 `JOIN FETCH` 一次查好

---

## 八、Spring Data JPA Repository：从接口到实现的生成链路

```java
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    List<Order> findByUserIdAndStatus(Long userId, String status);

    @Query("SELECT o FROM Order o WHERE o.userId = :userId AND o.createdAt BETWEEN :start AND :end")
    Page<Order> findByUserIdAndDateRange(@Param("userId") Long userId,
                                          @Param("start") LocalDateTime start,
                                          @Param("end") LocalDateTime end,
                                          Pageable pageable);

    @Modifying
    @Query("UPDATE Order o SET o.status = :status WHERE o.id = :id")
    int updateStatus(@Param("id") Long id, @Param("status") String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Order> findByIdForUpdate(Long id);
}
```

这些接口要等运行时才变成实现类，链路是：

1. `JpaRepositoryFactoryBean` → `JpaRepositoryFactory` → `getTargetRepository`
2. 解析接口方法：
   - 查询方法：`PartTree` 解析方法名 → `JpaQueryCreator` → `CriteriaQuery` / JPQL
   - `@Query`：直接解析 JPQL/SQL（`nativeQuery = true`）
   - `@Modifying`：标记为更新/删除，执行 `executeUpdate`
   - `Pageable`/`Sort`：翻译成 `LIMIT/OFFSET` / `ORDER BY`
3. 返回 `SimpleJpaRepository` 实例（或自定义 `BaseRepository` 实现）

`SimpleJpaRepository` 是这些接口方法最后的去处，核心方法长这样：

```java
@Transactional(readOnly = true)
public class SimpleJpaRepository<T, ID> implements JpaRepositoryImplementation<T, ID> {

    private final JpaEntityInformation<T, ID> entityInformation;
    private final EntityManager em;

    @Override
    public List<T> findAll() {
        return getQuery(null, Sort.unsorted()).getResultList();
    }

    @Override
    public Page<T> findAll(Pageable pageable) {
        return new PageImpl<>(getQuery(null, pageable).getResultList(), pageable, count());
    }

    @Transactional
    @Override
    public <S extends T> S save(S entity) {
        if (entityInformation.isNew(entity)) {
            em.persist(entity);
            return entity;
        }
        else {
            return em.merge(entity);
        }
    }

    @Transactional
    @Override
    public void deleteById(ID id) {
        delete(findById(id).orElseThrow());
    }
}
```

每个 Repository 重复写同一批通用方法很烦，可以连基类一起换掉：

```java
public interface BaseRepository<T, ID> extends JpaRepository<T, ID> {
    Optional<T> findByIdForUpdate(ID id);
}

public class BaseRepositoryImpl<T, ID> extends SimpleJpaRepository<T, ID> implements BaseRepository<T, ID> {

    private final EntityManager em;

    public BaseRepositoryImpl(JpaEntityInformation<T, ID> entityInformation, EntityManager em) {
        super(entityInformation, em);
        this.em = em;
    }

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    public Optional<T> findByIdForUpdate(ID id) {
        return findById(id);
    }
}

@EnableJpaRepositories(repositoryBaseClass = BaseRepositoryImpl.class)
public class JpaConfig { ... }
```

---

## 九、QueryDSL：类型安全查询，替代 Criteria API

Criteria API 冗长且易错，QueryDSL 生成 `QType` 元模型，查询像写 Java：

```java
@Repository
public class OrderQueryRepository {

    private final JPAQueryFactory queryFactory;

    public OrderQueryRepository(EntityManager em) {
        this.queryFactory = new JPAQueryFactory(em);
    }

    public List<Order> findByUserIdAndStatusIn(Long userId, List<String> statuses, Pageable pageable) {
        QOrder order = QOrder.order;
        return queryFactory.selectFrom(order)
                .where(order.userId.eq(userId)
                        .and(order.status.in(statuses)))
                .orderBy(order.createdAt.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();
    }

    public Page<Order> findByUserIdWithTotal(Long userId, Pageable pageable) {
        QOrder order = QOrder.order;
        List<Order> content = queryFactory.selectFrom(order)
                .where(order.userId.eq(userId))
                .orderBy(order.createdAt.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory.select(order.count())
                .from(order)
                .where(order.userId.eq(userId))
                .fetchOne();

        return new PageImpl<>(content, pageable, total != null ? total : 0);
    }

    // 复杂聚合：用户订单金额统计
    public List<UserOrderSummary> sumAmountByUser(LocalDateTime start, LocalDateTime end) {
        QOrder order = QOrder.order;
        QUser user = QUser.user;

        return queryFactory.select(Projections.constructor(UserOrderSummary.class,
                        user.id, user.username, order.totalAmount.sum().coalesce(BigDecimal.ZERO)))
                .from(order)
                .join(user).on(order.userId.eq(user.id))
                .where(order.createdAt.between(start, end))
                .groupBy(user.id, user.username)
                .fetch();
    }
}
```

QType 不会自己出现，得在 `annotationProcessorPaths` 里配上 `com.querydsl:querydsl-apt`（JPA），编译期生成 `target/generated-sources/annotations/QOrder.java` 之类的元模型类。

---

## 十、多数据源与 AbstractRoutingDataSource：运行时切换数据源

需要路由的场合通常有三种：主库写、从库读；多租户按租户 ID 落到不同 Schema 或库；分库分表按 Sharding Key 路由。

### 1. 主从路由：`AbstractRoutingDataSource` + `ThreadLocal`

```java
public class MasterSlaveRoutingDataSource extends AbstractRoutingDataSource {

    private static final ThreadLocal<DataSourceType> holder = new ThreadLocal<>();

    public static void useMaster() { holder.set(DataSourceType.MASTER); }
    public static void useSlave() { holder.set(DataSourceType.SLAVE); }
    public static void clear() { holder.remove(); }

    @Override
    protected Object determineCurrentLookupKey() {
        return holder.get() != null ? holder.get() : DataSourceType.MASTER;
    }

    public enum DataSourceType { MASTER, SLAVE }
}
```

装配的样子是这样：

```java
@Configuration
@MapperScan(basePackages = "com.example.mapper", sqlSessionFactoryRef = "sqlSessionFactory")
public class DataSourceConfig {

    @Bean
    @ConfigurationProperties("spring.datasource.master")
    public DataSource masterDataSource() { return DataSourceBuilder.create().build(); }

    @Bean
    @ConfigurationProperties("spring.datasource.slave")
    public DataSource slaveDataSource() { return DataSourceBuilder.create().build(); }

    @Bean
    public DataSource routingDataSource(@Qualifier("masterDataSource") DataSource master,
                                         @Qualifier("slaveDataSource") DataSource slave) {
        MasterSlaveRoutingDataSource rds = new MasterSlaveRoutingDataSource();
        Map<Object, Object> target = new HashMap<>();
        target.put(MasterSlaveRoutingDataSource.DataSourceType.MASTER, master);
        target.put(MasterSlaveRoutingDataSource.DataSourceType.SLAVE, slave);
        rds.setTargetDataSources(target);
        rds.setDefaultTargetDataSource(master);
        return rds;
    }

    @Bean
    public PlatformTransactionManager txManager(@Qualifier("routingDataSource") DataSource routing) {
        return new DataSourceTransactionManager(routing);
    }

    @Bean
    public SqlSessionFactory sqlSessionFactory(@Qualifier("routingDataSource") DataSource ds) throws Exception {
        SqlSessionFactoryBean bean = new SqlSessionFactoryBean();
        bean.setDataSource(ds);
        return bean.getObject();
    }
}
```

手工 `useSlave()` 容易漏，交给切面按 `@Transactional(readOnly=true)` 自动路由：

```java
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)  // 要在 @Transactional 之前执行
public class DataSourceRoutingAspect {

    @Before("@annotation(readOnly) || @within(readOnly)")
    public void beforeReadOnly(Transactional readOnly) {
        if (readOnly.readOnly()) {
            MasterSlaveRoutingDataSource.useSlave();
        }
    }

    @After("@annotation(readOnly) || @within(readOnly)")
    public void afterReadOnly(Transactional readOnly) {
        if (readOnly.readOnly()) {
            MasterSlaveRoutingDataSource.clear();
        }
    }
}
```

> 这里的坑在于：`@Transactional` 开启事务时，连接**已经绑定**了。路由切面必须在它之前跑（`@Order` 更高），否则 `determineCurrentLookupKey` 返回的键对已绑定的连接无效。要在事务中途切数据源，得用 `REQUIRES_NEW` 开新事务再配合切面。

### 2. 多租户 Schema 路由：`AbstractRoutingDataSource` + `CurrentTenantIdentifierResolver`

```java
public class MultiTenantRoutingDataSource extends AbstractRoutingDataSource {

    @Override
    protected Object determineCurrentLookupKey() {
        return TenantContext.getTenantId();  // ThreadLocal 或 RequestContextHolder
    }
}
```

```java
@Configuration
public class MultiTenantConfig {

    @Bean
    public DataSource routingDataSource(DataSourceProperties properties) {
        MultiTenantRoutingDataSource rds = new MultiTenantRoutingDataSource();
        // 动态加载租户 DataSource，或启动时预加载
        Map<Object, Object> targets = tenantService.loadAllDataSources();
        rds.setTargetDataSources(targets);
        rds.setDefaultTargetDataSource(properties.initializeDataSourceBuilder().build());
        return rds;
    }

    @Bean
    public LocalContainerEntityManagerFactoryBean entityManagerFactory(
            @Qualifier("routingDataSource") DataSource routing) {
        LocalContainerEntityManagerFactoryBean emf = new LocalContainerEntityManagerFactoryBean();
        emf.setDataSource(routing);
        // Hibernate 多租户模式：SCHEMA / DATABASE / DISCRIMINATOR
        emf.getJpaPropertyMap().put("hibernate.multiTenancy", "SCHEMA");
        emf.getJpaPropertyMap().put("hibernate.multi_tenant_connection_provider", new MultiTenantConnectionProviderImpl());
        emf.getJpaPropertyMap().put("hibernate.tenant_identifier_resolver", new CurrentTenantIdentifierResolverImpl());
        return emf;
    }
}
```

Hibernate 通过 `MultiTenantConnectionProvider` 决定怎么从路由 DataSource 拿连接：

```java
public class MultiTenantConnectionProviderImpl implements MultiTenantConnectionProvider {

    private final DataSource routingDataSource;

    @Override
    public Connection getAnyConnection() throws SQLException {
        return routingDataSource.getConnection();
    }

    @Override
    public void releaseAnyConnection(Connection connection) throws SQLException {
        connection.close();
    }

    @Override
    public Connection getConnection(String tenantIdentifier) throws SQLException {
        TenantContext.setTenantId(tenantIdentifier);  // 设置路由键
        return routingDataSource.getConnection();     // AbstractRoutingDataSource 会按键找目标 DataSource
    }

    @Override
    public void releaseConnection(String tenantIdentifier, Connection connection) throws SQLException {
        TenantContext.clear();
        connection.close();
    }

    @Override
    public boolean supportsAggressiveRelease() { return true; }
}
```

---

## 十一、事务与多数据源的组合陷阱

| 场景 | 问题 | 解法 |
|------|------|------|
| 单 `@Transactional` 跨主从写读 | 事务绑定主库连接，从库读走主库 | 拆方法：写用 `@Transactional`，读用 `@Transactional(readOnly=true)` + 切面路由到从库 |
| 多租户 + JPA | `EntityManagerFactory` 共享，Schema 不同 | `hibernate.multiTenancy=SCHEMA` + `MultiTenantConnectionProvider`，每租户独立 Schema |
| 分布式事务（跨库） | 本地事务无法保证原子性 | Seata AT 模式 / TCC / Saga，不在 Spring 单机事务范畴 |
| `REQUIRES_NEW` 切数据源 | 外层事务挂起，内层新事务绑定新连接 | 切面在内层方法前 `useMaster()/useSlave()`，`@Order` 高于内层 `@Transactional` |
| 连接泄漏 | `AbstractRoutingDataSource` 返回的连接未归还 | `DataSourceUtils.releaseConnection` / `TransactionSynchronizationManager` 自动清理，**不要手动 `connection.close()`** |

---

## 十二、测试与验证

隔离级别的行为可以用两个连接直接验，下面这个测试在 MySQL 上看 `READ_COMMITTED`：

```java
@SpringBootTest
@Transactional  // 测试方法默认回滚
class IsolationLevelTest {

    @Autowired DataSource dataSource;

    @Test
    void readCommitted_seesCommittedOnly() throws SQLException {
        try (Connection c1 = dataSource.getConnection();
             Connection c2 = dataSource.getConnection()) {

            c1.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c2.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c1.setAutoCommit(false);
            c2.setAutoCommit(false);

            // c1 插入
            try (PreparedStatement ps = c1.prepareStatement("INSERT INTO test(id, val) VALUES (1, 'a')")) {
                ps.executeUpdate();
            }

            // c2 读：未提交，读不到
            try (PreparedStatement ps = c2.prepareStatement("SELECT val FROM test WHERE id = 1")) {
                ResultSet rs = ps.executeQuery();
                assertFalse(rs.next(), "READ_COMMITTED 不应读到未提交数据");
            }

            c1.commit();

            // c2 再读：已提交，读得到
            try (PreparedStatement ps = c2.prepareStatement("SELECT val FROM test WHERE id = 1")) {
                ResultSet rs = ps.executeQuery();
                assertTrue(rs.next());
                assertEquals("a", rs.getString(1));
            }
        }
    }
}
```

路由开关本身也得测，否则切错了没人知道：

```java
@SpringBootTest
class RoutingDataSourceTest {

    @Autowired MasterSlaveRoutingDataSource routingDataSource;
    @Autowired DataSource masterDataSource;
    @Autowired DataSource slaveDataSource;

    @Test
    void routeToSlaveOnReadOnly() {
        MasterSlaveRoutingDataSource.useSlave();
        try (Connection c = routingDataSource.getConnection()) {
            assertSame(slaveDataSource, unwrapDataSource(c));
        }
        finally {
            MasterSlaveRoutingDataSource.clear();
        }
    }

    private DataSource unwrapDataSource(Connection c) throws SQLException {
        if (c.isWrapperFor(HikariDataSource.class)) {
            return c.unwrap(HikariDataSource.class).getDataSource();  // 近似
        }
        return null;
    }
}
```

---

## 十三、如果继续往下读

1. `DataSourceTransactionManager.doBegin` / `doCommit` / `doRollback` 源码
2. `TransactionInterceptor.invoke` 与 `TransactionAttributeSource` 解析 `@Transactional`
3. `JpaTransactionManager.doGetTransaction` 绑定 `EntityManager`
4. `SimpleJpaRepository` 与 `QueryDslPredicateExecutor` 实现
5. `AbstractRoutingDataSource.determineCurrentLookupKey` 与 `DataSourceUtils` 交互
6. Hibernate `MultiTenantConnectionProvider` 与 `CurrentTenantIdentifierResolver` 契约
7. Seata AT 模式：`GlobalTransactionScanner`、undo_log 表、SQL 解析与行锁代理

---

![事务同步管理器：PlatformTransactionManager → TransactionSynchronizationManager → ConnectionHolder / SessionHolder → DataSource / EntityManagerFactory](assets/spring-07-transaction.svg)

![多数据源路由：AbstractRoutingDataSource.determineCurrentLookupKey → ThreadLocal / TenantContext → 目标 DataSource → 事务绑定连接](assets/spring-07-routing.svg)

---

_Spring 系列 07｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_