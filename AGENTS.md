# AGENTS.md

## Build

Use `mvnd` (Maven Daemon), not `mvn`. Always pass `-s settings/settings.xml`.

```bash
JAVA_HOME=/home/songyu/data/mise/installs/java/liberica-17.0.16+12 \
/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd \
  -e -s settings/settings.xml -f pom.xml \
  '-Dmaven.test.skip=true' clean compile
```

For a single module, target its own `pom.xml` (e.g. `-f commons/utils/pom.xml`).

**Dependency order** (build dependents after deps): `commons/utils` - `commons/jdbc` — then any `domains/*` submodule — then `bootstrap`.

## Java version trap

`mise where java` returns `26.0.1`. The project uses **Java 17** everywhere except `commons/utils` which targets **Java 8**. Always hardcode:

```bash
JAVA_HOME=/home/songyu/data/mise/installs/java/liberica-17.0.16+12
```

Using Java 26 breaks MyBatis-Plus lambda serialization (`OgnlException` on `s -> s.getXxx()`).

## Testing

All tests are in `domains/auth/infrastructure`. Run them with:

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
- **必写（MUST）**：所有测试方法都必须埋点 `TestIo.input(...)` / `TestIo.output(...)`——每个测试方法至少 input 与 output 各一次（纯断言/构造型用例确无输入时至少写 output 并在注释或 key 上说明）；key 用简洁英文，断言前把被测结果记入 `output`。全部 41 个测试类已埋点（`commons/utils` 4 + 根 `bootstrap` 1 + `domains/auth/{domain,application,bootstrap}` 19 + infrastructure 17）
- 渲染器自包含 HTML（无外部 css/images），surefire-report 插件已不再使用

- `-Dapi.version=1.44` fixes Docker API incompatibility (Testcontainers 1.20.4 shades docker-java 3.4.0 which defaults to API 1.32; Docker 29.5.2 requires ≥1.40). Also persisted in `~/.testcontainers.properties`.
- Integration tests (8 classes, ~53 tests) use Testcontainers (PostgreSQL + Redis). **Run one at a time** — container ports conflict in parallel:
  `UserRepositoryImplIntegrationTest`, `UserQueryImplIntegrationTest`, `RedisSessionRepositoryImplIntegrationTest`, `RedisRefreshTokenRepositoryImplIntegrationTest`, `AuthApplicationServiceIntegrationTest`, `RefreshTokenRepositoryImplIntegrationTest`, `SessionRepositoryImplIntegrationTest`, `AuthQueryRepositoryImplIntegrationTest`
- Unit tests (36 tests, no containers) can run together:
  `AuthControllerTest,RandomRefreshTokenGeneratorTest,BcryptPasswordEncoderAdapterTest,JwtAccessTokenServiceTest,UuidIdentifierGeneratorTest,Sha256RefreshTokenHasherTest,UserAdminControllerTest,AuthTokenStoreProviderConditionTest,AuthApiServiceFacadeTest`

### MyBatis-Plus lambda caveat

Never use `s -> s.getXxx()` lambdas in `LambdaQueryWrapper` / `LambdaUpdateWrapper`. Java 17+ generates synthetic names (`lambda$method$n`) that serialization fails to parse. Always use method references:

```java
// WRONG — OgnlException at runtime
.eq(s -> s.getUsername(), username)
// CORRECT
.eq(UserDO::getUsername, username)
```

## Module structure

- **Hexagonal architecture** in `domains/auth`: `api` (Dubbo facade) -> `infrastructure` (Spring/MyBatis/Redis) -> `application` (app services) -> `domain` (pure model).
- Database connections must use environment/domain JDBC variables with explicit schema selection (for example `POSTGRES_DOMAIN_AUTH_JDBC_URL` with `currentSchema=auth`); do not add database-level fallback URLs back into application config.
- **Liquibase changelog 按域命名**：各域 changelog 放本域 infrastructure 的 `db/changelog/<domain>/` 下（如 `db/changelog/auth/db.changelog-master.xml`），应用配置 `spring.liquibase.change-log` 指向本域文件，多域整合时 classpath 不冲突。
- **OpenAPI 分组按域注册**：不用 yaml `group-configs`，各域在 infrastructure 的 config 里定义一个 `GroupedOpenApi` `@Bean`（`.group("<域>").packagesToScan("com.drizzlepal.domains.<域>")`，见 `SpringDocConfig`），springdoc 自动发现所有分组 bean，整合时零配置合并。
- `commons/utils` shades `cn.hutool:hutool-core` → `com.drizzlepal.shaded.hutool`. Import hutool only in `com.drizzlepal.commons.utils`; blocked elsewhere by `settings/import-control.xml`.
- `commons/test` 是测试基础设施（`TestIo`/`TestIoExtension`，main 源码），包 `com.drizzlepal.commons.test`；`settings/import-control.xml` 仅在该包放行 `org.junit`。
- `domains/tag` and `domains/schedule` are skeletons (no deps yet).
- `bootstrap` is a placeholder; real entrypoint is `domains/auth/bootstrap/DrizzlepalDomainsAuthBootstrap`.

## Formatting & checks

- Checkstyle (`settings/checkstyle.xml`, runs at `compile`): 120-char lines (excl. imports/comments/packages), 4-space indent, no tabs, max method 80 lines, max file 2000 lines, braces everywhere.
- Eclipse formatter (`settings/java-formatter.xml`, runs at `process-sources`): continuation indent 8 spaces, `else`/`catch`/`finally` on same line as closing brace.
- All artifacts resolve through local Nexus (`localhost:28081`). If deps fail, check Nexus is up.
- Javadoc in Chinese; utility classes are static-only (no instantiation).
- Uses `${revision}` + `flatten-maven-plugin` — never hardcode versions in module POMs.
