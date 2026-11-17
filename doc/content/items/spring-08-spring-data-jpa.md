# Spring Data JPA：从 Repository 接口到查询执行的完整链路

> 标签：Spring、Spring Data JPA、Repository、查询方法、Specification、EntityGraph、乐观锁

Spring Data JPA 不是 JPA 的再封装，而是把「写 Repository 接口」这件事变成了编程模型。你定义接口，框架在启动时生成实现类、解析方法名、把 JPQL/SQL 拼出来、执行并映射结果。这篇把这条链路从接口定义、查询方法解析、@Query 与 Specification、Projections、审计、EntityGraph、分页、乐观锁 @Version、锁模式、自定义 Repository 实现、多数据源与跨事务实体逐层拆开，配源码类名与可跑的代码。

---

## 一、Repository 接口体系：谁在生成实现类

`JpaRepository<T, ID>` 继承自 `PagingAndSortingRepository`，再往上是 `CrudRepository`，顶层是 `Repository` 标记接口。Spring Data 的核心是 `RepositoryFactorySupport`：扫描到接口后，按命名约定创建 `SimpleJpaRepository` 实例并注入 `EntityManager`。

```java
public interface UserRepository extends JpaRepository<User, Long> {
    // 无需实现，启动时由 JpaRepositoryFactoryBean 生成代理
    List<User> findByUsernameAndStatus(String username, Integer status);
}
```

关键类与职责：
- `JpaRepositoryFactory`：把接口转成 `SimpleJpaRepository`，`getTargetRepository()` 把 `EntityManager` 与 `JpaEntityInformation` 传给构造器
- `SimpleJpaRepository`：默认实现，持有 `EntityManager` 与 `JpaEntityInformation`，所有 `save/find/delete` 最终落在它的 `EntityManager` 操作上
- `QueryDslPredicateExecutor`：若接口混入，额外获得 `Predicate` 查询能力，`findAll(Predicate, Pageable)` 走 Querydsl 路径
- `JpaRepositoryFactoryBean`：`FactoryBean` 实现，`getObject()` 返回代理，注册到 Spring 容器
- `RepositoryConfigurationDelegate`：解析 `@EnableJpaRepositories`，注册 `RepositoryFactoryBean` 到 BeanDefinitionRegistry

启动阶段 `JpaRepositoryFactory.getTargetRepository()` 会把 `EntityManager` 与元数据传给 `SimpleJpaRepository` 构造器，后续所有 `save/find/delete` 最终都落在它的 `EntityManager` 操作上。代理是 `JdkDynamicAopProxy` 或 `CglibAopProxy`（取决于 `proxyTargetClass`），拦截调用委托给 `SimpleJpaRepository`。

**接口继承层级细节**：
```
Repository (标记)
  ↓
CrudRepository (save/findById/delete/findAll/count/exists)
  ↓
PagingAndSortingRepository (findAll(Pageable/Sort))
  ↓
JpaRepository (flush/saveAndFlush/deleteInBatch/getReferenceById)
```

每层只增加新方法，不改变语义。自定义基础接口可用 `@NoRepositoryBean` 标记，防止被扫描成 Repository Bean。

---

## 二、查询方法解析：方法名怎么变成 JPQL

`findByUsernameAndStatusOrderByCreatedAtDesc(String username, Integer status, Pageable pageable)` —— 解析器按 `By` 后的属性路径拆解，`And/Or` 对应谓词连接，`OrderBy` 映射排序，`Top/First` 限制行数，`Pageable/Slice` 触发分页。

解析入口在 `PartTreeJpaQuery`，构造 `PartTree`（语法树），再由 `QueryPreparer` 组装 `TypedQuery`。属性路径支持嵌套：`address.city.name` 会生成 `join address a join a.city c where c.name = ?`。

```java
// 生成的 JPQL 大致等价于
select u from User u
where u.username = ?1 and u.status = ?2
order by u.createdAt desc
```

注意点：
- 参数绑定按位置 `?1, ?2`，也可 `@Param("name")` 显式命名
- `Pageable` 注入会追加 `setFirstResult/setMaxResults`，`Slice` 不查总数
- 方法名过长或嵌套过深会生成笛卡尔积风险的多表连接，生产建议改 `@Query`
- `IgnoreCase`、`Containing`、`StartsWith`、`EndsWith` 等关键字会翻译成 `lower() / like`，数据库若无函数索引会全表扫
- `Distinct` 关键字在 JPQL 里会加 `distinct`，但 Hibernate 默认把 `distinct` 传给数据库，若结果集含集合 fetch 会导致行数膨胀，需 `hibernate.query.passDistinctThrough=false`

**关键字完整映射表**：

| 关键字 | JPQL 片段 | 说明 |
|--------|-----------|------|
| `And` | `and` | 多条件与 |
| `Or` | `or` | 多条件或 |
| `Is` / `Equals` | `=` | 精确匹配 |
| `Not` | `!=` / `is not` | 取反 |
| `LessThan` / `Before` | `<` | 小于 |
| `GreaterThan` / `After` | `>` | 大于 |
| `Between` | `between` | 区间 |
| `Like` | `like` | 模糊，参数需自带 `%` |
| `StartingWith` | `like 'xxx%'` | 前缀 |
| `EndingWith` | `like '%xxx'` | 后缀 |
| `Containing` | `like '%xxx%'` | 包含 |
| `In` | `in (?)` | 集合 |
| `NotIn` | `not in (?)` | 非集合 |
| `IsNull` / `IsNotNull` | `is null` | 空值 |
| `True` / `False` | `= true/false` | 布尔 |
| `OrderBy` | `order by` | 排序 |
| `Top` / `First` | `limit` / `rownum` | 限制行数 |
| `Distinct` | `distinct` | 去重 |

**PartTree 缓存**：`PartTreeJpaQuery` 构造时解析方法名生成 `PartTree`，后续调用直接复用，避免重复解析。缓存键包含方法签名、实体类、EntityManagerFactory。

---

## 三、@Query 与 Specification：把 SQL 还给开发者

### @Query：显式 JPQL / 原生 SQL

```java
@Query("select u from User u where u.email like %:domain%")
List<User> findByEmailDomain(@Param("domain") String domain);

@Query(value = "select * from \"user\" where created_at > ?1", nativeQuery = true)
List<User> findRecent(LocalDateTime since);

@Query("select u from User u join u.orders o where o.amount > :min group by u.id having sum(o.amount) > :total")
List<User> bigBuyers(@Param("min") BigDecimal min, @Param("total") BigDecimal total);

@Query("select u from User u where u.id in :ids")
List<User> findByIds(@Param("ids") Collection<Long> ids);
```

`nativeQuery = true` 时绕过 JPQL 解析，直接交给 `EntityManager.createNativeQuery()`，映射靠 `SqlResultSetMapping` 或实体默认列名。注意原生查询不触发二级缓存、实体图不生效、分页靠数据库方言 `LimitHandler`。

`@Query` 支持 `countQuery` 自定义总数 SQL，避免复杂查询的 `count` 自动生成错误或慢：

```java
@Query(value = "select u from User u where u.status = ?1 and u.deleted = false",
       countQuery = "select count(u.id) from User u where u.status = ?1 and u.deleted = false")
Page<User> findActive(Integer status, Pageable pageable);
```

**LockMode 在 @Query 里指定**：

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select u from User u where u.id = ?1")
Optional<User> findForUpdate(Long id);
```

### Specification：动态组装 Predicate

```java
public class UserSpecs {
    public static Specification<User> usernameLike(String kw) {
        return (root, query, cb) -> kw == null ? null : cb.like(root.get("username"), "%" + kw + "%");
    }
    public static Specification<User> statusIn(Collection<Integer> codes) {
        return (root, query, cb) -> codes == null || codes.isEmpty() ? null : root.get("status").in(codes);
    }
    public static Specification<User> createdAfter(LocalDateTime since) {
        return (root, query, cb) -> since == null ? null : cb.greaterThan(root.get("createdAt"), since);
    }
    public static Specification<User> hasOrdersWithAmountGt(BigDecimal min) {
        return (root, query, cb) -> {
            if (min == null) return null;
            Subquery<Long> sq = query.subquery(Long.class);
            Root<Order> o = sq.from(Order.class);
            sq.select(o.get("user").get("id"))
              .where(cb.greaterThan(o.get("amount"), min));
            return root.get("id").in(sq);
        };
    }
}

// 用法
userRepository.findAll(Specification.where(UserSpecs.usernameLike("zhang"))
    .and(UserSpecs.statusIn(List.of(1, 2)))
    .and(UserSpecs.createdAfter(LocalDateTime.now().minusDays(30)))
    .and(UserSpecs.hasOrdersWithAmountGt(new BigDecimal("1000"))), pageable);
```

`JpaSpecificationExecutor` 把 `Specification` 传给 `CriteriaQuery.where()`，底层走 `CriteriaBuilder` 构建 `Predicate` 树。优势是类型安全、可组合、支持动态条件；劣势是复杂关联查询写起来冗长，且 `join` 重复调用会产生多次连接，需 `root.join("orders", JoinType.LEFT)` 复用。

`Specification` 还能改写 `query`：`query.distinct(true)`、添加 `orderBy`、`groupBy`，甚至在 `toPredicate` 里手写 `subquery`。但滥用会导致可读性下降，建议仅用于「条件动态、结构固定」的场景。

**Specification 与 Querydsl 对比**：
- Specification：Spring Data 原生，无额外依赖，API 繁琐
- Querydsl：Q 类型安全、流式 API、支持 JPA/SQL/Mongo 多后端，需 APT 生成 Q 类

---

## 四、Projections：只取需要的列

默认 `findAll()` 把整张表映射成实体，触发全列 `select *` 与完整生命周期。Projections 让查询只投影目标字段，生成 `select u.id, u.username from User u`。

### 接口投影（闭包接口）

```java
interface UserSummary {
    Long getId();
    String getUsername();
    // 嵌套投影
    AddressSummary getAddress();
    interface AddressSummary {
        String getCity();
    }
    // 计算字段：SpEL 表达式
    @Value("#{target.username + ':' + target.email}")
    String getDisplayName();
    // 默认方法：复杂逻辑
    default String getFullName() {
        return getUsername() + " (" + getDisplayName() + ")";
    }
}

List<UserSummary> findByStatus(Integer status);
```

Spring Data 生成实现类（`InterfaceProjectionFactory`），`getXxx()` 对应属性路径，支持嵌套、SpEL 表达式 `@Value("#{target.username + ':' + target.email}")`、默认方法。接口投影**不触发实体生命周期**，字段按需查询，适合只读列表页。

### 类投影（DTO 构造器）

```java
@Data
@AllArgsConstructor
class UserDTO {
    private Long id;
    private String username;
    private Integer orderCount;
}

@Query("select new com.example.UserDTO(u.id, u.username, count(o)) from User u left join u.orders o where u.status = ?1 group by u.id")
List<UserDTO> findActiveDTOs(Integer status);
```

JPQL `new` 构造器要求全限定名、参数顺序一致、DTO 必须有对应构造器。类投影不支持嵌套、延迟加载，但序列化开销最小，**适合跨层传输**。

### 动态投影：泛型方法按需返回

```java
<T> List<T> findByStatus(Integer status, Class<T> type);
// 调用
repo.findByStatus(1, UserSummary.class);
repo.findByStatus(1, UserDTO.class);
```

运行时根据 `type` 判断是接口投影还是类投影，同一查询方法复用多种视图。

**投影性能对比**：
| 方式 | SQL 列数 | 实体生命周期 | 适用场景 |
|------|----------|--------------|----------|
| 实体 | 全列 | 完整 | 写操作、关联导航 |
| 接口投影 | 按需 | 无 | 只读列表、下拉选项 |
| 类投影 | 按需 | 无 | API 返回、跨服务传输 |

---

## 五、审计：谁在什么时候改了数据

`spring-boot-starter-data-jpa` 自带 `AuditingEntityListener`，配合 `@EnableJpaAuditing` 与 `AuditorAware` 实现自动填充。

```java
@Entity
@EntityListeners(AuditingEntityListener.class)
public class Article {
    @CreatedBy private String createdBy;
    @CreatedDate private LocalDateTime createdAt;
    @LastModifiedBy private String lastModifiedBy;
    @LastModifiedDate private LocalDateTime lastModifiedAt;
}

@Component
class CurrentAuditor implements AuditorAware<String> {
    @Override public Optional<String> getCurrentAuditor() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
            .map(Authentication::getName);
    }
}
```

字段类型支持 `Date/Instant/LocalDateTime/long`。审计发生在 `EntityListener` 回调 `prePersist/preUpdate`，若手动 `em.merge()` 会触发两次 `preUpdate`，需注意幂等。多数据源场景每源需各自 `@EnableJpaAuditing(basePackages = "...")` 并注册各自的 `AuditorAware`。

**审计表分离**：若不想污染业务表，可用 `@MappedSuperclass` 抽离审计字段，或用 `Envers` 做独立审计表（`@Audited`），Envers 通过 `RevisionListener` 记录每次变更的完整快照，支持时间点查询。

```java
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class Auditable {
    @CreatedBy private String createdBy;
    @CreatedDate private LocalDateTime createdAt;
    @LastModifiedBy private String lastModifiedBy;
    @LastModifiedDate private LocalDateTime lastModifiedAt;
}
```

**Envers 示例**：

```java
@Entity @Audited
public class Order { ... }

// 查历史
AuditReader reader = AuditReaderFactory.get(entityManager);
List<Order> revs = reader.createQuery()
    .forRevisionsOfEntity(Order.class, false, true)
    .add(AuditEntity.id().eq(orderId))
    .getResultList();
```

---

## 六、EntityGraph：解决 N+1 与过度加载

`@EntityGraph` 让开发者在查询时声明「这次要把哪些关联抓取」，覆盖映射里的 `fetch = LAZY/EAGER`。

```java
@Entity @NamedEntityGraph(name = "User.withOrders", attributeNodes = @NamedAttributeNode("orders"))
public class User { 
    @OneToMany(mappedBy = "user", fetch = LAZY) List<Order> orders; 
}

@EntityGraph("User.withOrders")
List<User> findByStatus(Integer status);

// 或临时图
@EntityGraph(attributePaths = {"orders", "profile"})
Optional<User> findById(Long id);
```

执行时 `EntityGraphQueryHint` 把 `javax.persistence.fetchgraph`/`loadgraph` hint 传给 `EntityManager`，Hibernate 生成 `LEFT JOIN FETCH`。注意：
- `fetchgraph`：仅加载图里指定属性，其余按 `LAZY`（可能仍触发 N+1）
- `loadgraph`：图里属性 `EAGER`，其余按映射定义（默认）
- 集合 `FETCH` 会导致行数膨胀，配合 `@QueryHints(@QueryHint(name = "hibernate.query.passDistinctThrough", value = "false"))` 去重
- 临时 `attributePaths` 不支持嵌套属性路径（如 `orders.items`），需用 `@NamedEntityGraph`
- `@EntityGraph` 只对返回实体的查询生效，`@Query` 返回 DTO/标量时无效

**批量加载替代方案**：`hibernate.default_batch_fetch_size=50`，Hibernate 会把 `N` 条关联查询合并为 `IN (?,?,...)` 批量加载，避免 N+1 且不改 SQL 结构。

**子图（Subgraph）示例**：

```java
@NamedEntityGraph(name = "User.withOrdersAndItems", attributeNodes = {
    @NamedAttributeNode(value = "orders", subgraph = "orderItems")
}, subgraphs = @NamedSubgraph(name = "orderItems", attributeNodes = @NamedAttributeNode("items")))
@Entity
public class User { ... }
```

---

## 七、分页与 Slice：别让 count 查询拖垮吞吐

`Page<User> findByStatus(Integer status, Pageable pageable)` 会执行两条 SQL：数据查询 + `count` 查询。大表翻深页时 `count` 代价高。

```java
// 只需「上一页/下一页」，不需总数与页码
Slice<User> findByStatus(Integer status, Pageable pageable);

// 手工优化 count：覆盖 @Query 的 countQuery
@Query(value = "select u from User u where u.status = ?1",
       countQuery = "select count(u.id) from User u where u.status = ?1 and u.deleted = false")
Page<User> findActive(Integer status, Pageable pageable);

// 游标分页：避免 offset 扫描
@Query("select u from User u where u.id > :lastId and u.status = :status order by u.id asc")
List<User> findAfter(@Param("lastId") Long lastId, @Param("status") Integer status, Pageable pageable);
```

`Slice` 只查 `pageSize + 1` 条判断是否有下一页，适合无限滚动。`Page` 需总数时，确保有覆盖索引的 `count` 查询，或用估算总数（`EXPLAIN` 行数）近似。

**Keyset 分页（Seek Method）**：`where id > :lastId order by id limit :size`，利用索引直接定位，无 `offset` 扫描，适合时间线、日志类单向翻页。双向翻页需维护 `firstId/lastId` 双游标。

**Pageable 实现细节**：
- `PageRequest.of(page, size, Sort.by("id").descending())`：最常用
- `PageRequest.of(page, size, Sort.Direction.DESC, "id")`：旧 API
- `Slice` 返回 `hasNext()`、`hasPrevious()`、无 `getTotalPages()`
- `Page` 继承 `Slice`，额外有 `getTotalElements()`、`getTotalPages()`

---

## 八、乐观锁 @Version：并发冲突的最后一道防线

```java
@Entity
public class Account {
    @Version private Long version; // 或 Integer、Short、Timestamp
    private BigDecimal balance;
}
```

`version` 字段每次 `update` 自动 `set version = version + 1 where version = ?`，行数为 0 则抛 `OptimisticLockException`（包装成 `ObjectOptimisticLockingFailureException`）。适用场景：读多写少、允许重试、冲突概率低。

注意点：
- `version` 必须非空，新实体持久化时 Hibernate 初始化为 0/1
- 手动 `em.lock(entity, LockModeType.OPTIMISTIC)` 可显式检查版本而不更新
- 批量更新 `update Account set balance = balance - 100 where id = ? and version = ?` 需原生 SQL，JPA 批量修改不触发版本检查
- 分布式场景若版本号回滚（数据库主备切换），乐观锁会误判，需业务层补偿
- `Timestamp` 版本依赖数据库时钟精度，高并发下可能重复，推荐整数版本号

**重试模式**：

```java
@Retryable(maxAttempts = 3, backoff = @Backoff(delay = 50), include = ObjectOptimisticLockingFailureException.class)
public void transfer(Long from, Long to, BigDecimal amount) {
    Account a = repo.findById(from).orElseThrow();
    Account b = repo.findById(to).orElseThrow();
    a.debit(amount);
    b.credit(amount);
    repo.save(a);
    repo.save(b);
}
```

**手工版本检查**：

```java
@Transactional
public void updateWithVersionCheck(Long id, Long expectedVersion, BigDecimal newBalance) {
    Account a = em.find(Account.class, id, LockModeType.OPTIMISTIC);
    if (!a.getVersion().equals(expectedVersion)) {
        throw new OptimisticLockException("版本已变更");
    }
    a.setBalance(newBalance);
}
```

---

## 九、锁模式：悲观锁与显式乐观锁

`LockModeType` 映射到数据库行锁：

| 模式 | SQL 效果 | 场景 |
|------|----------|------|
| `PESSIMISTIC_WRITE` | `SELECT ... FOR UPDATE` | 库存扣减、座位占座 |
| `PESSIMISTIC_READ` | `SELECT ... FOR SHARE` (PG/MySQL 8) | 读取时防止并发写入 |
| `PESSIMISTIC_FORCE_INCREMENT` | 写锁 + version++ | 强制版本递增 |
| `OPTIMISTIC` | 读取时记录版本，提交时检查 | 长事务读一致性 |
| `OPTIMISTIC_FORCE_INCREMENT` | 读取时记录版本，提交时版本++ | 读后需标记修改 |

用法：

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select u from User u where u.id = ?1")
Optional<User> findForUpdate(Long id);

// 或显式
entityManager.lock(user, LockModeType.PESSIMISTIC_WRITE);
```

悲观锁持有到事务提交，长事务易死锁，**索引覆盖、按固定顺序加锁、锁行不锁表**。`PESSIMISTIC_READ` 共享锁允许并发读、阻塞写，适合「读取后短时间内可能修改」的场景。

**死锁排查**：开启 `innodb_print_all_deadlocks=ON`，分析 `SHOW ENGINE INNODB STATUS`，典型死锁源于多表更新顺序不一致，统一按「父表先、子表后」或「主键升序」加锁。

**锁超时配置**：
- MySQL：`innodb_lock_wait_timeout`（默认 50s）
- PostgreSQL：`lock_timeout`（默认 0 无限等待）
- SQL Server：`SET LOCK_TIMEOUT ms`

---

## 十、自定义 Repository 实现：接口分片与片段组装

当默认 `SimpleJpaRepository` 不够用（需原生 SQL、存储过程、跨实体聚合），定义片段接口 + 实现类，主接口继承片段。

```java
// 片段接口
interface UserRepositoryCustom {
    List<UserRank> rankByOrderAmount(LocalDate start, LocalDate end);
}

// 实现
@RequiredArgsConstructor
class UserRepositoryImpl implements UserRepositoryCustom {
    private final EntityManager em;
    public List<UserRank> rankByOrderAmount(LocalDate start, LocalDate end) {
        String sql = """
            select u.id, u.username, sum(o.amount) total
            from "user" u join "order" o on u.id = o.user_id
            where o.created_at between ?1 and ?2
            group by u.id, u.username order by total desc
            """;
        return em.createNativeQuery(sql, "UserRankMapping")
            .setParameter(1, start).setParameter(2, end).getResultList();
    }
}

// 主接口继承片段
interface UserRepository extends JpaRepository<User, Long>, UserRepositoryCustom {}
```

命名约定：`XxxRepository` + `Impl` 后缀，或 `@EnableJpaRepositories(repositoryImplementationPostfix = "CustomImpl")` 自定义后缀。片段实现类不被单独扫描为 Bean，工厂按约定装配进主 Repository 代理。

**进阶：片段多实现按 Profile 切换**：

```java
@Profile("oracle")
class UserRepositoryOracleImpl implements UserRepositoryCustom { ... }

@Profile("postgres")
class UserRepositoryPostgresImpl implements UserRepositoryCustom { ... }
```

**片段注入 EntityManager 的几种方式**：
1. `@PersistenceContext EntityManager em`：容器管理，事务绑定
2. `@Autowired EntityManagerFactory emf`：手工 `emf.createEntityManager()`
3. 构造器注入 `EntityManager`：Spring Data 自动注入当前上下文的 EM

---

## 十一、多数据源与跨事务实体

### 多数据源：各源独立 EntityManagerFactory 与事务管理器

```java
@Configuration
@EnableJpaRepositories(basePackages = "com.app.order.repo",
    entityManagerFactoryRef = "orderEmf", transactionManagerRef = "orderTx")
@EnableTransactionManagement
class OrderDataSourceConfig {
    @Primary @Bean DataSource orderDs() { ... }
    @Bean LocalContainerEntityManagerFactoryBean orderEmf() { ... }
    @Bean PlatformTransactionManager orderTx() { ... }
}

@Configuration
@EnableJpaRepositories(basePackages = "com.app.user.repo",
    entityManagerFactoryRef = "userEmf", transactionManagerRef = "userTx")
class UserDataSourceConfig { ... }
```

每源独立 `LocalContainerEntityManagerFactoryBean`、`PlatformTransactionManager`、`JpaTransactionManager`。Repository 按包路径绑定到对应 `EntityManagerFactory`。

**共享公共实体**：若 `User` 实体在两个源都需用，不能共用 `@Entity` 类（缓存、版本、延迟加载全乱）。解法：复制实体类 `UserMysql`/`UserPg` 分别映射，共享接口或 DTO。

### 跨事务实体：同一实体类映射到不同库的表

同一 `@Entity` 类不能同时由两个 `EntityManager` 管理。解法：
1. **复制实体类**：`OrderMysql`/`OrderPg` 分别映射，共享接口或 DTO
2. **同步复制**：写主库后发事件/消息同步从库，读从库用只读 Repository
3. **ShardingSphere/分库分表中间件**：对应用屏蔽多数据源，JPA 只见单一逻辑库

若必须跨库事务，用 `ChainedTransactionManager` 或 Seata AT 模式，但 JPA 一级缓存不共享，**同一实体在两个事务里是两个对象**，版本号、脏检查互不干扰，需业务层保证最终一致。

---

## 十二、性能与坑位速查

| 现象 | 根因 | 对策 |
|------|------|------|
| N+1 | 关联 `LAZY` 且未 `fetch join` | `@EntityGraph` / `join fetch` / 批量加载 `hibernate.default_batch_fetch_size` |
| 深分页慢 | `offset` 大、全表扫描 | 游标分页（`where id > ? order by id limit ?`）、覆盖索引 |
| `count` 查全表 | `Page` 触发总数查询 | `Slice`、自定义 `countQuery`、估算总数 |
| 乐观锁频繁冲突 | 高并发写热点行 | 悲观锁 `FOR UPDATE`、分段锁、Redis 预扣减 |
| 实体图失效 | 原生查询 / DTO 投影 | 仅 JPQL 查询实体时生效，原生查询需手写 `JOIN FETCH` |
| 审计字段不填 | 缺 `@EnableJpaAuditing` 或 `AuditorAware` | 检查配置类、多源需各自启用 |
| 循环依赖启动失败 | Repository 互相引用 | 拆片段接口、延迟注入 `@Lazy`、或合并聚合根 |

---

## 十三、调试技巧：看见真实 SQL

```yaml
logging:
  level:
    org.hibernate.SQL: DEBUG
    org.hibernate.orm.jdbc.bind: TRACE   # 绑定参数
    org.hibernate.stat: DEBUG            # 统计：二级缓存命中、查询耗时
```

或代码里开启 `hibernate.generate_statistics=true`，`sessionFactory.getStatistics().getQueryExecutionCount()` 统计执行次数。生产排查建议用 `p6spy` 或 `datasource-proxy` 拦截 JDBC，记录完整 SQL 与耗时，不依赖日志级别。

**p6spy 配置示例**：

```xml
<dependency>
    <groupId>p6spy</groupId>
    <artifactId>p6spy</artifactId>
</dependency>
```

```properties
# spy.properties
modulelist=com.p6spy.engine.logging.P6LogFactory
appender=com.p6spy.engine.spy.appender.Slf4JLogger
logMessageFormat=com.p6spy.engine.spy.appender.CustomLineFormat
customLogMessageFormat=%(executionTime)ms | %(sql)
```

---

![Spring Data JPA 核心类与查询执行链路](assets/spring-08-jpa-architecture.svg)
![EntityGraph 加载计划与 fetchgraph/loadgraph 差异](assets/spring-08-entity-graph.svg)

---

_Spring 系列 08｜基于 Spring Framework 6.x / Spring Boot 3.x，JDK 17 起_