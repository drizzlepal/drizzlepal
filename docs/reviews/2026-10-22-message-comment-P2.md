# P2 代码审查+代码规范审查报告 — 消息/评论功能（domains/message）

| 项           | 内容                                                                                                                                                                             |
| ------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 评审对象     | 后端 `backend/domains/message/`（api/application/domain/infrastructure/bootstrap 五层 + 6 测试文件）；前端 `frontend/`（message-api.ts、message-list.tsx、messages/page.tsx 等） |
| 评审类型     | P2 代码审查 + 代码规范审查（实现后、测试审查前闸门）                                                                                                                             |
| 评审日期     | 2026-10-22                                                                                                                                                                       |
| 评审者       | 代码评审工程师（审计员，只读）                                                                                                                                                   |
| 依据         | P1 契约报告 `docs/reviews/2026-10-22-message-comment-contract-P1-re-review1.md`（pass）；契约 `docs/contracts/message-comment-api.md`；后端 AGENTS.md；前端 AGENTS.md            |
| 质量检查工具 | **未能执行**：shell 通道被权限层拦截，`mvn checkstyle:check` / `pnpm lint` 无法运行。以下结论以**人工审查代替**。                                                                |
| 被审文件     | 零内容编辑；本报告仅落盘 `docs/reviews/`，不改动任何被审代码文件                                                                                                                 |

---

## 1. 评审范围锚点

后端（按目录逐文件已读，共 5 层 + 测试）：

- `backend/domains/message/api/src/main/java/com/drizzlepal/domains/message/api/service/MessageApiService.java`
- `backend/domains/message/api/pom.xml`
- `backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/service/MessageService.java`
- `backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/service/impl/MessageServiceImpl.java`
- `backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/command/MessagePageQuery.java`
- `backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/command/CommentPageQuery.java`
- `backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/command/CommentCreateCmd.java`
- `backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/command/MessageReadAllCmd.java`
- `backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/result/MessageDTO.java`
- `backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/result/CommentDTO.java`
- `backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/result/ReadAllResult.java`
- `backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/assembler/MessageAssembler.java`
- `backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/assembler/CommentAssembler.java`
- `backend/domains/message/application/pom.xml`
- `backend/domains/message/domain/src/main/java/com/drizzlepal/domains/message/domain/Message.java`
- `backend/domains/message/domain/src/main/java/com/drizzlepal/domains/message/domain/Comment.java`
- `backend/domains/message/domain/src/main/java/com/drizzlepal/domains/message/domain/exception/MessageNotFoundException.java`
- `backend/domains/message/domain/src/main/java/com/drizzlepal/domains/message/domain/exception/CommentNotFoundException.java`
- `backend/domains/message/domain/src/main/java/com/drizzlepal/domains/message/domain/exception/InvalidNestedReplyException.java`
- `backend/domains/message/domain/src/main/java/com/drizzlepal/domains/message/domain/port/MessageRepository.java`
- `backend/domains/message/domain/src/main/java/com/drizzlepal/domains/message/domain/port/CommentRepository.java`
- `backend/domains/message/domain/pom.xml`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/controller/message/MessageController.java`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/controller/message/dto/CommentCreateRequest.java`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/dataobject/MessageDO.java`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/dataobject/CommentDO.java`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/assembler/MessageDOAssembler.java`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/assembler/CommentDOAssembler.java`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/mapper/MessageMapper.java`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/mapper/CommentMapper.java`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/mapper/xml/MessageMapper.xml`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/mapper/xml/CommentMapper.xml`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/repository/MessageRepositoryImpl.java`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/repository/CommentRepositoryImpl.java`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/config/MybatisPlusConfig.java`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/config/MessageApplicationConfig.java`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/api/MessageApiServiceFacade.java`
- `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/bootstrap/MessageApplication.java`
- `backend/domains/message/infrastructure/src/main/resources/application.yml`
- `backend/domains/message/infrastructure/src/main/resources/db/changelog/message/db.changelog-master.xml`
- `backend/domains/message/infrastructure/src/main/resources/db/changelog/message/message-schema.xml`
- `backend/domains/message/infrastructure/pom.xml`
- `backend/domains/message/bootstrap/pom.xml`
- 测试 6 个：`MessageTest.java`、`CommentTest.java`、`MessageServiceImplTest.java`、`MessageControllerTest.java`、`MessageRepositoryImplTest.java`、`CommentRepositoryImplTest.java`

前端（实际存在的新增文件）：

- `frontend/apps/web/lib/message-api.ts`（新）
- `frontend/apps/web/components/message-list.tsx`（新）
- `frontend/apps/web/app/(dashboard)/messages/page.tsx`（新）

> 注：评审范围描述前端为 7 新+2 改，实核仅发现上述 3 个新文件，且**未发现评论功能的前端客户端组件（comment-list/comment-form 等）**及前端测试文件，详见下文意见。

---

## 2. 代码审查结论（分块）

| 模块                             | 结论                       | 简述                                                                                                                                                                                                                                                                                                                        |
| -------------------------------- | -------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 后端领域层（domain）             | pass                       | `Comment`/`Message` 继承 `AbstractAuditableAggregate`；`InvalidNestedReplyException` 及 2 层嵌套判断正常；3 个异常均继承 `DomainException`                                                                                                                                                                                  |
| 后端应用层（application）        | gap                        | 分页入参 `page` 从 1 开始正确；但 `listComments` 对扁平列表手工 LIMIT/OFFSET 再建树，导致 `total` 与返回 `records` 不匹配（见 M-03）；ID 类型与契约不符（M-01）                                                                                                                                                             |
| 后端基础设施层（infrastructure） | gap                        | DO 继承 `BaseAuditDO`，`beforeCreate/beforeUpdate/deleteById` 审计字段填充正确；软删除查询均加 `deleted=false`；Controller 路径前缀 `/api/message` 正确；**Liquibase 两处错误唯一索引导致功能不可用（B-01，blocker）**；Controller 缺少参数校验（M-04）；不存在资源抛 `DomainException` 映射 400 而非契约要求的 404（M-02） |
| 前端 API/组件/页面               | gap                        | `"use client"`、`"use server"`、`cn()`、Tailwind rem 单位、分页 page 从 1 开始均符合；但 DTO 字段类型为 `number` 而后端实际为 `String`（M-05）；**评论功能前端客户端组件缺失（M-06）**；`serverFetch` 未处理 `/api/message/` 路由前缀（m-07）                                                                               |
| 测试代码                         | pass（后端）/ 缺失（前端） | 后端 6 个测试均有断言 + TestIo 埋点，使用 Mockito，可测试性良好；前端未发现测试文件（vitest 仅扫描 `src/**`，而 `apps/web` 无 `src` 目录）                                                                                                                                                                                  |

---

## 3. 意见清单

每条格式：`文件:行 | 严重级 | 问题与建议修法`

### B-01（blocker）：Liquibase 错误的部分唯一索引，导致核心功能不可用

`backend/domains/message/infrastructure/src/main/resources/db/changelog/message/message-schema.xml:105-106`

- `:105` `CREATE UNIQUE INDEX uk_messages_receiver_id ON messages (receiver_id) WHERE deleted = false;` —— 同一 `receiver_id` 只能保留一条未删除消息，用户无法接收多条站内消息。
- `:106` `CREATE UNIQUE INDEX uk_comments_target_id_parent_id ON comments (target_id, parent_id) WHERE deleted = false AND parent_id IS NULL;` —— 同一 `target_id` 只能保留一条顶层评论，用户无法对同一目标发表多条评论。
- 这两个索引显然是沿用 auth/tag 名称唯一性模板误植到 message/comment 表，必须删除或改为普通非唯一索引。
- **建议修法**：删除 `:105`、`:106` 两条 `CREATE UNIQUE INDEX` SQL；若需索引，改为普通 `createIndex`（非 unique）或删除。此处 blocker 存在，总结论为 `gap`，派回 dev 修复。

### M-01（major）：ID 字段类型与契约不符（后端）

契约 `docs/contracts/message-comment-api.md` 第 2 节规定 `id/receiverId/senderId/relatedId/targetId/authorId/parentId` 均为 `Long`，但后端实际：

- `.../domain/Message.java`、`Comment.java`：`id` 为 `String`
- `.../infrastructure/persistence/dataobject/MessageDO.java:10`、`CommentDO.java:10`：继承 `BaseAuditDO`，`id` 为 `String`（schema `varchar(64)`）
- `.../application/result/MessageDTO.java:9`、`CommentDTO.java:9`：`id` 为 `String`
- `.../application/command/CommentCreateCmd.java:10`：`targetId` 为 `String`
- `.../application/command/MessagePageQuery.java:14`：`relatedId` 为 `String`

Liquibase schema 也是 `varchar(64)`，后端全链路使用 `String`（UUID）。契约写 `Long` 与实现不一致。

- **建议修法**：鉴于 schema 已为 `varchar(64)` 且采用 UUID，建议将契约文档中 ID 类型改为 `String` 并重新走 P1；或若必须保持契约 `Long`，则需将 DO/DTO/Controller 路径变量及 schema 全部改为 `Long`（改动面更大）。优先推荐前者（改契约回 String）。

### M-02（major）：资源不存在应返回 404，实际异常映射为 400

契约 `docs/contracts/message-comment-api.md` 第 3.2/3.5/3.6 节规定：消息/评论不存在或已删除返回 **404**。但：

- `.../domain/exception/MessageNotFoundException.java:6` 继承 `DomainException`
- `.../domain/exception/CommentNotFoundException.java:6` 继承 `DomainException`
- 后端 `GlobalExceptionHandler` 将 `DomainException`/`ApplicationException` 映射为 **400**（AGENTS.md「分层异常」章节已定案），无 404 映射。

导致「不存在」场景实际返回 400，与契约 404 不符。

- **建议修法**：二选一（并同步更新契约或异常映射，重新过 P1）：
  1. 新增 `EntityNotFoundException` 继承 `ApplicationException`，并在 `GlobalExceptionHandler` 中映射为 404；`MessageNotFoundException`/`CommentNotFoundException` 改继承它。
  2. 或将契约中「404：不存在」改为「400：不存在」，重新走 P1。

### M-03（major）：listComments 分页语义错误，total 与 records 不匹配

`backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/service/impl/MessageServiceImpl.java:114-121,188-207`

- `listComments`（`:114-121`）调用 `commentRepository.findByTarget(...)` 对**扁平列表（顶层评论 + 一级回复混合）** 手工 `LIMIT/OFFSET` 分页，再经 `buildCommentTree`（`:188-207`）只返回**顶层评论**作为 `records`。
- 后果：(1) 返回记录数可能少于请求 `size`（回复被过滤掉不计入页大小）；(2) `total`（`countByTarget`，`:118`）是所有评论总数，与仅含顶层的 `records` 不匹配，前端分页控件会显示错误总数/页数。
- **建议修法**：改为「先分页查询顶层评论（`parentId IS NULL`），再批量查询这些顶层评论的子评论并组树」；`total` 改为顶层评论总数；或契约明确返回扁平列表由前端自行建树。

### M-04（major）：Controller 缺少请求参数校验，非法参数不返回 400

`backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/controller/message/MessageController.java:70-82,154`
`backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/controller/message/dto/CommentCreateRequest.java:6-61`

契约要求 400：分页参数非法 / targetType/targetId/content 非法。但：

- `MessageController.listMessages`（`:70-82`）`page/size` 无 `@Min`/`@Max`，`page=0`、`size=-1` 等非法值会直接透传至 `LambdaQueryWrapper.last("LIMIT ... OFFSET ...")`，可能产生 SQL 错误或异常分页。
- `CommentCreateRequest`（`:6-61`）无任何 JSR 验证注解（`@NotBlank`/`@Size` 等），空 `targetType`/`targetId`/`content` 会被接受，不会触发 `MethodArgumentNotValidException`→400。
- `MessageController` 类未标注 `@Validated`。
- **建议修法**：在 `MessageController` 加 `@Validated`；`page` 加 `@Min(1)`、`size` 加 `@Min(1)`/`@Max(100)`；`CommentCreateRequest` 字段加 `@NotBlank`/`@Size`；保留 `@Valid @RequestBody`。

### M-05（major）：前端 DTO 字段类型与后端实际不符

`frontend/apps/web/lib/message-api.ts:21-28,38-49,52-57`

前端 DTO 定义 ID 相关字段为 `number`，但后端实际返回 `String`（UUID）：

- `MessageDTO.id/receiverId/senderId/relatedId`（`:21-27`）：前端 `number`，后端 `String`
- `CommentDTO.id/targetId/authorId/parentId`（`:38-44`）：前端 `number`，后端 `String`
- `CommentCreateCmd.targetId`（`:53-55`）：前端 `number`，后端 `String`

TypeScript 类型擦除下运行时不直接报错，但语义错误，且前端将 `number` 发送给后端（如 `createComment` 的 `targetId`），与后端 `String` 字段不一致。

- **建议修法**：将 `message-api.ts` 中上述字段改为 `string`（`parentId?: string | null`、`relatedId?: string | null` 等），与后端 `String` ID 对齐；若后续将后端 ID 改为 `Long`，再同步改回 `number`。

### M-06（major）：评论功能前端客户端组件缺失，API 无前端入口

`frontend/apps/web/`（message 功能目录）

评审范围包含「评论」功能，后端已实现 `GET/POST/DELETE /api/message/comments` 及完整契约，但前端仅实现了消息列表（`message-list.tsx`、`messages/page.tsx`），**未发现评论列表、评论表单、回复输入等客户端组件**，也未在任何页面挂载评论功能。前端 `message-api.ts` 中 `fetchComments`/`createComment`/`deleteComment` 均无调用方。

- **建议修法**：补全评论客户端组件（如 `comment-list.tsx`、`comment-form.tsx`），按前端 AGENTS.md 客户端组件规范（`"use client"` + `cn()` + rem 单位）编写，并在内容详情页或独立评论页面挂载；发表/删除后调用 `router.refresh()` 或重新拉取第 1 页。

### m-07（minor）：serverFetch 未处理 `/api/message/` 路由前缀

`frontend/apps/web/lib/server/fetch.ts:29-47`

`resolveBackendUrl` 处理 `/api/auth/`、`/api/admin/`、`/api/schedules`、`/tag/...`、`/workflow/...`、`/tools/...` 等，但无 `/api/message/` 分支。`message-api.ts` 请求 `/api/message/messages` 等会落入最后的 `return ${BACKEND_BASE}${path}`，依赖网关层自行路由 `/api/message/**` 到 message 域服务。若网关未配置该路由，前端请求将失败。

- **建议修法**：在 `fetch.ts:29-47` 添加 `if (path.startsWith("/api/message/")) return ${BACKEND_BASE}${path};`（或更明确的网关路由），并确认 gateway 已配置 `/api/message/**` 到 `drizzlepal-domains-message`。

### m-08（minor）：listComments 不按评论状态过滤

`backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/persistence/repository/CommentRepositoryImpl.java:65-74`

`findByTarget` 仅过滤 `deleted=false`，未过滤 `status`。契约中评论状态有 `NORMAL/HIDDEN/DELETED`，`HIDDEN` 评论也会返回前端。

- **建议修法**：在 `findByTarget`/`countByTarget` 加 `wrapper.eq(CommentDO::getStatus, "NORMAL")`（或契约约定的可见状态），或在应用层过滤。

### m-09（minor）：markAllRead 存在 N+1 权限校验查询

`backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/service/impl/MessageServiceImpl.java:96-102`

`markAllRead` 传入 `messageIds` 时，先循环 `findById` 逐条校验 `receiverId == userId`（`:96-102`），再批量 `markReadById`。ID 列表较长时会产生 N+1 查询。

- **建议修法**：在仓储层新增 `markReadByIds(List<String> messageIds, String receiverId)` 直接带 `receiverId` 条件批量更新，应用层仅调用一次；或在 `markReadById` 返回 0 时区分「不存在/无权限」并抛相应异常。

### m-10（minor）：markRead 先查再改，两次查询可合并

`backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/service/impl/MessageServiceImpl.java:77-89`

`markRead` 先 `findById` 校验归属，再调用 `markReadById`（内部又按 `id+receiverId+deleted` 查询更新）。可在仓储层提供带归属校验的单次原子更新，减少一次查询。

- **建议修法**：新增 `markReadByIdAndReceiver(messageId, receiverId)` 返回更新行数，行数为 0 时抛 `MessageNotFoundException`（404）或 `AccessDeniedException`（403），应用层不再预先 `findById`。

### m-11（minor）：前端分页切换 tab 后丢失未读/已读过滤

`frontend/apps/web/components/message-list.tsx:104-110,49-60`

`tab`（all/unread/read）仅为本地 React 状态，不写入 URL 查询串。`handlePageChange`（`:104-110`）仅保留 `page`/`size`，切换 tab 后分页会重置为「全部」过滤。

- **建议修法**：将 `tab` 同步到 URL `searchParams`，`handlePageChange`/`handlePageSizeChange` 一并保留当前 tab；页面挂载时从 `searchParams` 恢复 tab。

### m-12（minor）：前端测试文件未发现

`frontend/apps/web/`

vitest 仅发现 `src/**/*.{test,spec}.*`，而 `apps/web` 无 `src` 目录；评审范围称前端有 3 个测试文件，但未在树中定位到。若测试文件存在，建议按 vitest 发现模式放置；若不存在，建议补充评论/消息 API 与组件的单元测试，每条测试方法含断言。

---

## 4. 代码规范审查（人工替代，工具未执行）

shell 通道被权限层拦截，`mise exec -- mvn ... checkstyle:check` 和 `mise exec -- pnpm --filter web lint` **未能执行**。以下以人工审查代替，结论不以工具输出为准：

**后端（checkstyle/pmd/import-control 口径）**：

- 行长：已抽查主要文件，未见超过 120 字符的非 import/注释行；缩进为 4 空格，无制表符；方法上均有大括号；文件头有 `package` 与 javadoc。
- `LambdaQueryWrapper` 均使用方法引用（如 `MessageDO::getReceiverId`），未使用 `s -> s.getXxx()` lambda，符合 Java 17 MyBatis-Plus 序列化规约。
- DO 均继承 `BaseAuditDO`，仅声明业务字段；审计钩子 `beforeCreate/beforeUpdate/deleteById` 在 `MessageRepositoryImpl`、`CommentRepositoryImpl` 中均已实现，操作人取自 `tokenContextProvider.getUserId().orElseGet(()->null)`。
- 未发现直接在 mapper.xml 中写 SQL 绕过仓储钩子的情形（xml 仅含 `resultMap`/`Base_Column_List`）。

**前端（eslint/prettier/Tailwind v4 口径）**：

- `message-list.tsx:1` 有 `"use client"`；`message-api.ts:13` 有 `"use server"`。
- 样式均使用 Tailwind 缩放值或 `rem` arbitrary value（`h-[2.25rem]`, `text-[0.8125rem]`, `px-3` 等），未见 `px` 长度单位；使用 `cn()`（`@workspace/ui/lib/utils`）合并类名。
- `message-api.ts` 为 composition root，仅导出 async server actions 与 `export type` 接口，无常量值导出，符合前端 AGENTS.md「API And Env Gotchas / Domain & API Layer」规范。

人工审查未发现规范性阻断项，但因工具未执行，**复查时仍须补运行 `mvn -Pchecks clean compile` 与 `pnpm --filter web lint` 并附实证**。

---

## 5. 总结论

**`gap`** —— 存在 blocker（B-01）及多条 major（M-01～M-06），不满足 P2 通过条件。

**不执行 `git add`/`git commit`**，等待 dev 按下述修复后发起 `re-review#1`：

1. 删除 `message-schema.xml:105-106` 两条错误的部分唯一索引（blocker，必改）。
2. 统一 ID 字段类型：建议契约改为 `String` 并重新 P1，或后端改为 `Long`（major）。
3. 资源不存在返回 404：新增/调整异常映射或改契约（major）。
4. 修复 `listComments` 分页语义，使 `total` 与 `records` 一致（major）。
5. Controller 补参数校验（`@Validated`、`@Min`/`@Max`、`@NotBlank`）（major）。
6. 前端 DTO 字段改为 `string` 与后端对齐（major）。
7. 补全评论前端客户端组件并挂载（major）。
8. 其余 minor 建议按需修复。

复查时请同时补运行质量检查工具（checkstyle + pnpm lint）并将实证附在 re-review 报告中。

> 报告落盘：`docs/reviews/2026-10-22-message-comment-P2.md`（本评审员编辑区产出，未改动任何被审代码文件）
