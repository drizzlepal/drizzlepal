# MyBatis 框架全解：核心架构、执行流程与实战优化

> 归档自 `drizzlepal-tech-blog` | 标签：MyBatis、ORM、Java、数据库、持久层

MyBatis 是半自动 ORM 框架：SQL 由开发者手写，灵活可控、便于优化；框架负责参数映射、结果映射、连接管理。与 Hibernate 等自动生成 SQL 的全自动框架不同，MyBatis 不替开发者决定怎么写 SQL，而是把 SQL 告诉框架，由框架兑现映射关系。本文从核心架构、执行流程、参数与结果映射、动态 SQL、缓存机制、插件机制、Spring 整合、实战坑与性能优化八个层次讲清楚。

系列：Java 持久层系列 · 第 1 篇

版本说明：以下源码思路基于 MyBatis 3.x，Spring Boot 整合基于 mybatis-spring-boot-starter；具体细节以所用版本源码为准。

## 一、MyBatis 是什么

MyBatis 不属于全自动 ORM，而是半自动。它不自动生成 SQL，而是把开发者手写的 SQL 放在 XML 或注解里，在运行时通过 `MappedStatement` 把 Java 调用映射到 SQL 执行，再把结果集映射回 Java 对象。

| 维度 | MyBatis | Hibernate / JPA |
|------|---------|-----------------|
| SQL | 手写，完全可控 | 自动生成（也可写 HQL / 原生 SQL） |
| 学习成本 | 较低 | 较高 |
| 复杂查询、SQL 调优 | 方便 | 较麻烦 |
| 对象关系映射 | 半自动，需配置映射 | 全自动 |
| 数据库移植性 | 较差（SQL 手写） | 较好 |
| 适用 | 互联网业务、复杂查询、需要精细优化 | 业务简单、重对象模型、快速开发 |

常见误区：MyBatis 不是「只会写 XML 的框架」，注解方式也能写简单 SQL，复杂动态 SQL 还是 XML 更易维护。选 MyBatis 的核心理由是「想控制 SQL，又不想手写 JDBC 重复代码」。

## 二、核心架构与执行流程

### 1. 核心组件

| 组件 | 作用 |
|------|------|
| `SqlSessionFactoryBuilder` | 读取配置，构建 `SqlSessionFactory`，用完即弃 |
| `SqlSessionFactory` | 创建 `SqlSession` 的工厂，应用级单例 |
| `SqlSession` | 一次数据库会话，非线程安全，请求级使用，用完关闭 |
| `Executor` | 执行器，真正执行 SQL，负责缓存和事务（SimpleExecutor、ReuseExecutor、BatchExecutor、CachingExecutor） |
| `MappedStatement` | 对一条 SQL 配置的封装（ID、SQL、参数映射、结果映射） |
| `StatementHandler` | 处理 JDBC Statement（创建、设置参数、执行） |
| `ParameterHandler` | 把参数设置到 `PreparedStatement` |
| `ResultSetHandler` | 把 `ResultSet` 映射成 Java 对象 |
| `TypeHandler` | Java 类型和 JDBC 类型的转换 |
| `Configuration` | 全局配置对象，保存所有配置和映射信息 |

![MyBatis 核心架构与执行流程](assets/mybatis-01-architecture.drawio.svg)

### 2. 执行流程

1. 读取 `mybatis-config.xml` 和 Mapper XML，解析成 `Configuration`（含 `MappedStatement`）
2. `SqlSessionFactoryBuilder` 构建 `SqlSessionFactory`
3. 打开 `SqlSession`
4. 获取 Mapper 接口代理对象：`sqlSession.getMapper(UserMapper.class)`
5. 调用 mapper 方法 → 动态代理（`MapperProxy`）拦截

![Mapper 接口代理机制：JDK 动态代理 → MappedStatement → SqlSession](assets/mybatis-02-mapper-proxy.drawio.svg)

6. 根据「接口全限定名.方法名」找到对应的 `MappedStatement`
7. `Executor` 执行：
   - 查缓存（二级缓存 → 一级缓存）→ 未命中则创建 `StatementHandler`
   - `ParameterHandler` 设置参数 → 执行 JDBC
   - `ResultSetHandler` 映射结果
8. 返回结果，提交或回滚事务，关闭 `SqlSession`

## 三、#{} 与 ${}（必考）

| 维度 | `#{}` | `${}` |
|------|-------|-------|
| 处理方式 | 预编译参数：替换成 `?`，通过 `PreparedStatement.setXxx` 设置值 | 字符串直接拼接到 SQL 里 |
| SQL 注入 | 防止 | 有风险 |
| 自动加引号 | 是（按类型处理） | 否 |
| 使用场景 | 绝大多数参数值 | 动态表名、列名、`ORDER BY` 字段、`IN` 列表（需谨慎） |

![#{} 与 ${} 的区别：预编译 vs 字符串拼接](assets/mybatis-06-placeholder.drawio.svg)

```sql
SELECT * FROM user WHERE name = #{name}          -- 编译为 name = ?
SELECT * FROM ${tableName} WHERE id = #{id}      -- 表名只能用 ${}
ORDER BY ${column}                               -- 排序字段用 ${}
```

使用 `${}` 必须做白名单校验，不能直接拼接用户输入。

LIKE 的写法：

```sql
WHERE name LIKE CONCAT('%', #{name}, '%')        -- 推荐，用 #{} 防注入
```

## 四、映射配置

### 1. 参数传递

| 情况 | 写法 |
|------|------|
| 单个简单参数 | `#{任意名}`（建议和参数名一致） |
| 多个参数 | 用 `@Param("name")` 命名；不加注解时靠参数名（需要编译时带 `-parameters`）或 `param1`、`arg0` |
| 对象参数 | `#{属性名}`，支持嵌套 `#{user.name}` |
| Map 参数 | `#{key}` |
| 集合参数 | `<foreach collection="list" ...>`，多参数时用 `@Param` 指定名称 |

### 2. 结果映射

列名和属性名不一致时：

- 方式 1：SQL 起别名
```xml
SELECT user_name AS userName FROM user
```
- 方式 2：开启驼峰自动映射（最常用）
```xml
<setting name="mapUnderscoreToCamelCase" value="true"/>
```
- 方式 3：`resultMap` 手动映射
```xml
<resultMap id="userMap" type="User">
    <id column="id" property="id"/>
    <result column="user_name" property="userName"/>
</resultMap>
```

关联映射：

| 标签 | 关系 |
|------|------|
| `<association>` | 一对一（对象属性） |
| `<collection>` | 一对多（集合属性） |

```xml
<resultMap id="orderMap" type="Order">
    <id column="id" property="id"/>
    <association property="user" javaType="User" column="user_id" select="selectUserById"/>   <!-- 嵌套查询 -->
    <collection property="items" ofType="Item">                                              <!-- 嵌套结果 -->
        <id column="item_id" property="id"/>
    </collection>
</resultMap>
```

| 方式 | 说明 | 问题 |
|------|------|------|
| 嵌套查询（`select=`） | 先查主表，再对每条记录发子查询 | N+1 问题，性能差；可配合延迟加载 |
| 嵌套结果（连表查询一次） | 一条 SQL 连表，再按 id 分组映射 | 一次查询，通常更优，但要处理好列别名和重复数据 |

延迟加载（懒加载）：`lazyLoadingEnabled=true`，关联对象在第一次访问时才执行子查询，通过动态代理（CGLIB 或 Javassist）实现，调用 `getXxx()` 时触发。使用时要注意 `SqlSession` 是否已关闭、序列化代理对象等问题。

### 3. 主键回填

```xml
<insert id="insert" useGeneratedKeys="true" keyProperty="id">
    INSERT INTO user(name) VALUES(#{name})
</insert>
```

适用于支持自增主键的数据库（MySQL）；Oracle 用 `<selectKey>` 配合序列。

### 4. TypeHandler

负责 Java 类型和 JDBC 类型的转换（`String` ↔ `VARCHAR`、`Date` ↔ `TIMESTAMP`）。自定义场景：枚举映射、JSON 字段映射、数据加解密、逗号分隔字符串与 `List` 互转。

## 五、动态 SQL

| 标签 | 作用 |
|------|------|
| `<if>` | 条件判断 |
| `<choose>`/`<when>`/`<otherwise>` | 类似 switch，只执行一个分支 |
| `<where>` | 自动加 `WHERE`，并去掉开头多余的 `AND`/`OR` |
| `<set>` | 自动加 `SET`，并去掉末尾多余的逗号 |
| `<trim>` | 自定义前缀后缀及要去除的内容（`where`、`set` 是它的特例） |
| `<foreach>` | 遍历集合，用于 `IN`、批量插入 |
| `<bind>` | 创建变量，常用于 `LIKE` 拼接 |
| `<sql>` / `<include>` | 抽取和复用 SQL 片段 |

```xml
<select id="find" resultType="User">
    SELECT * FROM user
    <where>
        <if test="name != null and name != ''"> AND name = #{name} </if>
        <if test="age != null"> AND age = #{age} </if>
    </where>
</select>

<foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
```

原理：动态 SQL 通过 OGNL 表达式求值，解析成 `SqlNode` 树（`MixedSqlNode`、`IfSqlNode` 等），执行时根据参数生成最终的 SQL，再用 `SqlSourceBuilder` 把 `#{}` 替换成 `?` 并记录参数映射。

![动态 SQL 解析：OGNL → SqlNode 树 → 生成最终 SQL → 可执行 SQL](assets/mybatis-04-dynamic-sql.drawio.svg)

常见坑：

- `<if test="status != null and status != ''">`：当 `status` 是 `Integer` 且值为 `0` 时，OGNL 会认为 `0 == ''` 成立，导致条件意外为 `false`，数值类型不要和空字符串比较。
- `<foreach>` 的集合为空会生成 `IN ()`，语法错误，要先判空。
- 批量插入数据量过大会超出 `max_allowed_packet` 或 SQL 过长，要分批。

## 六、缓存机制（高频）

![一级缓存 vs 二级缓存：作用域与失效时机](assets/mybatis-03-cache.drawio.svg)

### 1. 一级缓存（SqlSession 级别）

默认开启，作用域是一个 `SqlSession`，实现是 `PerpetualCache`（内部是一个 `HashMap`）。

同一个 `SqlSession` 内，相同 SQL、相同参数的查询，第二次直接取缓存。

失效情况：

- 执行了 `insert`、`update`、`delete`（同一个 `SqlSession` 内任何写操作都会清空一级缓存）
- 手动 `clearCache()`、`commit()`、`rollback()`、`close()`
- 不同的 `SqlSession`
- 查询条件、SQL、分页参数不同

`localCacheScope` 可设为 `STATEMENT`，让一级缓存只在单条语句内有效，等于关闭。

与 Spring 整合时的注意：没有事务时，每次 Mapper 调用都会新开一个 `SqlSession`、调用后关闭，所以一级缓存几乎不生效；在同一个 `@Transactional` 事务内，共用一个 `SqlSession`，一级缓存才起作用。

一级缓存的陷阱：在一个事务里，查询后被其他事务修改，再次查询仍是缓存里的旧数据（读到的是第一次的快照）；同一事务内也可能读到被自己修改后清空缓存带来的变化，要留意。

### 2. 二级缓存（Mapper / namespace 级别）

默认关闭，需要全局开启（`cacheEnabled`，默认 `true`）并在 Mapper 里声明 `<cache/>`（或 `@CacheNamespace`）。

作用域是 namespace，跨 `SqlSession` 共享。数据在 `SqlSession` 提交或关闭后才写入二级缓存。

查询顺序：二级缓存 → 一级缓存 → 数据库。

实体类要实现 `Serializable`（默认序列化存储，视缓存实现而定）。

该 namespace 内发生增删改，会清空这个 namespace 的二级缓存。

为什么实际项目很少用二级缓存：

| 问题 | 说明 |
|------|------|
| 脏读 | 多表关联查询时，A 的 namespace 缓存了关联 B 表的结果，B 被修改后 A 的缓存不会失效 |
| 分布式环境不一致 | 默认是本地缓存（JVM 内存），多实例间不同步 |
| 粒度粗 | 按 namespace 清空，命中率不稳定 |

生产环境通常用 Redis 等外部缓存在业务层实现缓存，更灵活可控；如果要用，可以接入 `mybatis-redis` 等第三方缓存实现，并通过 `<cacheRef>` 处理关联表的问题。

### 3. 缓存对比

| | 一级缓存 | 二级缓存 |
|---|---|---|
| 作用域 | `SqlSession` | `Mapper` namespace |
| 默认 | 开启 | 需配置开启 |
| 共享范围 | 单个会话 | 跨会话 |
| 存储 | 内存 `HashMap` | 可插拔（默认内存，可对接 Redis 等） |
| 失效 | 写操作、提交、关闭 | namespace 内写操作 |

## 七、插件机制（Interceptor）

![插件机制：四大对象 → InterceptorChain → Plugin.wrap 多层代理](assets/mybatis-05-plugin.drawio.svg)

### 1. 能拦截什么

MyBatis 允许拦截四大对象的方法：

| 对象 | 可拦截的典型方法 |
|------|-----------------|
| `Executor` | `query`、`update`、`commit`、`rollback` |
| `StatementHandler` | `prepare`、`parameterize`、`query`、`update` |
| `ParameterHandler` | `setParameters` |
| `ResultSetHandler` | `handleResultSets` |

### 2. 实现

```java
@Intercepts({
    @Signature(type = Executor.class, method = "query",
               args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class})
})
public class MyInterceptor implements Interceptor {
    public Object intercept(Invocation invocation) throws Throwable {
        // 前置处理
        Object result = invocation.proceed();      // 放行
        // 后置处理
        return result;
    }
}
```

原理：JDK 动态代理 + 责任链。创建四大对象时，`InterceptorChain.pluginAll()` 依次用每个插件包装目标对象（`Plugin.wrap`），多个插件形成多层代理。

### 3. 典型应用

| 应用 | 说明 |
|------|------|
| 分页插件（PageHelper、MyBatis-Plus 分页） | 拦截查询，改写 SQL 添加 `LIMIT` 并自动执行 `COUNT` 查询 |
| 数据权限 | 在 SQL 上追加数据范围条件 |
| 多租户 | 自动加 `tenant_id` 条件 |
| SQL 打印、慢 SQL 监控 | 统计耗时 |
| 字段加解密、审计字段自动填充 | 拦截参数处理 |
| 读写分离、分库分表路由 | 改变执行逻辑 |

PageHelper 原理：通过 `ThreadLocal` 保存分页参数，插件拦截 `Executor.query`，取出参数后改写 SQL 加 `LIMIT`。坑：`PageHelper.startPage()` 之后紧跟的第一条查询才会分页，如果中间有别的查询，或者使用了不匹配的流程，`ThreadLocal` 里的参数可能被错误消费或遗漏清理。

## 八、与 Spring 整合

### 1. 整合原理

| 组件 | 作用 |
|------|------|
| `SqlSessionFactoryBean`（mybatis-spring） | 创建 `SqlSessionFactory` 交给 Spring 管理 |
| `SqlSessionTemplate` | 线程安全的 `SqlSession` 实现，内部通过动态代理，每次调用时从 Spring 事务管理的资源里获取当前线程绑定的 `SqlSession` |
| `MapperFactoryBean` / `@MapperScan` | 把 Mapper 接口注册成 Bean |
| `SpringManagedTransactionFactory` | 让 MyBatis 使用 Spring 管理的事务和连接 |

为什么整合后 Mapper 可以单例注入（`SqlSession` 本来非线程安全）？因为注入的是 `SqlSessionTemplate` 创建的代理，每次调用都通过 `SqlSessionUtils.getSqlSession` 获取与当前事务绑定的 `SqlSession`，没有事务时用完即关闭。

### 2. 事务

MyBatis 本身只管 JDBC 事务；整合 Spring 后，由 Spring 的 `DataSourceTransactionManager` 控制，`SqlSession` 使用事务绑定的同一个 `Connection`。

`@Transactional` 范围内，多次 Mapper 调用共享同一个 `SqlSession` 和连接，因此一级缓存生效；没有事务时，每次调用一个新的 `SqlSession`。

### 3. Spring Boot 整合

添加依赖：

```xml
<dependency>
    <groupId>org.mybatis.spring.boot</groupId>
    <artifactId>mybatis-spring-boot-starter</artifactId>
</dependency>
```

自动配置 `SqlSessionFactory`、`SqlSessionTemplate`，扫描带 `@Mapper` 的接口，或用 `@MapperScan("com.xx.mapper")` 批量扫描；配置前缀 `mybatis.*`（`mapper-locations`、`configuration.map-underscore-to-camel-case` 等）。Spring Boot 3 要使用对应的 3.x 版本的 starter。

## 九、常见问题和实战坑

| 问题 | 要点 |
|------|------|
| N+1 查询 | 嵌套查询会触发，改用连表嵌套结果，或批量查询后在内存组装 |
| 大批量插入慢 | 用 `<foreach>` 拼接多值 `INSERT`（要分批），或使用 `ExecutorType.BATCH` 的批处理 `SqlSession`，并开启 JDBC 参数 `rewriteBatchedStatements=true`（MySQL） |
| 大结果集内存溢出 | 使用 `ResultHandler` 流式处理或游标 `Cursor`（`fetchSize`），避免一次加载全部 |
| IN 查询参数过多 | SQL 过长、执行计划差，分批查询 |
| 一对多分页错乱 | 连表后按主表分页会被一对多的行数影响，应先分页查主表 ID，再查明细 |
| `resultType` 与 `resultMap` 选哪个 | 简单映射用 `resultType`（配合驼峰），复杂关联用 `resultMap` |
| 返回值为 null 还是空集合 | 查询多条（`List`）无结果返回空集合，不返回 null；单个对象无结果返回 null；查到多条却用单个对象接收会抛 `TooManyResultsException` |
| 参数为 null 的类型问题 | 插入 null 时可能报 `jdbcType` 错误，可设置 `jdbcTypeForNull` 或在 `#{}` 里指定 `jdbcType` |
| SQL 写在注解还是 XML | 简单 SQL 可用注解，复杂 SQL、动态 SQL 用 XML，更易维护 |
| Mapper 方法不能重载 | 同一个 namespace 里 id 唯一 |
| XML 里的特殊字符 | `<`、`>`、`&` 要转义（`&lt;`、`&gt;`）或使用 `<![CDATA[ ... ]]>` |

## 十、性能优化

- 只查需要的列，避免 `SELECT *`。
- 走索引，用 `EXPLAIN` 检查慢 SQL，MyBatis 只是工具，SQL 质量才是关键。
- 批量操作用 Batch Executor 或分批 `foreach`，减少网络往返。
- 合理使用缓存：热点数据用 Redis 等业务层缓存，而不是依赖 MyBatis 二级缓存。
- 避免 N+1，优先连表或批量查询。
- 大数据量分页避免深分页，用游标式分页（`WHERE id > ? LIMIT n`）。
- 连接池配置合理（HikariCP 等），监控连接使用。
- 开启日志只在需要时，生产环境不要输出全部 SQL 和结果。
- 流式查询处理大结果集。
- 预编译缓存：数据库驱动开启 `cachePrepStmts` 等（MySQL）可以减少重复预编译开销。

## 十一、MyBatis 与 MyBatis-Plus

MyBatis-Plus 是 MyBatis 的增强工具（只做增强、不做改变）：

| 能力 | 说明 |
|------|------|
| 通用 CRUD | 继承 `BaseMapper<T>`，单表增删改查无需写 SQL；`IService` 封装服务层 |
| 条件构造器 | `QueryWrapper`、`LambdaQueryWrapper`，用代码拼条件 |
| 分页插件 | 内置，使用 `MybatisPlusInterceptor` |
| 主键策略 | 雪花算法、自增、UUID 等 |
| 逻辑删除、乐观锁、自动填充 | 注解和插件支持 |
| 代码生成器 | 根据表生成实体、Mapper、Service |

说明：它不改变 MyBatis 原有能力，复杂 SQL 仍然写 XML；也要知道 `Wrapper` 拼出的条件在复杂场景下可读性差，滥用会带来维护问题。

## 十二、高频问题与场景化问答

### Q1：#{} 和 ${} 有什么区别？

**问题/场景**：在 Mapper XML 里，什么时候该用 `#{}`，什么时候该用 `${}`？

**分析**：`#{}` 是预编译参数，替换成 `?`，通过 `PreparedStatement` 设置值，能防 SQL 注入，并自动按类型加引号；`${}` 是字符串直接拼接，没有引号，有 SQL 注入风险，只适用于动态表名、列名、`ORDER BY` 字段、`IN` 列表等场景，且必须做白名单校验。

**解决思路**：绝大多数参数值用 `#{}`；只有表名、字段名等无法用预编译的场景才用 `${}`，并且对输入做白名单校验。

### Q2：Mapper 接口没有实现类，怎么能调用？

**问题/场景**：定义了 `UserMapper` 接口，只写了 XML 映射，没有写实现类，为什么 `getMapper` 能正常调用？

**分析**：MyBatis 通过 JDK 动态代理为每个 Mapper 接口生成代理对象。`MapperProxyFactory` 创建代理，`MapperProxy` 作为 `InvocationHandler` 拦截方法调用，根据「接口全限定名.方法名」定位 `MappedStatement`，再交给 `SqlSession` 执行。所以 XML 的 `namespace` 必须是接口全限定名，SQL 的 `id` 必须与方法名一致，且方法不支持重载（同名方法对应同一个 id，除非靠动态 SQL 区分）。

**解决思路**：使用时通过 `sqlSession.getMapper(UserMapper.class)` 或 Spring 整合后由 `@MapperScan` 注册为 Bean，直接注入使用，无需手写实现类。

### Q3：一级缓存和二级缓存有什么区别？

**问题/场景**：MyBatis 的一级缓存和二级缓存分别是什么作用域，分别什么时候生效？

**分析**：一级缓存作用域是单个 `SqlSession`，默认开启，任何写操作都会清空；Spring 整合且没有事务时，每次调用新开 `SqlSession`，所以一级缓存基本不生效。二级缓存作用域是 `Mapper` namespace，跨 `SqlSession` 共享，需显式开启并在 Mapper 声明 `<cache/>`，数据在 `SqlSession` 提交或关闭后写入。查询顺序是二级缓存 → 一级缓存 → 数据库。

**解决思路**：一级缓存在同一事务内共用 `SqlSession` 时生效；二级缓存有脏读和分布式不一致风险，生产环境通常不用，改用 Redis 等业务层缓存。

### Q4：延迟加载是怎么实现的？

**问题/场景**：MyBatis 的 `association`、`collection` 关联查询说可以延迟加载，原理是什么？

**分析**：`lazyLoadingEnabled=true` 时，MyBatis 对关联对象生成动态代理（CGLIB 或 Javassist），第一次访问 `getXxx()` 时才触发子查询获取数据。注意代理对象依赖 `SqlSession`，如果 `SqlSession` 已关闭，访问会抛异常；序列化代理对象也会有问题。

**解决思路**：使用延迟加载时要确保 `SqlSession` 还在，或者在关闭前先触发关联属性访问；对性能敏感的场景，直接用连表查询一次性加载。

### Q5：动态 SQL 是怎么工作的？

**问题/场景**：`<if>`、`<where>`、`<foreach>` 这些标签是怎么把参数变成最终 SQL 的？

**分析**：动态 SQL 先被解析成 `SqlNode` 树（`MixedSqlNode`、`IfSqlNode` 等），执行时通过 OGNL 表达式求值，根据参数决定哪些节点生效，再用 `SqlSourceBuilder` 把 `#{}` 替换成 `?`，记录参数映射，最后生成可执行的 SQL。

**解决思路**：写动态 SQL 时注意数值类型不要和空字符串比较（`0 == ''` 在 OGNL 里会为真），`<foreach>` 集合为空要先判空，避免生成 `IN ()` 语法错误。

### Q6：插件机制能拦截什么？

**问题/场景**：MyBatis 插件能拦截哪些对象的方法，原理是什么？

**分析**：可以拦截 `Executor`、`StatementHandler`、`ParameterHandler`、`ResultSetHandler` 四大对象的典型方法（如 `query`、`prepare`、`setParameters`、`handleResultSets`）。原理是 JDK 动态代理 + 责任链，创建对象时 `InterceptorChain.pluginAll()` 依次用插件包装目标对象，形成多层代理。

**解决思路**：常见应用是分页插件（改写 SQL 加 `LIMIT`）、数据权限（追加条件）、多租户（自动加 `tenant_id`）、慢 SQL 监控等。

### Q7：MyBatis 与 Hibernate 有什么区别，怎么选？

**问题/场景**：项目该选 MyBatis 还是 Hibernate？

**分析**：MyBatis 是半自动，SQL 手写，可控性强，适合复杂查询和需要精细调优的互联网业务；Hibernate 是全自动，SQL 自动生成，开发效率高，适合业务简单、重对象模型的场景。两者不是对立的，可以根据业务复杂度和团队对 SQL 控制的需求来选。

**解决思路**：互联网业务中复杂查询多、对 SQL 性能敏感的，选 MyBatis；管理后台类业务简单、追求快速开发的，可考虑 Hibernate/JPA。

### Q8：怎么防止 SQL 注入？

**问题/场景**：用 MyBatis 写查询，怎么保证不被 SQL 注入攻击？

**分析**：用 `#{}` 传参，框架通过预编译和 `PreparedStatement` 设置值，能防注入。`${}` 是字符串拼接，有风险，只用于动态表名、列名等场景，且必须做白名单校验，不能直接拼接用户输入。

**解决思路**：默认全部用 `#{}`，只有非参数值的 SQL 片段才用 `${}` 并配合白名单，插入时指定 `jdbcType` 避免 null 类型问题。

### Q9：批量插入怎么做性能好？

**问题/场景**：要插入一万条数据，一个个执行 `INSERT` 太慢，怎么优化？

**分析**：用 `<foreach>` 拼接多值 `INSERT`（但要分批，避免超出 `max_allowed_packet` 或 SQL 过长），或者使用 `ExecutorType.BATCH` 的批处理 `SqlSession`，并开启 JDBC 参数 `rewriteBatchedStatements=true`（MySQL），可显著减少网络往返和预编译开销。

**解决思路**：数据量大时分批（如每批 1000 条），结合批处理模式和 `rewriteBatchedStatements`，不要在循环里逐条调用 `insert`。

### Q10：大结果集怎么避免内存溢出？

**问题/场景**：查询百万条数据，一次性加载到内存会 OOM，怎么处理？

**分析**：使用 `ResultHandler` 流式处理每条结果，或使用游标 `Cursor` 配合 `fetchSize`，数据库驱动按需取数，避免一次性加载全部结果到内存。

**解决思路**：大数据量查询优先用 `Cursor` 流式处理，处理完及时关闭游标；分页时避免深分页，用游标式分页（`WHERE id > ? LIMIT n`）。

## 十三、小结

- MyBatis 是半自动 ORM 框架，手写 SQL、框架负责参数和结果映射。
- 核心流程：配置解析成 `Configuration` 与 `MappedStatement` → `SqlSessionFactory` → `SqlSession` → JDK 动态代理生成 Mapper 实现 → `Executor` 配合 `StatementHandler`、`ParameterHandler`、`ResultSetHandler` 完成执行和映射。
- `#{}` 是预编译防注入，`${}` 是字符串拼接；表名、排序字段才用 `${}` 并做白名单。
- 动态 SQL 通过 OGNL 解析成 `SqlNode` 树，执行时生成最终 SQL。
- 一级缓存是会话级、默认开启，Spring 无事务时基本失效；二级缓存是 namespace 级，有脏读风险，生产少用。
- 插件机制拦截四大对象，是分页、多租户等功能的基础。
- 与 Spring 整合通过 `SqlSessionTemplate` 保证线程安全并接入 Spring 事务。
- 实战中注意 N+1 查询、批量操作、大结果集流式处理、深分页避免等问题。
