# 后端代码全面规范审查报告 — domains/message

- **评审日期**：2026-10-22
- **评审范围**：`backend/domains/message/` 全部文件（5 层 Maven 多模块：api/application/domain/infrastructure/bootstrap，含 Liquibase changelog 与测试文件）
- **审查标准**：`reviewer.md`「后端审查规范标准（基于 domains/auth 模块）」，7 个维度（目录结构、类职责、类继承、接口继承、命名、注释/Javadoc、红线要点）
- **被审文件清单**：
  - api: `api/src/main/java/com/drizzlepal/domains/message/api/service/MessageApiService.java`
  - application: `application/service/MessageService.java`, `application/service/impl/MessageServiceImpl.java`, `application/assembler/CommentAssembler.java`, `application/assembler/MessageAssembler.java`, `application/command/{CommentCreateCmd,CommentPageQuery,MessagePageQuery,MessageReadAllCmd}.java`, `application/result/{CommentDTO,MessageDTO,ReadAllResult}.java`
  - domain: `domain/Message.java`, `domain/Comment.java`, `domain/exception/{CommentNotFoundException,InvalidNestedReplyException,MessageNotFoundException}.java`, `domain/port/{CommentRepository,MessageRepository}.java`
  - infrastructure: `infrastructure/api/MessageApiServiceFacade.java`, `infrastructure/bootstrap/MessageApplication.java`, `infrastructure/config/{MessageApplicationConfig,MybatisPlusConfig}.java`, `infrastructure/controller/message/MessageController.java`, `infrastructure/controller/message/dto/CommentCreateRequest.java`, `infrastructure/persistence/assembler/{CommentDOAssembler,MessageDOAssembler}.java`, `infrastructure/persistence/dataobject/{CommentDO,MessageDO}.java`, `infrastructure/persistence/mapper/{CommentMapper,MessageMapper}.java`, `infrastructure/persistence/mapper/xml/{CommentMapper.xml,MessageMapper.xml}`, `infrastructure/persistence/repository/{CommentRepositoryImpl,MessageRepositoryImpl}.java`, `infrastructure/src/main/resources/application.yml`, `infrastructure/src/main/resources/db/changelog/message/{db.changelog-master.xml,message-schema.xml}`
  - bootstrap: 仅 `bootstrap/pom.xml`，无源码目录
  - 测试: `domain/src/test/.../CommentTest.java`, `MessageTest.java`; `application/src/test/.../MessageServiceImplTest.java`; `infrastructure/src/test/.../MessageControllerTest.java`, `CommentRepositoryImplTest.java`, `MessageRepositoryImplTest.java`
- **评审结论**：**gap**（存在 blocker，见下方异议清单；不得提交，派回 backend-dev 修复）

---

## 1. 目录结构审查

| 检查项                                                          | 结果    | 说明                                                                                                                                                      |
| --------------------------------------------------------------- | ------- | --------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 五层模块齐全（api/application/domain/infrastructure/bootstrap） | pass    | 5 个子目录均存在，各自独立 `pom.xml`                                                                                                                      |
| 源码根包为 `com.drizzlepal.domains.message.<层>`                | pass    | 如 `com.drizzlepal.domains.message.api.service`、`com.drizzlepal.domains.message.application.service` 等                                                  |
| bootstrap 模块仅负责启动，不含业务逻辑                          | **gap** | `bootstrap/pom.xml` 仅有 POM，**无 `src/` 目录**，实际入口类 `MessageApplication.java` 挤在 `infrastructure/bootstrap/` 包下，未独立成 bootstrap 模块源码 |

## 2. 类职责审查

| 层             | 检查项                                                          | 结果              | 说明                                                                                                   |
| -------------- | --------------------------------------------------------------- | ----------------- | ------------------------------------------------------------------------------------------------------ |
| api            | 仅暴露 Dubbo 门面接口，无业务逻辑/无 SQL/无事务注解/无 @Service | pass              | `MessageApiService` 仅 `extends ApiService`，接口为空                                                  |
| api            | 接口不应为空（应至少暴露 Dubbo 方法签名）                       | minor             | `MessageApiService` 接口体为空，无任何方法定义                                                         |
| application    | 事务编排、DO↔DTO 转换、权限校验                                 | pass              | `MessageServiceImpl` 做编排与转换，`@Transactional` 用于事务                                           |
| application    | 不含 SQL、不直接操作数据库连接                                  | pass              | 未见 SQL、未直接操作 JDBC                                                                              |
| application    | 不依赖 infrastructure 包下的具体实现类                          | pass              | 仅依赖 domain 层端口接口                                                                               |
| application    | Assembler 不应在 application 层，应在 infrastructure 层         | **major**         | `CommentAssembler`、`MessageAssembler` 位于 `application/assembler/`，且加了 `@Component`              |
| domain         | 聚合根封装纯业务逻辑，无 Spring/MyBatis/Dubbo 注解、无 SQL      | pass              | `Message`、`Comment` 纯 POJO，仅继承 `AbstractAuditableAggregate`                                      |
| domain         | 值对象/ID 封装不可变属性与校验                                  | pass              | ID 为 `final String`，构造器初始化                                                                     |
| domain         | 端口接口定义基础设施需实现的能力                                | pass              | `CommentRepository`、`MessageRepository` 继承 `DomainRepository`                                       |
| infrastructure | DO 继承 `BaseAuditDO`                                           | pass              | `MessageDO`、`CommentDO` 皆继承 `BaseAuditDO`                                                          |
| infrastructure | Repository 实现继承 `BaseMybatisPlusRepository<Mapper, DO>`     | pass              | `MessageRepositoryImpl`、`CommentRepositoryImpl` 符合                                                  |
| infrastructure | 写操作走仓储钩子，禁止 mapper.xml 直接 SQL 绕过审计钩子         | **blocker/major** | `markReadById` / `markAllReadByReceiverId` 直接 `mapper.update()` 绕过 `beforeUpdate` 钩子（见红线#1） |
| infrastructure | 配置类 `@Configuration`                                         | pass              | `MessageApplicationConfig`、`MybatisPlusConfig` 均 `@Configuration`                                    |
| infrastructure | Dubbo 服务实现 `@DubboService`                                  | pass              | `MessageApiServiceFacade` 加 `@Component` + `@DubboService`                                            |
| infrastructure | MVC 控制器 `@RestController`                                    | pass              | `MessageController` 加 `@RestController`                                                               |
| infrastructure | 微服务入口类                                                    | pass              | `MessageApplication` 加 `@SpringBootApplication` + `@EnableDubbo`                                      |
| infrastructure | 端口适配实现                                                    | N/A               | 无独立端口适配类（Repository 实现直接实现领域端口）                                                    |
| bootstrap      | 仅负责启动，无 @Service/@Controller/@Repository                 | **gap**           | bootstrap 模块无源码，入口在 infrastructure 模块                                                       |

## 3. 类继承审查

| 类                                       | 文件:行                                                | 期望父类                                | 实际父类                                                            | 结果        |
| ---------------------------------------- | ------------------------------------------------------ | --------------------------------------- | ------------------------------------------------------------------- | ----------- |
| 聚合根 `Message`                         | `domain/Message.java:6`                                | `AbstractAuditableAggregate`            | `AbstractAuditableAggregate`                                        | pass        |
| 聚合根 `Comment`                         | `domain/Comment.java:6`                                | `AbstractAuditableAggregate`            | `AbstractAuditableAggregate`                                        | pass        |
| DO `MessageDO`                           | `persistence/dataobject/MessageDO.java:8`              | `BaseAuditDO`                           | `BaseAuditDO`                                                       | pass        |
| DO `CommentDO`                           | `persistence/dataobject/CommentDO.java:8`              | `BaseAuditDO`                           | `BaseAuditDO`                                                       | pass        |
| Repository 实现 `MessageRepositoryImpl`  | `persistence/repository/MessageRepositoryImpl.java:21` | `BaseMybatisPlusRepository<Mapper, DO>` | `BaseMybatisPlusRepository<MessageMapper, MessageDO>`               | pass        |
| Repository 实现 `CommentRepositoryImpl`  | `persistence/repository/CommentRepositoryImpl.java:21` | `BaseMybatisPlusRepository<Mapper, DO>` | `BaseMybatisPlusRepository<CommentMapper, CommentDO>`               | pass        |
| Controller `MessageController`           | `controller/message/MessageController.java:42`         | `AbstractInfrastructureController`      | `AbstractInfrastructureController`                                  | pass        |
| Dubbo 服务实现 `MessageApiServiceFacade` | `api/MessageApiServiceFacade.java:12`                  | `AbstractApiService`                    | `AbstractApiService`                                                | pass        |
| 应用服务实现 `MessageServiceImpl`        | `service/impl/MessageServiceImpl.java:34`              | `AbstractApplicationService`            | `implements MessageService`（未继承 `AbstractApplicationService`）  | **major**   |
| 领域异常 `CommentNotFoundException`      | `domain/exception/CommentNotFoundException.java:6`     | `DomainException`                       | `NotFoundException`（`NotFoundException` 不继承 `DomainException`） | **blocker** |
| 领域异常 `MessageNotFoundException`      | `domain/exception/MessageNotFoundException.java:6`     | `DomainException`                       | `NotFoundException`（同上）                                         | **blocker** |
| 领域异常 `InvalidNestedReplyException`   | `domain/exception/InvalidNestedReplyException.java:6`  | `DomainException`                       | `DomainException`                                                   | pass        |

> 注：`NotFoundException` 定义于 `com.drizzlepal.domains.common.domain.exception.NotFoundException`，`extends RuntimeException implements DomainExceptionContract`，**不继承** `DomainException`。域层异常应直接继承 `DomainException`。

## 4. 接口继承审查

| 接口/类                                      | 文件:行                                            | 期望                                                                       | 实际                                               | 结果      |
| -------------------------------------------- | -------------------------------------------------- | -------------------------------------------------------------------------- | -------------------------------------------------- | --------- |
| Repository 端口（领域层）`CommentRepository` | `domain/port/CommentRepository.java:10`            | `extends DomainRepository`                                                 | 符合                                               | pass      |
| Repository 端口（领域层）`MessageRepository` | `domain/port/MessageRepository.java:10`            | `extends DomainRepository`                                                 | 符合                                               | pass      |
| 服务接口 `MessageService`                    | `service/MessageService.java:16`                   | `extends ApplicationService`                                               | 符合                                               | pass      |
| API 服务接口 `MessageApiService`             | `api/service/MessageApiService.java:6`             | `extends ApiService`                                                       | 符合                                               | pass      |
| Mapper `MessageMapper`                       | `persistence/mapper/MessageMapper.java:7`          | `extends InfrastructureMapper<MessageDO>`                                  | 符合                                               | pass      |
| Mapper `CommentMapper`                       | `persistence/mapper/CommentMapper.java:7`          | `extends InfrastructureMapper<CommentDO>`                                  | 符合                                               | pass      |
| Assembler `MessageDOAssembler`               | `persistence/assembler/MessageDOAssembler.java:11` | `implements InfrastructureAssembler`                                       | 符合，但不满足 final/私有构造/静态方法（见红线#9） | **major** |
| Assembler `CommentDOAssembler`               | `persistence/assembler/CommentDOAssembler.java:11` | `implements InfrastructureAssembler`                                       | 同上                                               | **major** |
| API 命令/结果                                | N/A                                                | `*Command extends AbstractApiCommand`, `*Result extends AbstractApiResult` | N/A（API 接口为空，无命令/结果 POJO）              | minor     |

## 5. 命名审查

| 类别              | 文件:行                                                                           | 期望命名                        | 实际命名                                        | 结果                  |
| ----------------- | --------------------------------------------------------------------------------- | ------------------------------- | ----------------------------------------------- | --------------------- |
| API 门面接口      | `api/service/MessageApiService.java`                                              | `*ApiService`                   | `MessageApiService`                             | pass                  |
| API 实现          | `api/MessageApiServiceFacade.java`                                                | `*ApiServiceImpl`               | `MessageApiServiceFacade`                       | **minor**             |
| 应用服务接口      | `service/MessageService.java`                                                     | `*Service`                      | `MessageService`                                | pass                  |
| 应用服务实现      | `service/impl/MessageServiceImpl.java`                                            | `*ServiceImpl`                  | `MessageServiceImpl`                            | pass                  |
| 领域仓储端口      | `domain/port/CommentRepository.java`, `MessageRepository.java`                    | `*Repository`                   | 符合                                            | pass                  |
| 领域仓储实现      | `persistence/repository/CommentRepositoryImpl.java`, `MessageRepositoryImpl.java` | `*RepositoryImpl`               | 符合                                            | pass                  |
| 领域聚合根        | `domain/Message.java`, `Comment.java`                                             | 业务实体名（无 Aggregate 后缀） | `Message`, `Comment`                            | pass                  |
| DO                | `persistence/dataobject/MessageDO.java`, `CommentDO.java`                         | `*DO`                           | 符合                                            | pass                  |
| Mapper            | `persistence/mapper/MessageMapper.java`, `CommentMapper.java`                     | `*Mapper`                       | 符合                                            | pass                  |
| Assembler (infra) | `persistence/assembler/MessageDOAssembler.java`, `CommentDOAssembler.java`        | `*Assembler`                    | 符合                                            | pass                  |
| Assembler (app)   | `application/assembler/CommentAssembler.java`, `MessageAssembler.java`            | `*Assembler`                    | 符合命名，但位置不应在 application 层           | **major**（见类职责） |
| Controller        | `controller/message/MessageController.java`                                       | `*Controller`                   | `MessageController`                             | pass                  |
| Controller DTO    | `controller/message/dto/CommentCreateRequest.java`                                | `*Request`                      | `CommentCreateRequest`                          | pass                  |
| 配置类            | `config/MessageApplicationConfig.java`, `MybatisPlusConfig.java`                  | `*Config`                       | 符合                                            | pass                  |
| Bootstrap 入口    | `bootstrap/MessageApplication.java`                                               | `*Bootstrap`                    | `MessageApplication`                            | **minor**             |
| 领域端口接口      | `domain/port/CommentRepository.java`, `MessageRepository.java`                    | `*Port`                         | `*Repository`（仓储端口特例，与 auth 模块一致） | pass                  |
| 异常              | `domain/exception/*Exception.java`                                                | `*Exception`                    | 符合                                            | pass                  |

## 6. 注释 / Javadoc 审查

| 文件:行                                       | 问题                                                                                       | 严重级 | 建议                                    |
| --------------------------------------------- | ------------------------------------------------------------------------------------------ | ------ | --------------------------------------- |
| `domain/Message.java:8-20`                    | 字段 `id`/`receiverId`/`senderId`/`content`/`type`/`readStatus`/`relatedId` 缺少中文行注释 | minor  | 补充中文行注释说明字段语义              |
| `domain/Comment.java:8-22`                    | 字段缺少中文行注释                                                                         | minor  | 补充中文行注释                          |
| `persistence/dataobject/MessageDO.java:10-20` | 字段缺少中文行注释                                                                         | minor  | 补充中文行注释                          |
| `persistence/dataobject/CommentDO.java:10-22` | 字段缺少中文行注释                                                                         | minor  | 补充中文行注释                          |
| `api/service/MessageApiService.java:5`        | 类级 Javadoc 已有，但接口无方法                                                            | minor  | 接口若无方法应补全 Dubbo 方法签名或说明 |
| 其余公开类/方法/构造器                        | 均有中文 Javadoc，含 `@param`/`@return`                                                    | pass   | 无                                      |

## 7. 红线审查要点（逐条核对）

| #   | 红线                                                                                                                                                                     | 核对结果                                                                                                               | 文件:行                                                                    |
| --- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------- |
| 1   | 写操作必须走仓储钩子，禁止 mapper.xml 直接 SQL 绕过审计钩子                                                                                                              | **违反**：`markReadById` / `markAllReadByReceiverId` 直接 `mapper.update()`，未走 `beforeUpdate` 钩子                  | `persistence/repository/MessageRepositoryImpl.java:97`, `:111`             |
| 2   | DO 必须有审计字段，操作人取 `tokenContextProvider.getUserId().orElse(null)`                                                                                              | pass：`beforeCreate`/`beforeUpdate`/`deleteById` 均写入审计字段，操作人取自 `tokenContextProvider`                     | `MessageRepositoryImpl.java:138-150`, `CommentRepositoryImpl.java:133-145` |
| 3   | 聚合根必须继承 `AbstractAuditableAggregate`                                                                                                                              | pass：`Message`、`Comment` 皆继承                                                                                      | `Message.java:6`, `Comment.java:6`                                         |
| 4   | Repository 实现必须继承 `BaseMybatisPlusRepository<Mapper, DO>`                                                                                                          | pass：两仓储实现均符合                                                                                                 | `MessageRepositoryImpl.java:21`, `CommentRepositoryImpl.java:21`           |
| 5   | Controller 必须继承 `AbstractInfrastructureController`，不含业务逻辑                                                                                                     | pass：`MessageController` 仅做 DTO↔Command 转换                                                                        | `MessageController.java:42`                                                |
| 6   | 异常必须按层继承正确基类（领域→DomainException）                                                                                                                         | **违反**：`CommentNotFoundException`、`MessageNotFoundException` 继承 `NotFoundException`（非 `DomainException` 子类） | `CommentNotFoundException.java:6`, `MessageNotFoundException.java:6`       |
| 7   | 分页必须用 `PageResult`                                                                                                                                                  | pass：`listMessages`/`listComments` 返回 `PageResult<*>`                                                               | `MessageService.java:27`, `:58`                                            |
| 8   | Dubbo 命令/结果必须 Serializable + serialVersionUID，继承 `AbstractApiCommand`/`AbstractApiResult`；服务实现需 `@Component` + `@DubboService`，继承 `AbstractApiService` | pass（形式上）：`MessageApiServiceFacade` 符合；但 API 接口为空，无命令/结果 POJO                                      | `MessageApiServiceFacade.java:10-12`                                       |
| 9   | Assembler 必须是 final 类、私有构造器、静态 toDO/toDomain，实现 `InfrastructureAssembler`                                                                                | **违反**：`MessageDOAssembler`、`CommentDOAssembler` 非 final、有 `@Component`、默认公共构造器、非静态方法             | `MessageDOAssembler.java:11`, `CommentDOAssembler.java:11`                 |
| 10  | 配置类必须继承 `AbstractInfrastructureConfig`，`@MapperScan` 仅在 `*MybatisPlusConfig` 中声明本域 Mapper 包                                                              | pass：两配置类均继承 `AbstractInfrastructureConfig`，`@MapperScan` 仅在 `MybatisPlusConfig`                            | `MessageApplicationConfig.java:12`, `MybatisPlusConfig.java:11`            |

---

## 异议清单（按严重级排序）

### Blocker（2 条，导致 gap）

1. **`backend/domains/message/domain/src/main/java/com/drizzlepal/domains/message/domain/exception/CommentNotFoundException.java:6`**
   - 严重级：blocker
   - 依据：红线#6（领域异常必须继承 `DomainException`）；`NotFoundException` 定义为 `extends RuntimeException implements DomainExceptionContract`，**不继承** `DomainException`；`CommentNotFoundException` 位于 domain/exception 包下，应为领域异常。
   - 建议修法：让 `CommentNotFoundException` 直接继承 `DomainException`，或让 `NotFoundException` 继承 `DomainException`（需评估对其他域的影响，建议前者）。

2. **`backend/domains/message/domain/src/main/java/com/drizzlepal/domains/message/domain/exception/MessageNotFoundException.java:6`**
   - 严重级：blocker
   - 依据：同 #1，`MessageNotFoundException` 同属 domain/exception 包，应继承 `DomainException`。
   - 建议修法：让 `MessageNotFoundException` 直接继承 `DomainException`。

### Major（6 条）

3. **`backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/repository/MessageRepositoryImpl.java:97`**
   - 严重级：major
   - 依据：红线#1（写操作必须走仓储钩子）；`markReadById` 直接 `mapper.update(dataObject, wrapper)`，绕过 `BaseMybatisPlusRepository.beforeUpdate` 审计钩子。
   - 建议修法：改为先 `findById` 加载聚合根，调用领域方法标记已读，再通过 `saveOrUpdate` 或仓储专用更新方法走 `beforeUpdate` 钩子；或在 `BaseMybatisPlusRepository` 中提供带审计字段的更新模板方法。

4. **`backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/repository/MessageRepositoryImpl.java:111`**
   - 严重级：major
   - 依据：同 #3，`markAllReadByReceiverId` 直接 `mapper.update()` 绕过审计钩子。
   - 建议修法：同上，走仓储钩子。

5. **`backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/assembler/MessageDOAssembler.java:11`**
   - 严重级：major
   - 依据：红线#9（Assembler 必须是 `final` 类、私有构造器、静态 `toDO`/`toDomain` 方法，实现 `InfrastructureAssembler`）；实际为非 final 类、加 `@Component`、默认公共构造器、非静态方法。
   - 建议修法：去掉 `@Component`，改为 `final class`，私有构造器，将 `toDataObject`/`toDomain` 改为 `static` 方法。

6. **`backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/assembler/CommentDOAssembler.java:11`**
   - 严重级：major
   - 依据：同 #5。
   - 建议修法：同上。

7. **`backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/assembler/CommentAssembler.java:11`**
   - 严重级：major
   - 依据：类职责审查（Assembler 属于 infrastructure 层，不应在 application 层，且不应加 `@Component`）。
   - 建议移法：将 `CommentAssembler` 移至 `infrastructure/persistence/assembler/`，或重命名并明确为 application 层 DTO 转换器（但按标准应移至 infrastructure）。

8. **`backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/assembler/MessageAssembler.java:10`**
   - 严重级：major
   - 依据：同 #7。
   - 建议修法：同上。

9. **`backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/service/impl/MessageServiceImpl.java:33`**
   - 严重级：major
   - 依据：类继承审查（应用服务实现应继承 `AbstractApplicationService`）；类职责审查（application 层不应加 Spring `@Service`，应由 infrastructure 配置类显式装配 bean）；实际加了 `@Service` 且未继承 `AbstractApplicationService`，同时 `MessageApplicationConfig` 又手动 `new MessageServiceImpl(...)`，可能导致重复 Bean 注册。
   - 建议修法：去掉 `@Service`，让 `MessageServiceImpl` 继承 `AbstractApplicationService`；由 `MessageApplicationConfig` 的 `@Bean` 方法负责装配。

10. **`backend/domains/message/bootstrap/pom.xml`（模块级）**
    - 严重级：major
    - 依据：目录结构审查（bootstrap 应为独立模块，含启动入口源码）；实际 `bootstrap/` 仅有 `pom.xml`，无 `src/`，入口类 `MessageApplication` 在 `infrastructure/bootstrap/` 包下。
    - 建议修法：在 `bootstrap/src/main/java/com/drizzlepal/domains/message/bootstrap/MessageApplication.java` 建立入口类，或将 `infrastructure/bootstrap/MessageApplication.java` 移至 bootstrap 模块。

### Minor（5 条）

11. **`backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/api/MessageApiServiceFacade.java:12`**
    - 严重级：minor
    - 依据：命名审查（API 实现应命名 `*ApiServiceImpl`）；实际为 `*ApiServiceFacade`。
    - 建议修法：重命名为 `MessageApiServiceImpl`。

12. **`backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/bootstrap/MessageApplication.java:9`**
    - 严重级：minor
    - 依据：命名审查（Bootstrap 入口应命名 `*Bootstrap`）；实际为 `MessageApplication`。
    - 建议修法：重命名为 `MessageBootstrap`（并同步更新 `bootstrap/pom.xml` 的 `mainClass`）。

13. **`backend/domains/message/api/src/main/java/com/drizzlepal/domains/message/api/service/MessageApiService.java:6`**
    - 严重级：minor
    - 依据：Dubbo 门面接口应至少暴露一个方法签名；实际接口体为空。
    - 建议修法：补充跨域调用所需的 Dubbo 方法定义（命令/结果 POJO 继承 `AbstractApiCommand`/`AbstractApiResult` 并实现 `Serializable`）。

14. **`backend/domains/message/domain/src/main/java/com/drizzlepal/domains/message/domain/Message.java:8-20`**
    - 严重级：minor
    - 依据：注释/Javadoc 审查（字段级应使用中文行注释）；实际字段缺少中文行注释。
    - 建议修法：为各字段补充中文行注释。

15. **`backend/domains/message/domain/src/main/java/com/drizzlepal/domains/message/domain/Comment.java:8-22`**
    - 严重级：minor
    - 依据：同 #14。
    - 建议修法：同 #14。

（同类 minor 尚适用于 `CommentDO.java`、`MessageDO.java` 的字段，此处不再逐条列出，统一建议补齐。）

---

## 总结论

**结论：gap**

存在 2 条 blocker（领域异常不继承 `DomainException`，违反红线#6），以及 6 条 major（写操作绕过审计钩子违反红线#1；Assembler 不符合 final/私有构造/静态方法违反红线#9；Assembler 位于 application 层；应用服务未继承 `AbstractApplicationService` 并加 `@Service`；bootstrap 模块无源码）。按评审规则，**blocker 存在即 gap**，本次评审不通过，**不得执行 `git add`/`git commit`**。

请 backend-dev 逐条修复上述异议，修复完成后重新提交评审（re-review#1）。复查结论将单独成段，不覆盖本报告。

---

**评审范围文件未作任何内容编辑**（被审文件零内容编辑），报告已落盘 `docs/reviews/2026-10-22-message-comment-backend-spec-review.md`。
