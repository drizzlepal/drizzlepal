# AGENTS.md

## Build

Use `mvnd` (Maven Daemon), not `mvn`. Always pass `-s settings/settings.xml`.

```bash
JAVA_HOME=/home/songyu/data/mise/installs/java/liberica-17.0.16+12 \
/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd \
  -e -s settings/settings.xml -f pom.xml \
  '-Dmaven.test.skip=true' clean compile
```

质量/格式化插件不在默认构建中，按需加 profile：`-Pchecks`（Checkstyle + PMD + SpotBugs 门禁）、`-Pformat`（Spotless 格式化），详见下文 Formatting & checks。

For a single module, target its own `pom.xml` (e.g. `-f commons/security/pom.xml`). A single-module build resolves sibling modules from local Nexus, so build/install its dependencies first.

**Dependency order** (build dependents after deps): `commons/utils` → `commons/{jdbc,test,logging,security,cache}` → `domains/common/domain`（无主依赖；`commons/web` 引用其分层异常与 `ErrorResponse`，故须先构建）→ `commons/{web,rpc,gateway}` → then any `domains/*` submodule → then `bootstrap` → then `gateway`（根级网关服务，依赖 `commons/gateway`）。`commons/cache` 是公共缓存组件（本地/Redis/二级缓存，策略化淘汰 LRU/LFU/FIFO/TTL，`CacheWarmer` 预热 SPI，Redis 部分为 optional 依赖，无 Redis classpath 时自动回退本地缓存）。

## Java version trap

`mise where java` returns `26.0.1`. The project uses **Java 17** everywhere except `commons/utils` which targets **Java 8**. Always hardcode:

```bash
JAVA_HOME=/home/songyu/data/mise/installs/java/liberica-17.0.16+12
```

Using Java 26 breaks MyBatis-Plus lambda serialization (`OgnlException` on `s -> s.getXxx()`).

## Testing

Tests live in each module; run them against that module's own `pom.xml` (not the root), e.g.:

```bash
JAVA_HOME=/home/songyu/data/mise/installs/java/liberica-17.0.16+12 \
/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd \
  -e -s settings/settings.xml \
  -f domains/auth/infrastructure/pom.xml \
  '-Dapi.version=1.44' \
  '-Dtest=<TestClassName>' \
  '-DfailIfNoTests=false' \
  clean test
```

### HTML test reports (one per test class)

**每个测试类一份独立报告**，输出到项目根目录 `doc/test-report/<模块路径>/<类名>.html`。推荐用一键脚本：

```bash
./scripts/test-report.sh AuthControllerTest          # 单测
./scripts/test-report.sh UserRepositoryImplIntegrationTest   # 集成测试（一次只传一个类）

脚本会自动定位测试类所属模块；若一次传多个类，必须都在同一个模块。
```

脚本 = `-Dtest=<类> clean test`（生成 surefire XML + test-io.json）+ `node scripts/render-test-io-report.mjs`（渲染含 I/O 的 HTML）。等价手动命令：

```bash
# 1. 跑测试（clean 清掉旧 XML，保证报告只含本次类）
mvnd ... '-Dtest=AuthControllerTest' '-DfailIfNoTests=false' clean test
# 2. 渲染该类 HTML（读 target/surefire-reports/*.xml + target/test-io/test-io.json）
node scripts/render-test-io-report.mjs domains/auth/infrastructure doc/test-report
```

**输入/输出记录机制**：
- 记录器与 JUnit 扩展在 `commons/test` 模块（`com.drizzlepal.commons.test.TestIo` / `TestIoExtension`），通过 jar 内 `META-INF/services/org.junit.jupiter.api.extension.Extension` + `junit-platform.properties` 的 `junit.jupiter.extensions.autodetection.enabled=true` 全量自动注册，每个 testcase 落一行 JSON 到 `target/test-io/test-io.json`（类名、方法、参数、耗时、状态、失败信息 + inputs/outputs）；使用方只需在 POM 加 `com.drizzlepal.commons:test`（test scope）
- **必写（MUST）**：所有测试方法都必须埋点 `TestIo.input(...)` / `TestIo.output(...)`——每个测试方法至少 input 与 output 各一次（纯断言/构造型用例确无输入时至少写 output 并在注释或 key 上说明）；key 用简洁英文，断言前把被测结果记入 `output`。全部测试类已埋点（`commons/utils` 4 + `commons/security` 4 + `commons/logging` 2 + `commons/web` 2 + `commons/gateway` 12 + 21 单测 + 5 集成 + 根 `bootstrap` 1 + `domains/common/domain` 4 + `domains/auth` 36 + `domains/tag` 11，均为非抽象测试类）
- 渲染器自包含 HTML（无外部 css/images），surefire-report 插件已不再使用

- `-Dapi.version=1.44` fixes Docker API incompatibility (Testcontainers 1.20.4 shades docker-java 3.4.0 which defaults to API 1.32; Docker 29.5.2 requires ≥1.40). Also persisted in `~/.testcontainers.properties`.
- Testcontainers 版本由根 pom `testcontainers-bom` 统一管理，子模块 POM 不再硬编码版本。
- Integration tests use Testcontainers (PostgreSQL + Redis). **Run one at a time** — container ports conflict in parallel:
  - commons/gateway (1): `GatewayRedisIntegrationTest`（仅 Redis）
  - auth (8): `UserRepositoryImplIntegrationTest`, `UserQueryImplIntegrationTest`, `RedisSessionRepositoryImplIntegrationTest`, `RedisRefreshTokenRepositoryImplIntegrationTest`, `AuthApplicationServiceIntegrationTest`, `RefreshTokenRepositoryImplIntegrationTest`, `SessionRepositoryImplIntegrationTest`, `AuthQueryRepositoryImplIntegrationTest`
  - tag (3): `TagCategoryRepositoryImplIntegrationTest`, `TagRepositoryImplIntegrationTest`, `TagQueryImplIntegrationTest`
  - schedule (3): `ScheduleRepositoryImplIntegrationTest`, `ScheduleQueryImplIntegrationTest`, `ScheduleTagQueryPortImplIntegrationTest`
  - content (10): `ContentRepositoryImplIntegrationTest`, `ContentRevisionRepositoryImplIntegrationTest`, `ContentAttachmentRepositoryImplIntegrationTest`, `ContentShareRepositoryImplIntegrationTest`, `ContentQueryImplIntegrationTest`, `ObjectStoragePortImplIntegrationTest`（需 MinIO env），`ContentIndexPortImplIntegrationTest`（需 ES env）
  - audit (1): `AuditLogRepositoryImplIntegrationTest`（仅 PostgreSQL）
- **集成测试 @ComponentScan 陷阱**：`TestAuthInfrastructureApplication` 与两个 Redis 集成测试的 `@ComponentScan(basePackages = "com.drizzlepal.domains.auth.infrastructure")` 会扫描 **test classpath** 上同包树里的所有 `@Configuration`/`@SpringBootConfiguration` 测试配置，其 `@EnableAutoConfiguration(exclude=...)` 会合并进集成上下文。`SpringDocLogPrintTest.MinimalWebApp` 曾因此把 `MybatisPlusAutoConfiguration`/`DataSourceAutoConfiguration`/Liquibase/Redis 排除，导致 `userMapper` 报 `Property 'sqlSessionFactory' or 'sqlSessionTemplate' are required`（上下文启动失败）。新增这类测试内嵌配置时必须同步加到三个扫描点的 `excludeFilters`（REGEX `...config\\.SpringDocLogPrintTest.*`）；`@TestConfiguration` 不会自动生效（手动 `@ComponentScan` 不注册 `TestTypeExcludeFilter`）。
- **Testcontainers 容器生命周期（MUST）**：`@Container` + `@Testcontainers` 使用 `Lifecycle.PER_CLASS`（JUnit 5 默认），每个测试类启动/停止独立容器。**问题**：动态端口在容器重启后变化，而 Spring `ApplicationContext` 缓存复用上下文导致连接池持有旧端口 → 连接失败。**修复**：所有域的 `AbstractIntegrationTest` 改用 `static {}` 块初始化容器（JVM 级单例），移除 `@Container`/`@Testcontainers`/`@DirtiesContext`，确保所有测试类共享同一容器实例。
- **跨域 Dubbo 依赖隔离**：各域 `TestXxxInfrastructureApplication` 的 `@ComponentScan` 会扫描到其他域暴露的 `@Component` 端口实现（如 auth 的 `AuthTagQueryPortImpl`、tag 的 `AuthTagAuthorizationPort`、schedule 的 `ScheduleTagQueryPortImpl`），这些端口依赖跨域 Dubbo 调用。修复：在 `@ComponentScan.excludeFilters` 排除这些类，并在测试配置中提供 mock Bean。
- **MinIO/ES 集成测试**：`ObjectStoragePortImplIntegrationTest` 和 `ContentIndexPortImplIntegrationTest` 依赖外部服务（MinIO `MINIO_ENDPOINT`、ES `ELASTICSEARCH_HOST`），缺少环境变量时用 `Assumptions.assumeTrue()` 跳过（SKIPPED 而非 ERROR）。
- Unit tests (no containers) can run together:
  - auth/application (16): `UserAdminServiceImplTest,RoleAdminServiceImplTest,PermissionAdminServiceImplTest,OrganizationAdminServiceImplTest,AuthTokenPolicyTest,RefreshTokenIdTest,RefreshTokenTest,SessionIdTest,SessionTest,AuthApplicationServiceImplTest`
  - auth/domain (51): `DomainExceptionTest,OrganizationTest,UserTest,UserStatusTest,PasswordTest,RoleIdTest,UserIdTest,AuthDomainServiceTest`
  - auth/infrastructure (30): `AuthControllerTest,RandomRefreshTokenGeneratorTest,BcryptPasswordEncoderAdapterTest,UuidIdentifierGeneratorTest,Sha256RefreshTokenHasherTest,UserAdminControllerTest,AuthTokenStoreProviderConditionTest,AuthApiServiceFacadeTest`
  - tag/application (16): `TagAdminServiceImplTest,TagCategoryAdminServiceImplTest`
  - tag/domain (3): `TagCategoryDomainServiceTest`
  - tag/infrastructure (7): `TagApiServiceFacadeTest,SpringDocLogPrintTest,TagAdminControllerTest,TagCategoryAdminControllerTest`
  - commons/security (15): `AuthorizationHeaderUtilsTest,JwtTokenCodecTest,AccessTokenTest,TokenContextProviderTest`
  - commons/web (14): `GlobalExceptionHandlerTest,GlobalExceptionHandlerMvcTest`
  - commons/gateway (12+21): `AccessLogFilterTest,RateLimitFilterTest,TrafficStatFilterTest,RequestContextFilterTest`（MVC）+ `GatewayExchangeContextTest,ReactiveAddressResolverTest,RequestContextWebFilterTest,AccessLogWebFilterTest,TrafficStatWebFilterTest,RateLimitWebFilterTest`（Reactive）
  - domains/common/domain (9): `LayeredExceptionTest,PageableTest,PageResultTest,TreeBuilderTest`
  - domains/common/infrastructure (10): `DomainLoggerAdapterTest,CommonInfrastructureAutoConfigurationTest,BaseMybatisPlusRepositoryTest`

### MyBatis-Plus lambda caveat

Never use `s -> s.getXxx()` lambdas in `LambdaQueryWrapper` / `LambdaUpdateWrapper`. Java 17+ generates synthetic names (`lambda$method$n`) that serialization fails to parse. Always use method references:

```java
// WRONG — OgnlException at runtime
.eq(s -> s.getUsername(), username)
// CORRECT
.eq(UserDO::getUsername, username)
```

### 两个易踩坑的装配/持久化规则

- **`@ConditionalOnMissingBean` 不得直接标在被 `@ComponentScan` 扫描的 `@Component` 类上**：扫描器会先把 bean definition 注册进注册表再评估条件，导致组件「检测到自己已经存在」而被跳过（曾致 `AgentExecutionPort` bean 缺失、上下文启动失败）。仓库约定一律用 `@Configuration` + `@Bean @ConditionalOnMissingBean(X.class)`（如 workflow 的 `PlaceholderAgentExecutionPortConfiguration`、common 的 `CommonInfrastructureAutoConfiguration`）。
- **手工乐观锁（`WorkflowInstanceRepositoryImpl.save`）**：用 `mapper.update(doObj, wrapper.eq(id).eq(version, 当前版本))` 时，doObj 必须写 `setVersion(当前版本 + 1)` 让 DB 列真正递增，更新成功后再 `instance.setVersion(下一个版本)`；若把当前版本写回去，列永远不变，异步续跑时重读到的版本与内存对象不一致，反复报 `RepositoryException: 实例已被修改，请刷新后重试`。

## Module structure

- **Hexagonal architecture** in `domains/auth`: `api` (Dubbo facade) -> `infrastructure` (Spring/MyBatis/Redis) -> `application` (app services) -> `domain` (pure model).
- `domains/common/domain` 是共享通用域抽象模块（`com.drizzlepal.domains.common.domain`）：只放可被各业务领域依赖的纯抽象（如领域端口/值对象约定），不放 Spring、Dubbo、MyBatis、Logback 等基础设施实现。跨领域复用的领域端口优先放这里，不直接放到基础设施公共模块。包含三层异常基类（`DomainException`/`ApplicationException`/`InfrastructureException`）与 `ErrorResponse`（统一错误响应体，被 `commons/web` 的 `GlobalExceptionHandler` 与 `commons/gateway` 的限流过滤器共用）。`structure/AbstractAuditableAggregate` 是**可审计领域聚合抽象基类**（纯 Java，含 createdBy/updatedBy/deletedBy/deleted（软删除状态）/createdAt/updatedAt/deletedAt 字段与 getter/setter，及 `markCreated`/`markUpdated`/`markDeleted` 行为钩子，`markDeleted(operatorId)` 置软删除状态并记录删除人/删除时间）：各业务域聚合根继承它收敛重复审计字段，与 infrastructure 层 `BaseAuditDO`（DO 持久化列）平行——domain 层只表达审计语义，操作人来源由仓储落库钩子统一注入；各仓储 `deleteById` 先加载聚合根并调用 `markDeleted`（领域删除行为），再把删除人/删除时间落库，聚合根 `isDeleted()` 经 Assembler 映射真实反映持久化状态。
- `domains/common/infrastructure` 是通用领域基础设施模块（`com.drizzlepal.domains.common.infrastructure`）：收敛各业务域重复的领域基础设施实现与装配，并**收拢共享依赖**（`commons/{logging,security,web,rpc}`、`spring-boot-starter-web`/`-validation`、`mybatis-plus-spring-boot3-starter`/`jsqlparser`、`liquibase-core`、`postgresql`、`dubbo-spring-boot-starter`/`dubbo-nacos-spring-boot-starter`、`springdoc-openapi-starter-common`/`-webmvc-ui`）——各域 infrastructure 只声明本域特有依赖（如 auth 的 fastjson2/spring-security-crypto/data-redis），其余随本模块透传。`logging/DomainLoggerAdapter` 实现 `DomainLogger` 端口并委托 `commons/logging` 的 `LogUtils`；`spring/CommonInfrastructureAutoConfiguration` 通过 `META-INF/spring/...AutoConfiguration.imports` 自动装配（**不依赖域级 `@ComponentScan`，因为 bootstrap 只扫本域包**）：`@ConditionalOnMissingBean` 提供 `DomainLogger` Bean 与共享 `MybatisPlusInterceptor`（`PaginationInnerInterceptor(DbType.POSTGRE_SQL)`，各域 `MybatisPlusConfig` 只保留 `@MapperScan`）；`spring/AbstractDomainSpringDocConfig` 是 OpenAPI 分组配置抽象基类（就绪后打印文档地址），各域 `SpringDocConfig` 继承并只注册自己的 `GroupedOpenApi`。`@WebMvcTest` 切片默认禁用自动装配，需要 `DomainLogger` 的切片测试须在测试配置里显式提供 mock Bean（见 auth `TestWebMvcApplication`）。**实体表 DO 与仓储基类**：`persistence/dataobject/BaseDO`（id `@TableId(IdType.INPUT)` + deleted/createdAt/updatedAt）与 `BaseAuditDO extends BaseDO`（+createdBy/updatedBy/deletedBy/deletedAt），各业务域实体 DO 继承并只声明业务字段（MyBatis-Plus 沿继承层级映射列）；`persistence/repository/BaseMybatisPlusRepository`（构造注入 Mapper，泛型 `<M extends BaseMapper<D>, D extends BaseDO>`）收敛 upsert（`saveOrUpdate`，靠主键 selectById 判定插入/更新，`beforeCreate`/`beforeUpdate` 钩子留审计字段）、`findActiveById`（软删除/不存在回 empty）与 `softDeleteById`（置 deleted=true + 刷新 updatedAt）。**审计操作人规范（MUST）**：所有继承 `BaseAuditDO` 的实体仓储（auth 的 User/Role/Permission/Organization/Resource、tag 的 Tag/TagCategory、content 的 Content 等）都必须实现 `beforeCreate`（setCreatedBy + setUpdatedBy）、`beforeUpdate`（setUpdatedBy，并保留 existed 的 createdBy/deletedBy/deletedAt）、`deleteById`（前置 setDeletedBy + setDeletedAt），操作人统一取 `tokenContextProvider.getUserId().orElse(null)`（token 载荷中的 userId，不用 username）；有审计列的表必须全部有写入路径，无审计列的表（关联表、Session/RefreshToken、content_attachment/content_share/content_tag 等）无需操作人；所有写操作一律走仓储钩子，禁止 mapper.xml 直接 SQL 绕过。关联表 DO（无主键/无公共列）与 Session/RefreshToken 不继承基类。
- **分层异常按包分离**：`domains/common/domain` 提供三层异常基类并**分包**——`com.drizzlepal.domains.common.domain.exception.DomainException`、`com.drizzlepal.domains.common.application.exception.ApplicationException`、`com.drizzlepal.domains.common.infrastructure.exception.InfrastructureException`。三者均为抽象 `RuntimeException`，`getErrorCode()` 由具体子类类名派生（去 `Exception` 后缀，如 `AuthenticationFailedException` → `AuthenticationFailed`）。各业务域在对应层包里定义具体子类（如 auth 域的 5 个领域异常继承 `DomainException`、`EntityNotFoundException` 继承 `ApplicationException`、`RedisAccessException` 继承 `InfrastructureException`）。
- 依赖接入口径：某能力若已在职责正确的下层模块声明依赖并通过传递依赖在上层运行时生效，则视为**已接入**；不要仅为“显式声明”在上层模块重复添加同一依赖，除非功能边界或装配责任明确要求上层直接声明。
- Database connections must use environment/domain JDBC variables with explicit schema selection (for example `POSTGRES_DOMAIN_AUTH_JDBC_URL` with `currentSchema=auth`); do not add database-level fallback URLs back into application config.
- **Liquibase changelog 按域命名**：各域 changelog 放本域 infrastructure 的 `db/changelog/<domain>/` 下（如 `db/changelog/auth/db.changelog-master.xml`），应用配置 `spring.liquibase.change-log` 指向本域文件，多域整合时 classpath 不冲突。
- **Liquibase 变更追加规范（MUST）**：已提交/已落库的历史 changeset 文件只允许保持兼容性回放，不得直接修改其 DDL/DML 语义（包括 seed、索引、约束、表结构）；任何 schema/seed/权限资源调整都必须新增一个更高版本的 changeset 文件，并在 `db.changelog-master.xml` 里追加 include。若发现旧 changeset 设计不满足新需求，应通过“新增修正迁移 + 必要 rollback”覆盖，不得回写历史版本文件内容，以避免已执行环境 checksum/回放语义漂移。
- **每域 Liquibase 档案收敛为三文件（master/schema/seed）**：域目录 `db/changelog/<domain>/` 最多保留 `db.changelog-master.xml` + `<domain>-schema.xml` + `<domain>-seed.xml`（无数据域可省 seed）；master 只 include schema(/seed)。合并旧文件时把 changeset 原文整体搬入 schema（DDL）或 seed（数据），**changeset 的 id/author/逻辑必须原样保留**；若存在已执行过这些 changeset 的环境，必须给搬入的 changeset 加 `logicalFilePath="<旧文件路径>"`（Liquibase 以 (id, author, filename/logical) 识别，缺了会让旧环境当新 changeset 重跑）——auth-0004-system-backup、auth-tool-seed、content-body-capability、tag-tool-seed、tool-0003-icon-placeholder-cleanup 等历史合并即按此惯例（见对应域 schema/seed 内逻辑路径）。整库重建（删 `infrastructure/docker/developments/data/pg18-ha/node*` 后 `dev.sh up postgres-18-ha` 重新 deploy 单体）则不必加。
- **OpenAPI 分组按域注册**：不用 yaml `group-configs`，各域在 infrastructure 的 config 里定义一个 `GroupedOpenApi` `@Bean`（`.group("<域>").packagesToScan("com.drizzlepal.domains.<域>")`），并经 `.addOpenApiCustomizer(domainOpenApiCustomizer())` 把基类提供的标题/网关 server/Bearer 认证方案挂到**本域分组**上——禁止把该自定义器注册为全局 Bean（各域同名 Bean 在单体整合时会因 `allow-bean-definition-overriding` 互相覆盖，导致分组信息无法区分；标题须确定性设置 `"<分组> API"`，springdoc 预填默认 Info 使 `info==null` 守卫失效）；springdoc 自动发现所有分组 bean，整合时零配置合并；各域 `SpringDocConfig` 继承 `AbstractDomainSpringDocConfig`（`super("<域>", "com.drizzlepal.domains.<域>")`），就绪日志地址由基类按生效配置推导并受 `springdoc.api-docs.enabled` / `springdoc.swagger-ui.enabled` 门控（全关不打日志）。**认证（MUST）**：基类统一注入 `bearerAuth`（HTTP Bearer JWT）安全方案 + 根级 `security`；匿名接口经 `drizzlepal.openapi.anonymous-paths`（默认 `/api/auth/login,/api/auth/refresh`）豁免，豁免时 operation 的 `security` 必须显式置**空数组**（置 null 会继承根级要求）。**单体分组直达路由**：`bootstrap` 的 `MonolithDocsRouteController` 提供 `/drizzlepal/apidoc/<分组>/swagger`（302 预选 `urls.primaryName`）与 `/drizzlepal/apidoc/<分组>/json`（forward 分组 JSON），未知分组 404，前缀由 `drizzlepal.openapi.group-docs-prefix` 声明并驱动日志。**swagger-config 陷阱**：不要固定 `springdoc.swagger-ui.configUrl`（抑制分组 `urls` 下发 → UI 回退 petstore；已加 `disable-swagger-default-url: true` 兜底），且 springdoc 按请求前缀动态推导 configUrl 并固化单例，非常规前缀请求会污染——单体直达路由因此走独立命名空间。
- `commons/utils` shades `cn.hutool:hutool-core` → `com.drizzlepal.shaded.hutool`. Import hutool only in `com.drizzlepal.commons.utils`; blocked elsewhere by `settings/import-control.xml`.
- `commons/test` 是测试基础设施（`TestIo`/`TestIoExtension`，main 源码），包 `com.drizzlepal.commons.test`；`settings/import-control.xml` 仅在该包放行 `org.junit`。
- `commons/logging` 是日志体系封装（`com.drizzlepal.commons.logging`）：`AsyncLogAppender`（有界队列 + 后台 worker，日志先入队再投递），`FileLogOutputStrategy`（默认策略，按域滚动文件，按 `Marker` 拆分到与标记同名的小写文件，如 `OPERATION` → `operation.log`，可用 `markerFileNames` 映射覆盖），`LogOutputStrategy`/`LogOutputStrategies`（输出策略 SPI + 静态注册表，非 file 策略按 1 秒节流重试解析），`LogMarkers`/`LogUtils`（操作/接口/审计分类 Marker 封装）。`LogUtils` 依赖 logback classic `Logger` 的 `log(Marker, FQCN, int, String, Object[], Throwable)`（slf4j-api 2.0.9 无 `log(Marker, Level, ...)` 重载，级别整数用 `Level.toLocationAwareLoggerInteger`）。`settings/import-control.xml` 仅在该包放行 `org.slf4j`；`ch.qos.logback` 根级放行。
- `commons/structure` 已被移除（历史迁移来源），其中分页与树构建能力已迁入 `domains/common/domain` 的共享抽象口径，后续新增同类能力优先放共享通用域而不是业务域。
- `commons/web` 是 Web 基础组件模块（`com.drizzlepal.commons.web`）：包含 Web 侧 `TraceIdFilter`（响应头回写 `X-Trace-Id`）、Servlet 当前 token 来源 `ServletCurrentAccessTokenProvider`，以及对应的自动装配 `WebAutoConfiguration`。**MVC 全局异常处理**：`exception/GlobalExceptionHandler`（`@RestControllerAdvice`，经 `WebAutoConfiguration` 注册）将三层业务异常（`DomainException`/`ApplicationException` → 400，`InfrastructureException` → 500）与框架异常（参数校验 `INVALID_PARAMETER`、请求体 `INVALID_REQUEST_BODY`、405/415、`NoResourceFoundException` → 404、兜底 `INTERNAL_ERROR` 500）统一序列化为 `ErrorResponse`（定义在 `domains/common/domain.exception`，**仅 `code/type/message`**，状态码走 HTTP status、traceId 走 `X-Trace-Id` 响应头，不重复承载协议已表达的语义），未知异常不泄露内部消息。
- `commons/rpc` 是 RPC 基础组件模块（`com.drizzlepal.commons.rpc`）：包含 Dubbo consumer/provider 透传过滤器 `ContextPropagationDubboConsumerFilter` / `ContextPropagationDubboProviderFilter`，以及 Dubbo 当前 token 来源 `DubboCurrentAccessTokenProvider` 与自动装配 `RpcAutoConfiguration`。**RpcContext attachment 规范（MUST）**：跨 Dubbo 透传的数据一律收口到单一 attachment key `drizzlepal-rpc-context`，禁止再散用多个独立 key；payload 由 `DubboAttachmentContext` 统一代理读写（当前内含 `traceId`、`authorization`，后续扩展字段也必须继续走它），consumer 只写该 envelope，provider 只从该 envelope 绑定/读取，不得在业务代码里直接 `RpcContext.get*Attachment().setAttachment/getAttachment` 操作离散 key。provider 默认通过 `RpcAutoConfiguration` 的 `BeanPostProcessor` 为所有 `AbstractServiceConfig` 注入 `-exception,drizzlepalExceptionFilter` 过滤链，保留 `com.drizzlepal.*` 业务异常原样回传；Dubbo 严格序列化白名单通过 `commons/rpc` 的 `security/serialize.allowlist` 放行共享分层异常包。
- `commons/gateway` 是网关横切能力模块（`com.drizzlepal.commons.gateway`）：封装同一批能力（接口日志/流量统计/限流）同时支持 **MVC Servlet** 与 **WebFlux** 两种运行时，经 `GatewayMvcAutoConfiguration` / `GatewayReactiveAutoConfiguration`（`META-INF/spring/...AutoConfiguration.imports` 自动装配，按 `@ConditionalOnWebApplication(SERVLET/REACTIVE)` 自动选择）注册。**请求上下文**：`GatewayRequestContext` 为纯值对象（方法/路径/客户端 IP/traceId/起始时间），MVC 场景由 `RequestContextFilter` 构建并绑定 ThreadLocal（`finally` 解绑），Reactive 场景由 `RequestContextWebFilter`（`WebFilter`，最高优先级）构建并存入 `ServerWebExchange.getAttributes()`；各过滤器优先取用共享上下文（无上下文回退请求对象）——客户端 IP 统一由 `RemoteAddressResolver` 解析一次（优先 `X-Forwarded-For` 首个地址，同时提供 Servlet 和 Reactive 两种重载）。**配置开关**（`drizzlepal.gateway.*`，`@EnableConfigurationProperties`）：`enabled` 总开关默认 true、`access-log` 接口日志默认 true（不依赖 Redis，请求级 `LogUtils.interfaceLog` 落 `interface.log`，格式 `ACCESS <method> <uri> status=<n> cost=<n>ms ip=<ip> traceId=<tid>`）；`statistics` 流量统计默认 false、`rate-limit.enabled` 限流默认 false（MVC 侧 `@ConditionalOnBean(StringRedisTemplate)`，Reactive 侧 `@ConditionalOnBean(ReactiveStringRedisTemplate)`，需显式开启）。限流为 ZSet 滑动窗口（`RateLimitService` / `ReactiveRateLimitService`，Lua 脚本原子计数），按 `KeyStrategy`（`IP`/`IP_PATH`，默认 IP_PATH）构造 `gateway:rl:<dimension>` key，超限返回 429 并序列化 `ErrorResponse`（`code=RATE_LIMITED`），`rate-limit.excludePaths` 可放行 `/swagger-ui`、`/v3/api-docs` 等路径；流量统计 `TrafficStatisticsService` / `ReactiveTrafficStatisticsService` 按分钟桶 `gateway:stat:<yyyyMMddHHmm>` 的 Hash 字段 `"<method> <path> <status>"` 计数。限流/流量统计的 Redis 能力测试见 `GatewayRedisIntegrationTest`（单容器，串行）。**MVC 过滤器**：`filter/` 包下 `RequestContextFilter`、`AccessLogFilter`、`TrafficStatFilter`、`RateLimitFilter`（`jakarta.servlet.Filter`，经 `@Order` 排序）。**Reactive 过滤器**：`reactive/` 包下 `RequestContextWebFilter`、`AccessLogWebFilter`、`TrafficStatWebFilter`、`RateLimitWebFilter`（`WebFilter`，经 `@Order` 排序）。`GatewayExchangeContext` 桥接 Reactive 场景的上下文与 `ServerWebExchange` attributes。`ErrorResponse` 定义在 `domains/common/domain.exception`（与 `DomainException` 同模块，避免 `commons/web` 的 webmvc 依赖泄漏到 WebFlux 上下文）。
- `commons/security` 是公共安全能力模块（`com.drizzlepal.commons.security`）：包含 `AuthorizationHeaderUtils`、`AuthorizationHeaderProvider`、`CurrentAccessTokenProvider` 等令牌取件/解析抽象，访问令牌编解码 `AccessToken`/`TokenCodec`/`JwtTokenCodec`（HS256，载荷 sub/sid/uname/iat/exp），以及 `TokenContext`/`TokenContextProvider`（懒加载解析请求或 RPC 上下文的令牌并在线程级缓存载荷，同线程只解析一次）与 `SecurityAutoConfiguration`（`@ConditionalOnMissingBean` 提供默认 `TokenCodec`/`CurrentAccessTokenProvider`，密钥 `drizzlepal.security.token-secret`）。token 相关能力优先放该模块，不放 `filter`；auth/tag 两个应用均绑定同一 `AUTH_ACCESS_TOKEN_SECRET` 环境变量。tag 基础设施通过 `TokenContextProvider` 本地解 token 拿用户身份写审计字段，不再跨 Dubbo 调 auth API；`domains/auth/api` 的 `AuthApiService` 仅作为授权信息查询的 Dubbo 门面，不用于获取当前用户身份。**请求级清理（MUST）**：`TokenContext` 是线程级缓存，Tomcat 复用工作线程，若请求结束不清理，下一个未认证请求会命中同线程残留令牌造成越权（403→200）。`commons/web` 的 `TraceIdFilter`（最高优先级 `Filter`）`finally` 内除 `TraceId.clear()` 外一并 `TokenContext.clear()`；新增任何请求级 ThreadLocal 缓存都必须在同点清理。
- **通用 traceId**：`TraceId`（`com.drizzlepal.commons.logging`）基于 MDC 维护当前线程 traceId（键 `traceId`），提供 `get/put/clear/getOrCreate/generate/withTraceId`；Web 环境下由 `commons/web` 的 `TraceIdFilter` 自动装配并处理 `X-Trace-Id` 请求头，响应头回写，`finally` 清理；Dubbo 环境下由 `commons/rpc` 的 consumer/provider 过滤器透传并恢复 traceId。文件策略默认 pattern 与 `logback-spring.xml` 控制台 pattern 均含 `%X{traceId:-}`。日志事件在调用线程捕获 MDC 快照，故异步 Appender 输出时仍能带上 traceId。非 Web 场景（消息消费/定时任务）用 `TraceId.withTraceId` 包裹即可。
- `domains/tag` 已实现标签类别树与标签管理（`api/application/domain/infrastructure/bootstrap` 五层齐备，含 MyBatis/Liquibase 与测试）；`domains/schedule` 仍是 skeleton。
- `domains/audit` 已实现系统审计日志域（五层齐备，端口 9140-9143）：三张日志流水表 `operation_logs`（String 主键/`login_logs`（String 主键）/`runtime_logs`（Long 自增主键），DO 不继承 BaseDO/BaseAuditDO（不可变流水量，无软删除）；主控资源 seed 在 auth 域 `auth-seed.xml`（changeset `auth-0003-audit-seed`：8 资源 `menu.admin.logs` + `api.admin.logs.*` + `button.admin.logs.export`，超管绑定 + 6 条 ALL 数据权限策略）。**采集（三类异步入队 → 每 2s 批量落库，缓冲满丢弃计数 `AuditIngestBuffer.droppedSoFar()`）**：操作日志 = `@AuditLog` 注解 AOP 切面（`OperationAuditAspect`，Jackson 参数脱敏摘要 `AuditParamsDigest`）+ MVC 兜底拦截器 `AdminOperationAuditInterceptor`（`/api/admin/**` 非 GET、排除 `/api/admin/logs/**` 与已注解方法防重复）；认证日志 = auth 域应用端口 `LoginAuditRecorder` → `LoginAuditRecorderAdapter`（`infrastructure/audit/`）→ audit `AuditLogApiService` 门面（单体本地 bean / auth 微服务 profile 由 `AuthDubboReferenceConfig` ReferenceBean）——埋点在 `AuthApplicationServiceImpl` login 成功/失败(锁定)/logout/logoutAll/refresh-reject；运行日志 = `RuntimeLogCollectorMount`（SmartLifecycle 程序化挂 logback root Appender，只捕 WARN/ERROR+traceId，不改任何 logback-spring.xml）。查询 API `AuditLogAdminController`（`/api/admin/logs/{operations,logins,runtime,trace,stats}`，动作级权限 `api.admin.logs.*` 走 `AuthAuditAuthorizationPort`）；保留期清理 cron 每日 03:30（`drizzlepal.audit.retention.*` 90/90/30 天，物理 DELETE）。冲刷间隔 `drizzlepal.audit.flush-interval-ms`（测试中调大避免与显式冲刷竞争）。
- **标签多类别（多对多）跨域口径**：`tag.category` 关系由一对多改为多对多（`tag_category_rel`）。跨域标签读模型（auth/content/schedule 的 `TagInfo` 值对象、`ApiTagResult` 与各 `XxxTagResponse`）的 `categoryId`（单值）统一改为 `categoryIds`（`List<String>`）；跨域「子组织标签类别须落在父组织允许集合」的校验语义为：子标签**任一**类别命中父类别集合即合法。消费方改动会波及各域的 port impl、API facade 与 controller 映射，升级标签模型时须一并迁移。
- `domains/workflow` 已实现工作流引擎（`api/application/domain/infrastructure/bootstrap` 五层齐备）。领域层：`WorkflowDefinition`/`WorkflowInstance`/`WorkflowGraph`（`WorkflowNodeSpec`+`WorkflowEdgeSpec(condition)`，DAG 校验）/`WorkflowNodeExecution`（attempts 计数，`markRunning` 自增、`failNodeExecution` 不自增）；**四层执行上下文** `WorkflowContext`（`valueobject`，层为 `input`（实例入参，只读）/`variables`（跨节点共享变量，Output Mapping 写回）/`steps`（每节点 `{status,output,error,attempts}`）/`system`（实例元数据），`WorkflowInstance.buildContext()` 由聚合投影，`root()` 输出四键求值根）；**输入/输出映射** `WorkflowNodeSpec.inputMapping`（`节点入参字段 → 上下文表达式`，解析后并入节点 config）/`outputMapping`（`上下文写回路径 → 表达式`，支持 `variables.<name>` 与 `steps.<nodeKey>.output.<field>`）；**执行事件历史** `WorkflowEventType` + `WorkflowEvent`（`WorkflowInstance.recordEvent/getEvents`，随实例落 `events_json`）；AGENT 节点经端口适配：`domain/port/AgentExecutionPort`（单次 `execute` + 流式 `executeStream`）+ `AgentExecutionRequest/Result/AgentStreamEvent/AgentStreamListener`，基础设施默认装配 `PlaceholderAgentExecutionPort`（回显占位，生产可覆盖）。基础设施层：`run/WorkflowExecutor`（AGENT/HTTP/DELAY/MANUAL 四类节点，条件路由/并行分支/重试/超时/`#{...}` 模板渲染/Checkpoint 幂等续跑，节点执行前后做 Input Mapping 解析、Output Mapping 写回与事件记录）、`SpelWorkflowExpressionEvaluator`（注意 **Map 根对象必须注册 `org.springframework.context.expression.MapAccessor`**，否则条件求值/模板渲染抛 `WorkflowExpressionException`；接口含 `evaluate`（布尔）/`renderTemplate`（字符串模板）/`evaluateValue`（映射原始值））、`WorkflowHttpInvoker`/`RestClientWorkflowHttpInvoker`、`WorkflowExecutionServiceImpl`（`run`/`approve`/`cancel`/`resume`，事务提交后异步执行并缓存于 `runningInstances`）、`WorkflowController`（HTTP 9060，run 端点接受可选 `Map<String,Object> input` 请求体）。**执行语义**：边条件为裸 SpEL、求值根为 `WorkflowContext.root()` 四层投影（不带 `#{}`，如 `steps.CLASSIFY.output.choice == 'SEARCH'`、`steps.APPROVAL.output.approve == true`、`input.userId == 'U-1'`、`variables.orderId == 'O-1'`），`#{}` 仅用于节点配置模板与映射值（如 `#{steps.CREATE.output.orderId}`、`#{input.userId}`）；MANUAL 节点 `blockNodeExecution` 后实例进入 BLOCKED，`approveNodeExecution(approve/output/comment)` 驱动续跑，EVALUATE 时全节点 SUCCEEDED → 终态。**落库**：实例表新增 `input_json`/`variables_json`/`events_json` 列（Liquibase `0003-workflow-instance-context.xml`，不改历史 changeset），由 `WorkflowInstanceAssembler` 手工序列化/反序列化（`WorkflowEvent` 含 `LocalDateTime`，不可依赖裸 Jackson 默认序列化）。**集成测试**：`AbstractWorkflowIntegrationTest`（静态 PostgreSQL 16-alpine、init script 建 schema `workflow`、`currentSchema=workflow`、Liquibase 走 `classpath:/db/changelog/workflow/db.changelog-master.xml`、必须动态提供 `drizzlepal.security.token-secret` 供 `TokenContextProvider`）+ `TestWorkflowInfrastructureApplication`（`@ComponentScan(basePackages="com.drizzlepal.domains.workflow.infrastructure")` + `@EnableAutoConfiguration`，非显式 `@AutoConfiguration` spring-boot：`PlaceholderAgentExecutionPortConfiguration` 等 `@Configuration` 也会被扫入）。断言覆盖仓储往返（condition/attempts/input/variables/events 落库）、E2E run→BLOCKED→approve(true)→SUCCEEDED 与驳回路径（无出边 MANUAL 收尾，避免条件 XOR 未选分支永久 PENDING 卡死 RUNNING）。
- **名称唯一性校验（应用层 + DB 兜底）**：auth/tag 的实体表 name 字段（`users.username`、`roles.name`、`permissions.name`、`organizations.name`、`tag_category.name`、`tag(category_id,name)`）与关联表 `user_roles`/`role_permissions`/`permission_resources`/`user_organizations` 均有唯一约束。应用层在 admin service 的 create/update 调 `ensureNameUnique(id, name)` 时把**当前记录 id** 传给仓储（create 传 null），由仓储统一执行 `existsByNameAndIdNot(name, id)` 查重（SQL：`name = ? AND id != ? AND deleted = false`，id 为 null 时无 `id !=` 条件，等价纯 name 查重）——不在应用层用内存对象比对 self 名字（领域层无事务时不可靠）。DB 用 Postgres **部分唯一索引 `WHERE deleted = false`** 兜底（普通 unique 约束会让软删除记录占住名称，无法复用）。Liquibase 4.23 的 `createIndex` 不支持 `<where>`，故部分唯一索引用 `<sql dbms="postgresql">` 内联 SQL，见 auth `0008-auth-unique-constraints.xml`、tag `0003-tag-unique-name.xml`。
- **auth 域日志**：领域层定义日志端口 `DomainLogger`（`com.drizzlepal.domains.auth.domain.port`，审计/操作/接口三类），适配实现统一在 `domains/common/infrastructure`（`DomainLoggerAdapter`，经 `CommonInfrastructureAutoConfiguration` 自动装配）。`AuthDomainService`/`AuthApplicationServiceImpl`/6 个 admin 服务注入 `DomainLogger` 打操作/审计日志，控制器用 `LogUtils.interfaceLog` 打接口日志。
- **稳定权限模型规范（MUST）**：auth 域以 RBAC 为功能权限主轴，`resourceId` 必须是动作级稳定编码，推荐前缀 `menu.*` / `page.*` / `button.*` / `api.*`，例如 `api.admin.users.page`、`button.admin.users.delete`；`ResourceType` 仅作分类，不承载细粒度语义。按钮显隐看 `button.*`，接口放行看 `api.*`，菜单/页面看 `menu.*`/`page.*`。数据权限不得混入 `resource`，应单独通过 `data_permission_policies` 表表达（`scope_type` + `scope_values`，后者存逗号分隔的 ID 集合）。`DataScopeType` 现支持 `ALL`/`SELF` 与四类 ID 集合策略 `TAG_CATEGORY_ID_WHITELIST`/`TAG_CATEGORY_ID_BLACKLIST`/`TAG_ID_WHITELIST`/`TAG_ID_BLACKLIST`（针对 tag 域：标签类别与标签两级白/黑名单，可多条策略并存）。tag 域统一经 `resolveResourceAccess` 拿到 `DataAccessScope`（`selfOnly` + 四个 ID 集），判定语义为**黑名单优先于白名单，类别与标签两级取 AND**：命中类别黑名单或（类别白名单非空且不含该类别）→ 拒绝；再按标签黑/白名单同规则收敛。`AuthTagAuthorizationPort` 将 Dubbo 返回的 `ApiResourceAccessResult` 映射为 `TagDataScopeResult`，admin 服务在分页/树/详情/改删/建（含父类别）前逐实体校验。后端最终必须做兜底校验：功能权限在应用层统一入口校验，数据权限在查询/修改目标对象前校验，不允许仅依赖前端按钮隐藏。新增/修改资源种子、权限校验注解、控制器与应用服务时，必须同步更新该规范与测试。admin 动作级资源编码约定：`api.admin.<entity>.<action>`，users/roles/permissions/resources/data-permission-policies 用 `page/detail/create/update/delete`（users/roles/permissions/resources 另各附 `all` 下拉），organizations 用 `page/detail/create/update/delete/tree`；`super.admin.permission` 角色持有全部 admin 资源，实现见 `0012`/`0013`/`0016` seed（粗粒度 `api.admin.roles` 等已废弃）。菜单资源编码约定：前端顶部主导航 `menu.<section>`、各中心子导航 `menu.<section>.<page>`（认证中心为历史既有 `menu.admin.<page>`），与前端 `TOP_NAV_ITEMS`/各 shell 子导航一一对应，登记见 auth-seed（新增前端菜单页面时须同步补 seed 与超管绑定）。
- `domains/agentic` 已实现模型提供商管理（`domain/application/infrastructure/bootstrap` 齐备，无 api 层）：`Provider` 聚合（主键 varchar 对齐 `BaseDO`）、`ProviderAdminService`（create/update/page/detail/all/delete，动作级权限 `api.agentic.providers.*`）、`ProviderAdminController`（`/api/agentic/providers`）、Liquibase schema `agentic`。跨域授权经 `AuthAgenticAuthorizationPort` 注入本地/Dubbo `AuthApiService`：微服务 profile 下由 `AgenticDubboReferenceConfig`（`@Profile("microservice")`）提供，单体下由 auth 的 `@Component AuthApiServiceImpl` 同进程注入。**已并入根 `bootstrap` 单体**：pom 加 `-infrastructure`（排除 dubbo starters）+ master changelog 追加 include + `application.yml` 加 `drizzlepal.agentic.{encryption.key,provider.default-model}`；agentic 尚无 chat 后端接口。
- 根 `bootstrap` 是单体启动编排模块（`com.drizzlepal.bootstrap.DrizzlepalApplication`，profile `monolith`）：聚合全部领域 infrastructure（含 agentic）与 commons/gateway MVC 过滤器，并提供 `MonolithDocsRouteController` 分组直达文档路由（`/drizzlepal/apidoc/<分组>/swagger` 302 预选分组、`/drizzlepal/apidoc/<分组>/json` 转发 springdoc 分组端点、未知分组 404，与 springdoc 原生命名空间隔离）；`domains/*/bootstrap` 各域入口用于微服务形态（medgo 域无聚合 bootstrap，仅 staffing/shift/registration 三子域）。
- 根 `gateway` 是独立的 Spring Cloud Gateway 服务模块（`com.drizzlepal.gateway`）：基于 Reactive WebFlux 运行时（`spring-cloud-starter-gateway-server-webflux`），作为所有 API 的统一入口，按路径前缀将请求路由到各业务域服务（`/api/auth/**` → auth，`/api/admin/tags/**` / `/api/admin/tag-categories/**` → tag，其余 admin 路由到 auth）。依赖 `commons/gateway`（Reactive 运行时自动装配 `WebFilter` 链）、`commons/logging`、`spring-boot-starter-data-redis`。默认监听 `${GATEWAY_SERVER_PORT:9000}`，`drizzlepal.gateway.*` 控制各横切能力开关。路由目标通过 Nacos 服务发现（`lb://drizzlepal-domains-auth` / `lb://drizzlepal-domains-tag`），需配置 `NACOS_SERVER_ADDRS` 环境变量。**Nacos namespace/group 统一由环境变量驱动**（`.env` 手工维护区）：三个服务（gateway/auth/tag）的 `spring.cloud.nacos.discovery.{namespace,group}` 用 `${NACOS_NAMESPACE:}` / `${NACOS_GROUP:DEFAULT_GROUP}`，auth/tag 的 `dubbo.registry` 用 `group: ${NACOS_GROUP:DEFAULT_GROUP}-dubbo` + `parameters.namespace`（Dubbo 注册/发现独立成 `-dubbo` 后缀 group，与 HTTP 服务发现的 group 隔离）；group 为单值（`NacosDiscoveryProperties` 单值 group，跨域分组会导致 gateway 标准 discovery client 无法同时发现多组服务）。路由配置使用 `spring.cloud.gateway.server.webflux.*`（非旧 `spring.cloud.gateway.*`）。
- **api 层 Dubbo 服务注册**：各域 api 接口（`domains/*/api/service/*ApiService`）的实现类（`domains/*/infrastructure/api/*ApiServiceFacade`）用 `@DubboService` 注解注册到 Nacos，api command/result POJO 实现 `Serializable`（Dubbo RPC 传输要求），bootstrap 已配 `@EnableDubbo(scanBasePackages=...)`。**Dubbo 端口按域 env 驱动且互不冲突，全部落在 9000~9999（同域 http 基准 +1/+2/+3）**：`dubbo.protocol.port`（auth `${AUTH_DUBBO_PORT:9011}` / tag `${TAG_DUBBO_PORT:9021}` / schedule 9031 / content 9041）、`dubbo.application.qos-port`（`AUTH_DUBBO_QOS_PORT:9013` / `TAG_DUBBO_QOS_PORT:9023` / schedule 9033 / content 9043）、`dubbo.application.metadata-service-port`（`AUTH_DUBBO_METADATA_PORT:9012` / `TAG_DUBBO_METADATA_PORT:9022` / schedule 9032 / content 9042，缺省随机）；三组端口都在 `.env`。
- **Dev 种子管理员**：`admin` / `Admin@123456`（即 `0009` seed changelog 哈希明文；`public.users` 与 `auth.users` 两处同步）；账号锁定 5 次触发，解锁 `POST /api/admin/users/super.admin.user/unlock`；token 15 分钟。
- **`.env` 结构**：`.env` 整体为手工维护文件，连接信息对齐 sibling `infrastructure` 仓库的 `docker/developments/.env`（host 网络、主机 `127.0.0.1`、基础设施端口区间 `10000-39999`；Nacos `18948/18951/18954`、Redis 7.2 集群 `17379~17384`、PostgreSQL HA haproxy 读写口 `15450`、MinIO api 口 `19000`、ES http 口 `19200`）。服务自身端口统一落在 **9000~9999**：gateway 9000，各域按 10 个一段分配（auth 901x、tag 902x、schedule 903x、content 904x；段内 +0=HTTP、+1=Dubbo、+2=metadata、+3=QOS），medgo 域为子域形态（staffing 9070-9073 / shift 9080-9083 / registration 9090-9093，聚合 9050-9053 已回收），组合服务 auth-shift 9100-9103，agentic 9110-9113，tool 9120-9123，resume 9130-9133，audit 9140-9143，新域从 9150 起顺延并同步本文件与 new-domain skill。`application.yml` 一律用 `${VAR:default}` 引用；`.vscode/launch.json` 通过 `envFile` 整体加载 `.env` 启动 auth/tag/schedule/content/gateway（开发时是 VSCode debug 会话）。

## Formatting & checks

质量插件按 Maven profile 拆分，默认构建（compile/test/package）不跑任何检查/格式化插件，保持最快：

- **默认构建**：只有 compiler + flatten + surefire，适合日常开发与测试。
- **`-Pchecks`（质量门禁）**：Checkstyle（`settings/checkstyle.xml`，绑 `compile` 阶段）+ PMD / SpotBugs（绑 `verify` 阶段，产出报告不阻断，CI 显式跑 `pmd:check`/`spotbugs:check` 做门禁）。CI 的 Compile & Checkstyle 与 Static Analysis 阶段激活；本地验证用 `mvnd -Pchecks clean compile` 或 `clean verify`。
- **`-Pformat`（格式化）**：Spotless apply（Eclipse formatter `settings/java-formatter.xml`，绑 `process-sources`）。需要改写源码时显式 `-Pformat`；默认构建不自动改文件。
- Checkstyle 规则：120-char lines (excl. imports/comments/packages), 4-space indent, no tabs, max method 80 lines, max file 2000 lines, braces everywhere。
- Eclipse formatter 规则：continuation indent 8 spaces, `else`/`catch`/`finally` on same line as closing brace。
- All artifacts resolve through local Nexus (`localhost:18081`). If deps fail, check Nexus is up.
- Javadoc in Chinese; utility classes are static-only (no instantiation).
- Uses `${revision}` + `flatten-maven-plugin` — never hardcode versions in module POMs.

## Dependency versions

- Spring Boot: **3.5.16**（Tomcat 10.1.55，修复 CVE-2026-41293）
- Spring Cloud: **2025.0.3**（Gateway 4.3.1，修复 CVE-2025-41243）
- Base image: `bellsoft/liberica-openjdk-debian:17.0.16-cds`，Dockerfile 中 `apt-get upgrade` 修复 OS 级 CVE
- BouncyCastle: `bcprov-jdk18on:1.81.1`（修复 CVE-2025-14813，传递依赖）

## SCA (Trivy) 配置

Jenkinsfile SCA 阶段扫描规则：
- 仅阻断 **CRITICAL** 级别漏洞（`--severity CRITICAL --exit-code 1`）
- `--ignore-unfixed` 跳过无修复版本的 CVE（如 perl `fix_deferred`、zlib `will_not_fix`）
- Trivy 容器需要：`--add-host=host.docker.internal:host-gateway`（容器访问宿主 Nexus）、`--env-file` 传递认证（避免密码特殊字符 shell 转义问题）、`--insecure`（HTTP Nexus）
- 漏洞库通过 Nexus Docker registry 缓存（`host.docker.internal:18082/security/trivy-db`），认证通过 Jenkins `nexus-docker` 凭据
