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
- `commons/utils` shades `cn.hutool:hutool-core` → `com.drizzlepal.shaded.hutool`. Import hutool only in `com.drizzlepal.commons.utils`; blocked elsewhere by `settings/import-control.xml`.
- `domains/tag` and `domains/schedule` are skeletons (no deps yet).
- `bootstrap` is a placeholder; real entrypoint is `domains/auth/bootstrap/DrizzlepalDomainsAuthBootstrap`.

## Formatting & checks

- Checkstyle (`settings/checkstyle.xml`, runs at `compile`): 120-char lines (excl. imports/comments/packages), 4-space indent, no tabs, max method 80 lines, max file 2000 lines, braces everywhere.
- Eclipse formatter (`settings/java-formatter.xml`, runs at `process-sources`): continuation indent 8 spaces, `else`/`catch`/`finally` on same line as closing brace.
- All artifacts resolve through local Nexus (`localhost:28081`). If deps fail, check Nexus is up.
- Javadoc in Chinese; utility classes are static-only (no instantiation).
- Uses `${revision}` + `flatten-maven-plugin` — never hardcode versions in module POMs.
