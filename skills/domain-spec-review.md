# 域代码规范审查与对齐 Skill：domain-spec-review

## 用途

将新落地或已落地的业务域（如 audit、risk、tag、schedule、content、resume、tool、workflow、agentic 等）的代码结构、异常规范、值对象模式、仓储接口、基础设施基类、日志配置与 **auth 领域** 保持一致，确保全仓库代码规范统一。

## 适用场景

- 新业务域代码编写完成，需集成到主构建前做规范校验
- 已有业务域代码与 auth 基准存在偏差，需统一对齐
- 准备发版前，对相关域做最后规范审查

## 审查前提

- 已读懂 `domains/auth/` 五层架构作为基准模板
- 已读懂 `domains/common/domain/` 与 `domains/common/infrastructure/` 的共享基类
- 已读懂 `AGENTS.md` 中的模块结构、依赖版本、构建规则
- backend 版本已在 `backend/pom.xml` 的 `<revision>` 中定义（如 `1.5.2`）

---

## 第一阶段：读取 auth 基准模板

### 1.1 阅读关键基准文件

按顺序阅读以下文件，理解 auth 域的规范：

| 文件                                                                                                                                  | 用途                                                              |
| ------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------- |
| `domains/auth/pom.xml`                                                                                                                | 域级 POM 结构与模块顺序                                           |
| `domains/auth/domain/pom.xml`                                                                                                         | domain 层 POM 依赖规范                                            |
| `domains/auth/application/pom.xml`                                                                                                    | application 层 POM 依赖规范                                       |
| `domains/auth/infrastructure/pom.xml`                                                                                                 | infrastructure 层 POM 依赖规范                                    |
| `domains/auth/bootstrap/pom.xml`                                                                                                      | bootstrap 层 POM 与构建插件规范                                   |
| `domains/auth/domain/src/main/java/com/drizzlepal/domains/auth/domain/model/aggregate/User.java`                                      | 聚合根模式（继承 AbstractAuditableAggregate）                     |
| `domains/auth/domain/src/main/java/com/drizzlepal/domains/auth/domain/model/valueobject/UserId.java`                                  | 值对象模式（继承 AbstractDomainValueObject）                      |
| `domains/auth/domain/src/main/java/com/drizzlepal/domains/auth/domain/exception/UsernameDuplicateException.java`                      | 领域异常模式（继承 DomainException）                              |
| `domains/auth/domain/src/main/java/com/drizzlepal/domains/auth/domain/repository/UserRepository.java`                                 | 仓储接口模式（继承 DomainRepository）                             |
| `domains/auth/application/src/main/java/com/drizzlepal/domains/auth/application/exception/EntityNotFoundException.java`               | 应用异常模式（继承 ApplicationException）                         |
| `domains/auth/infrastructure/src/main/java/com/drizzlepal/domains/auth/infrastructure/persistence/dataobject/UserDO.java`             | DO 模式（继承 BaseAuditDO）                                       |
| `domains/auth/infrastructure/src/main/java/com/drizzlepal/domains/auth/infrastructure/persistence/repository/UserRepositoryImpl.java` | 仓储实现模式（继承 BaseMybatisPlusRepository）                    |
| `domains/auth/infrastructure/src/main/java/com/drizzlepal/domains/auth/infrastructure/controller/admin/UserAdminController.java`      | 控制器模式（继承 AbstractInfrastructureController，加 @AuditLog） |
| `domains/auth/bootstrap/src/main/java/com/drizzlepal/domains/auth/bootstrap/DrizzlepalDomainsAuthBootstrap.java`                      | bootstrap 入口模式                                                |
| `domains/auth/bootstrap/src/main/resources/logback-spring.xml`                                                                        | 日志配置模式（AsyncLogAppender、domain 隔离）                     |

### 1.2 阅读共享基类

| 基类                               | 包路径                                                 | 作用                     |
| ---------------------------------- | ------------------------------------------------------ | ------------------------ |
| `AbstractAuditableAggregate`       | `domains.common.domain.model.aggregate`                | 聚合根审计字段基类       |
| `AbstractDomainValueObject`        | `domains.common.domain.model.valueobject`              | 值对象基类               |
| `DomainException`                  | `domains.common.domain.exception`                      | 领域异常基类             |
| `DomainRepository`                 | `domains.common.domain.repository`                     | 仓储标记接口             |
| `ApplicationException`             | `domains.common.application.exception`                 | 应用异常基类             |
| `BaseAuditDO`                      | `domains.common.infrastructure.persistence.dataobject` | 带审计字段的 DO 基类     |
| `BaseDO`                           | `domains.common.infrastructure.persistence.dataobject` | 普通 DO 基类（含软删除） |
| `BaseMybatisPlusRepository<M, D>`  | `domains.common.infrastructure.persistence.repository` | 仓储实现基类             |
| `AbstractInfrastructureConfig`     | `domains.common.infrastructure.config`                 | 配置类基类               |
| `AbstractInfrastructureController` | `domains.common.infrastructure.controller`             | 控制器基类               |

---

## 第二阶段：POM.xml 规范校验

### 2.1 域级 POM（`domains/<域>/pom.xml`）

检查并修正：

```xml
<parent>
    <groupId>com.drizzlepal</groupId>
    <artifactId>drizzlepal-domains</artifactId>
    <version>${revision}</version>
</parent>

<groupId>com.drizzlepal.domains</groupId>
<artifactId>drizzlepal-domains-<域></artifactId>
<packaging>pom</packaging>
<modules>
    <module>api</module>
    <module>domain</module>
    <module>application</module>
    <module>infrastructure</module>
    <module>bootstrap</module>
</modules>
<name>Drizzlepal Domains <域></name>
<description>drizzlepal <域>领域</description>
```

**常见问题**：

- ❌ parent 版本硬编码（如 `1.5.1`）→ 必须改为 `${revision}`
- ❌ groupId 是 `com.drizzlepal` → 必须改为 `com.drizzlepal.domains`
- ❌ modules 顺序错误 → 必须按 `api/domain/application/infrastructure/bootstrap` 顺序

### 2.2 各层 POM（`domains/<域>/<层>/pom.xml`）

每层 pom 必须：

- parent 为 `drizzlepal-domains-<域>`，版本 `${revision}`
- groupId 为 `com.drizzlepal.domains.<域>`
- artifactId 为 `drizzlepal-domains-<域>-<层>`
- 依赖版本全部用 `${revision}`，不得硬编码

### 2.3 Bootstrap POM 额外要求

- 必须包含 `spring-boot-maven-plugin`
- `maven-jar-plugin` 配置 `mainClass` 为域 bootstrap 类
- 必须包含 `maven-dependency-plugin`
- 必须依赖 `drizzlepal-commons-test`（test scope）
- bootstrap 域如有 `logback-spring.xml`，需补充 `drizzlepal-commons-logging` 依赖

---

## 第三阶段：Domain 层规范校验

### 3.1 值对象（`domain/model/valueobject/`）

每个 ID 值对象必须：

- 继承 `com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject`
- 私有 final 字段 `value`
- 构造函数校验非空非空白
- 提供 `getValue()`
- 重写 `equals()` / `hashCode()`（基于 value）

### 3.2 领域异常（`domain/exception/`）

- 新增 `<域>DomainException` 抽象基类，继承 `DomainException`
- 具体异常（如 `RiskRuleDuplicateException`）直接继承 `DomainException`，提供带 message 的构造函数
- 应用层异常（`application/exception/`）改继承 `ApplicationException`

### 3.3 聚合根模型（`domain/model/aggregate/` 或 `domain/model/`）

- 聚合根继承 `AbstractAuditableAggregate`
- 不可实体记录（如风控规则、事件）可用 `record`，但不继承 `AbstractAuditableAggregate`
- 所有字段需有 JavaDoc 说明

### 3.4 仓储接口（`domain/repository/`）

- 继承 `com.drizzlepal.domains.common.domain.repository.DomainRepository`
- 方法签名：`save`、`findById(ID)`、`delete(ID)`、`page(Query)` 等
- 查询条件封装在 `domain/query/` 中的 Query record

### 3.5 查询条件（`domain/query/`）

- 每个查询记录以 `Query` 结尾（如 `RiskRuleQuery`）
- 字段全部可空，为空即不过滤

---

## 第四阶段：Application 层规范校验

### 4.1 应用服务接口

- 继承 `com.drizzlepal.domains.common.application.service.ApplicationService`
- 方法签名使用领域模型和命令/结果对象

### 4.2 应用异常

- 继承 `com.drizzlepal.domains.common.application.exception.ApplicationException`
- 子类简单类名派生为 errorCode（如 `EntityNotFoundException` → `EntityNotFound`）

### 4.3 命令/结果对象（`application/admin/command/` 和 `application/admin/result/`）

- Command 以 `Command` 结尾，Result 以 `Result` 结尾
- 字段对应领域模型字段

---

## 第四阶段：Infrastructure 层规范校验

### 5.1 DO（`infrastructure/persistence/dataobject/`）

- 实体表 DO 继承 `BaseAuditDO`（有软删除/审计列）
- 不可变流水表（如风险事件、运行日志）可继承 `BaseDO`（无软删除）
- 只声明业务字段，不重复基类字段

### 5.2 仓储实现（`infrastructure/persistence/repository/`）

- 继承 `com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository<M, D>`
- 构造注入 Mapper
- 写操作走 `saveOrUpdate`、`softDeleteById` 等基类钩子
- `beforeCreate`/`beforeUpdate` 钩子补充操作人（`tokenContextProvider.getUserId().orElse(null)`）

### 5.3 记录装配（`infrastructure/persistence/assembler/`）

- 静态工具类，私有构造函数
- `toDo()`：领域记录 → DO
- `toRecord()`：DO → 领域记录
- 注意 `Boolean deleted` 与 `boolean deleted` 的类型不兼容，需 `getDeleted() != null && getDeleted()`

### 5.4 控制器（`infrastructure/controller/admin/`）

- 继承 `AbstractInfrastructureController`
- 类上加 `@Tag(name = "<域>...")` 和 `@RestController`、`@RequestMapping("/api/...")`
- 写操作方法加 `@AuditLog(module = "<域>-<实体>", action = "<动作>", targetType = "<实体>")`
- 所有写操作方法加 `@Valid @RequestBody`（如适用）
- 使用 `LogUtils.interfaceLog` 打接口日志
- 使用 `currentUserId()` 从 `TokenContextProvider` 获取操作人

### 5.5 配置类（`infrastructure/config/`）

- `SpringDocConfig` 继承 `AbstractDomainSpringDocConfig`，构造参数 `("<域>", "com.drizzlepal.domains.<域>")`
- 其他配置类继承 `AbstractInfrastructureConfig`

### 5.6 授权端口（`infrastructure/authorization/`）

- 如需跨域资源授权，实现 `<域>AuthorizationPort` 接口，Dubbo 调 auth 的 `AuthApiService`

---

## 第五阶段：Bootstrap 层规范校验

### 6.1 Bootstrap 入口类

- 类名 `<域>Domains<域>Bootstrap`
- 加 `@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.<域>")`
- 如需 Dubbo，加 `@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.<域>")`

### 6.2 logback-spring.xml

参考 auth 域模板，关键点：

- `<domain>audit</domain>` 或 `<domain>risk</domain>`（域名隔离）
- `<markerFileNames>OPERATION:operation;INTERFACE:interface;AUDIT:audit</markerFileNames>`

### 6.3 Bootstrap POM

- 必须包含 `spring-boot-maven-plugin`、`maven-jar-plugin`（配置 mainClass）、`maven-dependency-plugin`
- 必须依赖 `drizzlepal-commons-test`（test scope）

---

## 第六阶段：集成测试规范

### 7.1 测试基类

- 继承 `Abstract<域>IntegrationTest`
- 使用 `PostgreSQLContainer<>("postgres:16-alpine")` 静态容器
- `@DynamicPropertySource` 配置 `spring.liquibase.change-log` 指向本域 changelog
- 注入 `drizzlepal.security.token-secret` 测试值

### 7.2 测试应用

- `@SpringBootConfiguration + @EnableAutoConfiguration + @ComponentScan`
- 跨域 Dubbo 依赖用桩 Bean 替代（如 `AuthApiService` 桩）

### 7.3 测试埋点

- 每个测试方法必须 `TestIo.input(...)` 和 `TestIo.output(...)` 各至少一次
- key 用简洁英文

### 7.4 运行测试

```bash
JAVA_HOME=/home/songyu/data/mise/installs/java/liberica-17.0.16+12 \
/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd \
  -e -s settings/settings.xml \
  -pl domains/<域>/infrastructure -am \
  '-Dtest=<TestClassName>' '-DfailIfNoTests=false' \
  '-Dsurefire.failIfNoSpecifiedTests=false' test
```

---

## 第七阶段：集成点与构建验证

### 8.1 domains/pom.xml

- 加回 `<module><域></module>`（按字母顺序插入）

### 8.2 bootstrap/pom.xml

- 加 `<域>-infrastructure` 依赖，排除 dubbo starters

### 8.3 db.changelog-master.xml

- 追加 `<include file="db/changelog/<域>/db.changelog-master.xml" .../>`

### 8.4 全量构建

```bash
cd /home/songyu/data/organization/drizzlepal/backend
mvn install -DskipTests -q
```

---

## 第八阶段：提交与发版

### 8.1 版本 bump

- 修改 `backend/pom.xml` 的 `<revision>`（如 `1.5.1` → `1.5.2`）
- 域内所有 pom.xml 的 parent version 同步更新为新版本（或统一用 `${revision}`）

### 8.2 提交

```bash
git add backend/domains/<域>/ backend/pom.xml
git commit -m "refactor: <域>域代码规范对齐 auth 领域标准"
```

### 8.3 打 tag 并推送

```bash
git tag -a bootstrap-v<版本> -m "release: bootstrap v<版本>"
git push origin master
git push origin bootstrap-v<版本>
./scripts/subtree-push.sh backend
```

### 8.4 Jenkins 发布部署

1. 触发 `backend-release-bootstrap` 构建（参数 `RELEASE_VERSION=<版本>`, `SERVICE=bootstrap`）
2. 触发 `deploy-backend-bootstrap` 部署（参数 `IMAGE_TAG=<版本>`, `SERVICE=bootstrap`）
3. 线上验收：`9005/v3/api-docs/swagger-config` 200，`13000` 管理端登录 `admin/Admin@123456`，<域> API 验证通过

---

## 常见问题与避坑

| 问题                          | 现象                                                   | 修复                                                      |
| ----------------------------- | ------------------------------------------------------ | --------------------------------------------------------- |
| parent 版本硬编码             | Maven 无法解析 `${revision}`                           | 改为 `${revision}`，parent 指向 `drizzlepal-domains-<域>` |
| 多个 public 类在一个文件      | 编译报错 `class X is public`                           | 拆分为独立文件                                            |
| `isDeleted()` 找不到符号      | `BaseAuditDO` 用 `Boolean getDeleted()`                | 改为 `getDeleted() != null && getDeleted()`               |
| `@AuditLog` 类找不到          | infrastructure pom 缺少 `drizzlepal-domains-audit-api` | 补充依赖                                                  |
| bootstrap 缺少 logging 依赖   | logback-spring.xml 中 `AsyncLogAppender` 找不到        | 补充 `drizzlepal-commons-logging`                         |
| Nexus 缓存导致 1.x.0 下载失败 | Jenkins 构建报 `Non-resolvable parent POM`             | 改用新版本号（如 1.x.1），避开缓存                        |

---

## 输出示例：审查发现记录

```
[域: risk]
- [ ] pom.xml: parent 版本硬编码 1.5.1 → ${revision}
- [ ] pom.xml: groupId com.drizzlepal → com.drizzlepal.domains.risk
- [ ] domain: 缺少 RiskRuleId 值对象 → 新增
- [ ] domain: RiskRuleDuplicateException 继承 RuntimeException → 改继承 DomainException
- [ ] infrastructure: RiskRuleDO 未继承 BaseAuditDO → 改继承
- [ ] infrastructure: 缺少 @AuditLog 注解 → 补充
- [ ] bootstrap: 缺少 logback-spring.xml → 新增
- [ ] 编译: 整个 backend mvn install 通过
```

---

## 参考

- `AGENTS.md`：模块结构、依赖版本、构建规则、Liquibase 规范、OpenAPI 分组规范
- `domains/auth/`：完整的参考实现（五层齐备，含测试）
- `domains/common/`：共享基类与异常基类定义
