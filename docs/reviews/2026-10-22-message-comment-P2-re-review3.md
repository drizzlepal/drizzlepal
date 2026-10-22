# P2 re-review#3（最终复查）评审报告

- 主题：message/comment 功能 P2 最终复查（G-3 修复确认 + 全量回归）
- 评审日期：2026-10-22
- 评审范围（diff 锚点）：本次 P2 re-review#3 涉及的全部新增/修改文件，见「涉及文件」一节
- 前置：P1 契约评审已 pass（2 次 re-review 后 pass）；P2 首次 gap（B-01 blocker + 6 major + 6 minor）；re-review#1 gap（G-1、G-2）；re-review#2 gap（G-3：message-list.test.tsx:63 number ID 残留）

## 总结论

**pass**。全部之前 gap 项均已落实且未回退，G-3 已修复且全量前端测试文件无 number 类型 ID 残留。即可进入 P3 itest 测试闸门；pass 后对评审范围文件执行 `git add` + `git commit`（不 push）。

---

## 1. G-3 复查（核心复查项）

| 核对点 | 文件:行 | 现状 | 结论 |
|---|---|---|---|
| baseMessage id 类型 | `frontend/apps/web/src/__tests__/message-list.test.tsx:12-13` | 参数声明 `id: string`，默认值 `id: "1"` | pass |
| G-3 残留点 | `frontend/apps/web/src/__tests__/message-list.test.tsx:63` | 已改为 `baseMessage({ id: "1" })`（原 `id: 1`） | pass，已落实 |
| 全量前端测试文件 number ID 残留 | `frontend/apps/web/src/__tests__/` 5 个文件 | 逐文件人工审查，所有 id/receiverId/senderId/targetId/authorId/parentId/relatedId 均为 string 字面量（`"1"`、`"c1"`、`"t1"`、`"5001"` 等），无 number 类型 ID | pass，无残留 |

逐文件确认：
- `message-list.test.tsx`：`baseMessage` 默认 `id: "1"`；所有调用点 `id: "1"`/`id: "2"` 均为字符串（第 52、63、66、82、83、97、98 行）
- `comment-list.test.tsx`：`baseComment.id: "c1"`；`deleteComment("c1")` 字符串实参
- `comment-thread.test.tsx`：`baseComment.id: "1"`；模拟返回 `id: "9"`/`"10"`；`parentId: "1"`；`onDeleteComment`/`onLikeToggle` 字符串实参
- `message-api.test.ts`：全部 DTO id/receiverId/senderId/relatedId/authorId/targetId/parentId 为字符串（`"1001"`/`"2001"`/`"5001"` 等）
- `appearance-modes-migration.test.ts`：不涉及 ID，无影响

## 2. 全量回归（确认不回退）

| 缺陷ID | 核对点 | 文件:行 | 现状 | 结论 |
|---|---|---|---|---|
| B-01 (blocker) | `message-schema.xml` 两条 `CREATE UNIQUE INDEX ... WHERE deleted = false` 已移除 | `backend/domains/message/infrastructure/src/main/resources/db/changelog/message/message-schema.xml` | 仅保留普通 `createIndex`（`idx_messages_receiver_id`、`idx_messages_receiver_id_read_status`、`idx_comments_target_type_target_id`/`parent_id`/`author_id`），无 `WHERE deleted = false` 部分唯一索引 | pass，已移除 |
| M-02 (major) | `NotFoundException` + 404 映射 | `backend/domains/message/domain/src/main/java/com/drizzlepal/domains/message/domain/exception/MessageNotFoundException.java:6`<br>`.../CommentNotFoundException.java:6`<br>`backend/commons/web/src/main/java/com/drizzlepal/commons/web/exception/GlobalExceptionHandler.java:42-46` | `MessageNotFoundException`/`CommentNotFoundException extends NotFoundException`；`GlobalExceptionHandler` `@ExceptionHandler(NotFoundException.class)` 映射 `HttpStatus.NOT_FOUND`（404） | pass |
| M-03 (major) | `listComments` 先分页查顶层、total 为顶层总数 | `backend/domains/message/application/src/main/java/com/drizzlepal/domains/message/application/service/impl/MessageServiceImpl.java:114-139` | `findTopLevelByTarget(...)`（`isNull(parentId)`）分页 + `countTopLevelByTarget(...)` 作 total，再批量查子回复组装树 | pass |
| M-04 (major) | Controller `@Validated`、`@Min`/`@Max`/`@NotBlank` | `backend/domains/message/infrastructure/src/main/java/com/drizzlepal/domains/message/infrastructure/controller/message/MessageController.java:39,77-78,98,139-142,159` | 类注解 `@Validated`；`page` `@Min(1)`、`size` `@Min(1) @Max(100)`；`messageId`/`targetType`/`targetId`/`commentId` `@NotBlank`；`@Valid @RequestBody` | pass |
| G-1 (contract) | 契约全部 ID 为 String | `docs/contracts/message-comment-api.md` | MessageDTO/CommentDTO 所有 id 及关联 ID 均 `String`（P1 re-review#1 已 pass，此处回归确认无变更） | pass |
| G-2 (frontend) | message-api.ts string[]、comment-thread.tsx string、3 个测试文件 string | `frontend/apps/web/lib/message-api.ts:91,100,136`<br>`frontend/packages/ui/src/components/comment-thread.tsx:15,20,32,49,62`<br>`frontend/apps/web/src/__tests__/message-list.test.tsx` 等 | `markAllMessagesRead(messageIds?: string[])`；`CommentDTO.id/targetId/authorId/parentId` 及 `CommentThreadProps.currentUserId/onDeleteComment/onLikeToggle` 为 `string`；4 个测试文件 ID 全为字符串 | pass |

## 3. 质量检查（第 3 点）

shell 质量检查通道（`mise exec -- pnpm lint` / `mvn checkstyle:check`）在此次会话中被权限层持续拦截，不可用。按要求以人工审查替代：

- 已人工逐文件读取并核对：后端 controller/service/repository/exception/schema、前端 API 层/组件/全部 5 个测试文件、契约文档。
- 人工审查未发现新的规范或正确性问题；命名、模块边界、错误处理、参数校验与既有规范一致。
- 说明：因检查通道不可用，本条结论基于人工审查，未产出机器 lint/checkstyle 报告锚行；后续建议在 CI（frontend-ci / backend-sonar）中补跑全量 lint 与 checkstyle。

## 4. 涉及文件（评审范围，pass 认可）

后端：
- `backend/domains/message/`（整个新模块：api/application/domain/infrastructure，含 pom、schema、controller、service、repository、domain、exception）
- `backend/domains/common/domain/src/main/java/com/drizzlepal/domains/common/domain/exception/NotFoundException.java`
- `backend/commons/web/src/main/java/com/drizzlepal/commons/web/exception/GlobalExceptionHandler.java`

契约：
- `docs/contracts/message-comment-api.md`

前端：
- `frontend/apps/web/lib/message-api.ts`
- `frontend/apps/web/components/message-list.tsx`
- `frontend/apps/web/components/comment-list.tsx`
- `frontend/packages/ui/src/components/comment-thread.tsx`
- `frontend/apps/web/src/__tests__/message-list.test.tsx`
- `frontend/apps/web/src/__tests__/comment-list.test.tsx`
- `frontend/apps/web/src/__tests__/comment-thread.test.tsx`
- `frontend/apps/web/src/__tests__/message-api.test.ts`

报告：
- `docs/reviews/2026-10-22-message-comment-P2-re-review3.md`（本文）

## 5. 提交记录（P2 pass 后执行）

- `git add`：显式路径，仅上述评审范围内文件；**未使用 `git add -A`/`.`**
- `git commit`：中文 conventional，正文首行引用本报告路径
- 不 push（push 归主会话）；commit hash 交由 orchestrator 汇总

---

复查结论：`pass`
