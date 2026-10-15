---
name: new-domain
description: 按 drizzlepal 规范新建业务领域模块（domains/<name>）或向既有领域新增业务能力。Use when 创建新领域、新增业务域、搭建领域模块、实现 domain/application/infrastructure 分层代码。触发词：新建领域、新领域、domain scaffold、五层、六边形。以 schedule/tag 模块为参考实现。
---

# 新建业务领域（drizzlepal 六边形五层规范）

在 `domains/<name>/` 下按六边形架构建 `api / application / domain / infrastructure / bootstrap` 五层。参考实现：`domains/schedule`（完整五层 + 标签跨域）与 `domains/tag`。构建/测试命令、MyBatis-Plus 陷阱见 AGENTS.md；本 skill 专注**新领域落地步骤与代码骨架**。

## 0. 注册与接线（先做）

1. `domains/pom.xml` 的 `<modules>` 加 `<module><name></module>`。
2. `domains/<name>/pom.xml`（packaging=pom，parent=`com.drizzlepal.domains:domains`），`<modules>` 含 5 个子模块（顺序任意，参考 schedule）。
3. 子模块 parent=`com.drizzlepal.domains.<name>:<name>`，groupId=`com.drizzlepal.domains.<name>`，版本一律 `${revision}`，**不得硬编码版本**。
4. 依赖方向（单向）：`domain` 只依赖 `domains/common:domain`；`application` 依赖 `domain`；`api` 无依赖（纯 POJO，接口实现放 infra）；`infrastructure` 依赖 `api`+`application`+`domains/common:infrastructure`（共享依赖由此透传）+ 本域特有依赖 + 需消费的其它域 `api`（如消费 tag 就加 `com.drizzlepal.domains.tag:api`）；`bootstrap` 依赖 `infrastructure` + `nacos-discovery`。
5. 网关路由：`gateway/src/main/resources/application.yml` 的 `spring.cloud.gateway.server.webflux.routes` 加 `<name>` 与 `<name>-docs` 两条（`/api/<name>/**,/api/admin/<name>/**` → `lb://drizzlepal-domains-<name>`；`/docs/<name>/**` 直通）。

## 1. 领域层（domain，纯模型，无 Spring/Dubbo/MyBatis）

包：`com.drizzlepal.domains.<name>.domain.{model,repository,port,exception}`

- **聚合** `model/aggregate/<X>.java`：final id VO + 业务字段；构造器做必填/取值范围校验（`requireText`/`requireTime` 风格，非法抛 `IllegalArgumentException` 或领域异常）；提供 setter 变更字段；跨域引用（如标签）只存 `List<String> tagIds` 并在 setter 里 `normalize`（null→空、去空、去重）。
- **值对象** `model/valueobject/<X>Id.java`（包装 String）、跨域数据 `model/valueobject/TagInfo.java` 风格（final 字段 + getter）。
- **枚举** `model/enums/`：如 `XStatus { PENDING, ... }`，DB 存 `.name()`。
- **异常** `exception/<X>NotFoundException.java`：继承 `com.drizzlepal.domains.common.domain.exception.DomainException`，构造器 `super("中文消息: " + id)`，类名去 `Exception` 后缀即 errorCode。应用层异常继承 `ApplicationException`，基础设施继承 `InfrastructureException`（分包在 `domains/common/domain.exception`）。
- **端口** `port/<Y>QueryPort.java`：跨域数据查询抽象，如 `TagQueryPort.findByIds(List<String>) → List<TagInfo>`（javadoc 注明由哪一域提供）。
- **仓储** `repository/<X>Repository.java`：`save`、`findById`、`deleteById`、域内查询方法。

## 2. 应用层（application，用例编排）

包：`com.drizzlepal.domains.<name>.application.{command,result,query,exception}` + 根包 `XService/XServiceImpl` + `admin/XAdminService/XAdminServiceImpl`

- **command** `command/Create<X>Command.java`、`Update<X>Command.java`：final 字段构造器 + getter。
- **result** `result/<X>Result.java`：给 Controller/API 用，含已装配的跨域信息（`List<TagInfo> tags`）。
- **query** `query/<X>Query.java`：读侧抽象 `findById`、`findPage(...)` → `PageResult<X>`（来自 `domains/common/domain.structure`）。
- **service** `XServiceImpl`：注入仓储 + `DomainLogger`（`domains/common.domain.port`）+ 跨域端口；构造器在 `infrastructure/config/<X>ApplicationConfig` 里以 `@Bean` 方式手动装配（**不用 @Service**）。
  - 归属校验：用户侧方法用 `requireOwnedX(id, ownerId)`，非属主抛 `XNotBelongToUserException`。
  - 跨域校验/装配：`resolveRequiredTags`（缺标签抛 `XTagNotFoundException`）+ `loadTagIndex`/`toTagIndex`（批量一次 Dubbo 取回 `Map<String, TagInfo>` 再装配，**禁止 N+1**）。
  - 操作日志：每次写操作 `domainLogger.operation("... id={} title={}", ...)`。
- **admin** `XAdminServiceImpl`：注入仓储 + query + `DomainLogger` + 跨域端口；`page(Pageable, ...)` 批量装配。
- **当前用户**：Controller 层 `tokenContextProvider.getUserId().orElseThrow(CurrentUserNotFoundException::new)`，`CurrentUserNotFoundException` 放 `application/exception`（继承 `ApplicationException`）。

## 3. API 层（api，Dubbo 门面）

包：`com.drizzlepal.domains.<name>.api.{service,command,result}`

- **result/command** POJO 一律 `implements Serializable`（`serialVersionUID = 1L`，final 字段 + getter）。
- **service** `<X>ApiService.java`：纯接口（如 `getTagsByIds`、`get<X>ById`）。**实现类放基础设施层**（`infrastructure/api/*Facade`，`@DubboService`），api 层保持零依赖。

## 4. 基础设施层（infrastructure）

包：`com.drizzlepal.domains.<name>.infrastructure.{config,controller,api,persistence,port}`（+ 本域特有如 `storage`/`search`）

- **DO** `persistence/dataobject/<X>DO.java`：实体表继承 `domains/common:infrastructure` 的 `BaseAuditDO`（`@TableName("<x>")`，`@TableId(IdType.INPUT)` 在 BaseDO 已配）；关联表 DO 不继承基类。
- **Mapper** `persistence/mapper/<X>Mapper.java`：实体表 `extends BaseMapper<XDO>`；关联表用原生 SQL 注解（`@Insert`/`@Delete`/`@Select` + `@Param`，text block SQL），如 `ScheduleTagMapper`。
- **Assembler** `persistence/assembler/<X>Assembler.java`：`toDomain(DO)` / `toDomain(DO, List<String> tagIds)` / `toDataObject(X)`。
- **Repository** `persistence/repository/<X>RepositoryImpl.java`：`extends BaseMybatisPlusRepository<Mapper, XDO> implements XRepository`；save 用 `saveOrUpdate`，关联表用「先删后插」`replaceTags` 式重建；`beforeCreate`/`beforeUpdate` 钩子经 `TokenContextProvider` 填 createdBy/updatedBy（统一取 `getUserId()`，不用 username），delete 前置 deletedBy/deletedAt。
- **Query** `persistence/query/<X>QueryImpl.java`：`@Component`，`QueryWrapper`（一律 `eq("deleted", false)`），`selectPage` 返回 `new PageResult<>(records, mpPage.getTotal(), page, size)`。
- **Port 实现** `port/<Y>QueryPortImpl.java`：`@Component` + `@DubboReference(check = false)` 注入他域 `*ApiService`，把 api result 映射为域值对象。
- **Config**：
  - `<X>ApplicationConfig`（`@Configuration`）：`@Bean` 手动 new 各应用服务并注入依赖。
  - `<X>MybatisPlusConfig`（`@Configuration` + `@MapperScan("...persistence.mapper")`）。
  - `SpringDocConfig extends AbstractDomainSpringDocConfig`，`super("<name>", "com.drizzlepal.domains.<name>")` + `GroupedOpenApi` Bean（`.pathsToMatch("/api/**")`）。
- **Controller** `controller/<X>Controller.java`（用户侧，`@RequestMapping("/api/<name>s")`）+ `controller/admin/<X>AdminController.java`（`/api/admin/<name>s`）：注入应用服务 + `TokenContextProvider`；`LogUtils.interfaceLog("接口调用 ...", ...)`；DTO 转 command/result 用私有 `toXxx` 方法；分页响应 `dto/<X>PageResponse`（records/total/page/size）。
- **DTO** `controller/dto/<X>CreateRequest.java`（`jakarta.validation` 注解）、`<X>Response.java`（final 字段）。
- **Dubbo 门面** `api/<X>ApiServiceFacade.java`：`@DubboService`，委托应用服务，把 result 映射为 api POJO。

## 5. 数据库（liquibase）

- changelog 放本域：`domains/<name>/infrastructure/src/main/resources/db/changelog/<name>/db.changelog-master.xml`（include 各 changeset）+ `changes/000N-*.xml`。
- bootstrap 的 `application.yml`：`spring.liquibase.change-log: classpath:/db/changelog/<name>/db.changelog-master.xml`。
- 表列约定：id varchar(64) PK、业务字段、`deleted` boolean 默认 false、`created_by/at`、`updated_by/at`、`deleted_by/at`（与 `BaseAuditDO` 对齐）；常用查询列建 `idx_` 索引。
- 名称唯一性：应用层 create/update 调 `ensureNameUnique(id, name)`，仓储 `existsByNameAndIdNot(name, id)`（SQL `name=? AND id!=? AND deleted=false`）；DB 用**部分唯一索引**兜底，liquibase `createIndex` 不支持 `<where>`，故用 `<sql dbms="postgresql">CREATE UNIQUE INDEX ... ON <table> (name) WHERE deleted = false;</sql>`（见 auth `0008`、tag `0003`）。

## 6. 启动层（bootstrap）

- `DrizzlepalDomains<Name>Bootstrap`：`@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.<name>")` + `@SpringBootApplication(scanBasePackages = "com.drizzlepal.domains.<name>")`。
- `application.yml`（参考 schedule/bootstrap）：
  - `server.port: ${<NAME>_SERVER_PORT:90NN}`（服务端口统一落在 9000~9999；已用 gateway 9000、auth 9010、tag 9020、schedule 9030、content 9040、workflow 9060、medgo 子域 9070-9093、auth-shift 9100-9103、agentic 9110-9113、tool 9120-9123、resume 9130-9133，新域从 9140 起每 10 个一段顺延）。
  - datasource：`url: ${POSTGRES_DOMAIN_<NAME>_JDBC_URL}`（带 `currentSchema=<name>`）、`username/password: ${POSTGRES_ENV_MANAGER_USER/PASSWORD}`。
  - nacos discovery：`server-addr/username/password` + `namespace: ${NACOS_NAMESPACE:}` + `group: ${NACOS_GROUP:DEFAULT_GROUP}`。
  - springdoc：`path: /docs/<name>/v3/api-docs`、`swagger-ui: /docs/<name>/swagger-ui.html`。
  - `drizzlepal.security.token-secret: ${AUTH_ACCESS_TOKEN_SECRET:...}`。
  - dubbo：`application.name=${spring.application.name}`、`qos-port`/`metadata-service-port`/`protocol.port` 用 `${<NAME>_DUBBO_*_PORT}` 且与既有端口不冲突（同域内 http 基准 +1/+2/+3：auth 9011/tag 9021/schedule 9031/content 9041，qos 9013/9023/9033/9043，metadata 9012/9022/9032/9042），registry `group: ${NACOS_GROUP:DEFAULT_GROUP}-dubbo` + `parameters.namespace`。
- `.env` **手工维护区**追加：`<NAME>_SERVER_PORT`、三组 Dubbo 端口、`POSTGRES_DOMAIN_<NAME>_JDBC_URL` 及本域特有变量（MinIO/ES 等）；自动脚本区不覆盖此处。

## 7. 测试（全部用例必须埋 `TestIo.input/output`）

- **单测**（无容器，可同模块并跑）：`XServiceImplTest`（用内存替身实现仓储/端口，如匿名 `TagQueryPort`）、`XAdminServiceImplTest`、`XControllerTest`（`@WebMvcTest` + mock service，`TestWebMvcApplication` 需显式提供 `DomainLogger` mock）、`XApiServiceFacadeTest`。
- **集成**（Testcontainers，**一次只跑一个类**，加 `-Dapi.version=1.44`）：`XRepositoryImplIntegrationTest`、`XQueryImplIntegrationTest`；新基础设施（MinIO/ES）对应容器测试。测试类置于 `src/test/...`，切片测试须处理 `@ComponentScan` 扫描陷阱（见 AGENTS.md）。
- 报告：`./scripts/test-report.sh <TestClass>`（一次一个集成类；单测可多类同模块）。

## 8. 构建命令（Java 17 必须硬编码）

```bash
JAVA_HOME=/home/songyu/data/mise/installs/java/liberica-17.0.16+12 \
/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd \
  -e -s settings/settings.xml -f domains/<name>/<layer>/pom.xml '-Dmaven.test.skip=true' clean install
```

先构建 domain → application → api → infrastructure → bootstrap（或按依赖顺序逐个 `install`，依赖经本地 Nexus 解析）。最后根目录 `-f pom.xml -Pchecks clean compile` 全量验证 + checkstyle（0 violations，checks profile 绑 compile 阶段）。

## 9. 常见陷阱速查

- MyBatis-Plus lambda：`LambdaQueryWrapper` 一律用方法引用（`XDO::getField`），**禁用** `s -> s.getX()`（Java 17 合成名导致 OgnlException）。
- 共享依赖走 `domains/common:infrastructure` 透传；不要重复声明除非功能边界要求。
- 跨域数据禁止在 service 内循环逐条 Dubbo——先批量取回建 index 再装配。
- api/command/result 必须 `Serializable`；Dubbo 端口互不冲突。
- 名字唯一校验在应用层 + DB 部分唯一索引双保险；软删除记录不能占住唯一名。
