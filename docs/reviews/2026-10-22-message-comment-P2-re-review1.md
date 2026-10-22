# P2 代码审查+代码规范审查复查报告（re-review#1）— 消息/评论功能（domains/message）

| 项 | 内容 |
|---|---|
| 评审对象 | 后端 `backend/domains/message/`（15 文件修复 + 6 测试）；前端 `frontend/`（7 文件修复 + 4 测试） |
| 评审类型 | P2 re-review#1（复查首份报告异议是否全部落实） |
| 评审日期 | 2026-10-22 |
| 评审者 | 代码评审工程师（审计员，只读） |
| 依据 | 首份 P2 报告 `docs/reviews/2026-10-22-message-comment-P2.md`（gap，blocker B-01 + 6 major + 6 minor）；契约 `docs/contracts/message-comment-api.md` |
| 质量检查工具 | **未能执行**：shell 通道被权限层拦截（`ls`/`find`/`mvn`/`pnpm` 均被拒），`mvn checkstyle:check` / `pnpm --filter web lint` 无法运行。以下结论以**人工审查代替**，与首份报告口径一致。 |
| 被审文件 | 零内容编辑；本报告仅落盘 `docs/reviews/`，不改动任何被审代码文件 |

---

## 1. 复查范围锚点

首份报告评审范围：

- 后端 5 层 + 测试：`api/application/domain/infrastructure/bootstrap`，6 个测试类（`MessageTest`、`CommentTest`、`MessageServiceImplTest`、`MessageControllerTest`、`MessageRepositoryImplTest`、`CommentRepositoryImplTest`）
- 前端：`message-api.ts`、`message-list.tsx`、`messages/page.tsx`，新增 `comment-list.tsx`、`comment-thread.tsx`（`@workspace/ui`）及 4 个测试文件

本次复查对工作树当前状态（`git status`：`backend/domains/message/` 整目录新增、`GlobalExceptionHandler.java` 已改动、前端新增文件 untracked）逐条核对首份报告的 B-01、M-02～M-06，并确认契约 M-01 及前端测试级联情况。

---

## 2. 逐条核对结果

| 异议 | 首份报告位置 | 复查结果 | 依据 |
|---|---|---|---|
| **B-01** 移除两条错误的部分唯一索引 | `message-schema.xml:105-106` | **pass** | `message-schema.xml` 现仅保留普通 `createIndex`（line 44-49、`idx_messages_receiver_id` 等），两条 `CREATE UNIQUE INDEX ... WHERE deleted = false` 已全部移除；无唯一索引导致“同一 receiver_id 只能一条未读消息/同一 target_id 只能一条顶层评论”的功能不可用问题。 |
| **M-02** 资源不存在映射 404 | `NotFoundException` 链、`GlobalExceptionHandler` | **pass** | `backend/domains/common/domain/.../exception/NotFoundException.java` 为 `extends RuntimeException`；`MessageNotFoundException.java:6`、`CommentNotFoundException.java:6` 均 `extends NotFoundException`（不再继承 `DomainException`）；`GlobalExceptionHandler.java:42-46` `@ExceptionHandler(NotFoundException.class)` 返回 `HttpStatus.NOT_FOUND`。域层测试 `MessageTest.java:20-26`、`CommentTest.java:20-26` 断言 `instanceof NotFoundException && instanceof RuntimeException && !(instanceof DomainException)`，避免被映射为 400。 |
| **M-03** listComments 分页语义 | `MessageServiceImpl.java:114-121,188-207` | **pass** | 现先 `findTopLevelByTarget(..., parentId IS NULL, offset, size)` 分页查顶层（line 117-118），`countTopLevelByTarget` 作 total（line 119），再批量 `findChildrenByParentId` 组装子回复树（line 121-128），`total` 与 `records` 一致。测试 `testListCommentsWithChildren`（line 261-289，records=1,total=1,children=1）和 `testListCommentsTotalIsTopLevelCount`（line 291-317，1 顶层+3 子回复时 total=1 而非 4）均已补充并验证。 |
| **M-04** Controller 参数校验 | `MessageController.java`、`CommentCreateRequest.java` | **pass** | 类已标 `@Validated`（line 39）；`page` `@Min(1)`、`size` `@Min(1)@Max(100)`（line 77-78、141-142）；`messageId`/`targetType`/`targetId`/`commentId` 均 `@NotBlank`（line 98、139-140、176）；`CommentCreateRequest` `targetType`/`targetId`/`content` 均 `@NotBlank`（line 9-18），保留 `@Valid @RequestBody`（line 159）。`MessageControllerTest.testCommentCreateRequestValidation`（line 180-188）验证 3 个必填字段为空时产生 3 个 `ConstraintViolation`。 |
| **M-05** 前端 ID `number → string` | `message-api.ts`、`message-list.tsx`、`comment-thread.tsx`、`__tests__` | **gap** | DTO 定义已改 `string`（`message-api.ts` line 21-28/38-49/52-57、`comment-thread.tsx` line 14-27），但残留 `number`：`message-api.ts:100` `markAllMessagesRead(messageIds?: number[])`；`comment-thread.tsx:61-62` `onDeleteComment`/`onLikeToggle` 参数仍 `(commentId: number)`；3 个测试文件大量数字 ID（见第 3 节异议清单）。级联未彻底。 |
| **M-06** 评论前端客户端组件 | `comment-list.tsx`、`comment-list.test.tsx` | **pass** | `comment-list.tsx` 已新增（`"use client"`，调用 `fetchComments`/`createComment`/`deleteComment`，`targetType`/`targetId` 为 `string`）；`comment-list.test.tsx` 已新增，测试用 ID 均为 string（`"c1"`/`"t1"`/`"u1"`）。 |
| **M-01** 契约 ID 类型同步 | `docs/contracts/message-comment-api.md` | **gap** | 契约文档**存在**，但第 2 节全部 ID 字段仍为 `Long`：`MessageDTO.id/receiverId/senderId/relatedId`（line 29/30/31/35）、`CommentDTO.id/targetId/authorId/parentId`（line 62/70/72/73/75）、`CommentCreateCmd.targetId`（line 121-122）、`CommentPageQuery.targetId`（line 143），JSON 示例亦为数字（line 42-49、86-111）。与后端实际全链路 `String`（UUID、`varchar(64)`）不一致，未按 M-01 建议改为 `String` 并重新走 P1。契约文档本体只读于评审工程师，需 backend-dev 修改后重走 P1。 |
| m-07 `serverFetch` `/api/message/` 前缀 | `lib/server/fetch.ts:29-47` | **pass** | 现 `resolveBackendUrl` line 30 `if (path.startsWith("/api/")) return ${BACKEND_BASE}${path};`，`/api/message/messages` 等已被 `/api/` 分支覆盖，不再依赖网关自行路由。 |
| m-08 listComments 不过滤 status | `CommentRepositoryImpl.java:65-74` | 未处理（minor，首份报告“按需修复”） | `findByTarget`/`countByTarget` 仍仅过滤 `deleted=false`，未加 `status = 'NORMAL'`。 |
| m-09 markAllRead N+1 权限校验 | `MessageServiceImpl.java:96-102` | 未处理（minor，按需） | 仍先循环 `findById` 逐条校验再批量更新。 |
| m-10 markRead 先查再改 | `MessageServiceImpl.java:77-89` | 未处理（minor，按需） | 仍 `findById` + `markReadById` 两次查询。 |
| m-11 前端 tab 过滤丢失 | `message-list.tsx:104-110` | 未处理（minor，按需） | `tab` 仍仅为本地状态，未写入 URL 查询串。 |
| m-12 前端测试文件 | `frontend/apps/web/src/__tests__/` | **pass** | 现已存在 4 个测试文件：`comment-list.test.tsx`、`comment-thread.test.tsx`、`message-api.test.ts`、`message-list.test.tsx`（vitest 发现路径 `src/**/*.{test,spec}.*` 符合）。 |

---

## 3. 异议清单（gap，未落实，须派回 dev 修复）

### G-1（源自 M-01，major）：契约文档 ID 字段类型仍为 Long，未同步并未重走 P1

- `docs/contracts/message-comment-api.md:29/30/31/35/62/70/72/73/75/121/122/143`：`id/receiverId/senderId/relatedId/targetId/authorId/parentId` 均声明为 `Long`，JSON 示例亦为数字（`:42-49`、`:86-111`）
- 后端实际：`MessageDO`/`CommentDO` `id` 为 `String`（schema `varchar(64)`，`message-schema.xml:11/56`），`MessageDTO`/`CommentDTO` 为 `String`，Controller 路径变量与 `CommentCreateRequest` 均为 `String`
- 依据：首份 P2 报告 M-01 建议“将契约文档中 ID 类型改为 `String` 并重新走 P1”
- 建议修法：backend-dev 将契约文档第 2 节全部 ID 字段 `Long` → `String`，JSON 示例改为字符串形式（如 `"id": "5001"`、`"targetId": "7001"`），`read-all` 请求示例 `List<Long>` 改为 `List<String>`，随后重新走 P1 契约评审。契约文档本体仅 dev 可编辑，评审工程师不碰。

### G-2（源自 M-05，major）：前端残留 `number` 类型 ID，与后端 `String` 不对齐（级联未彻底）

1. `frontend/apps/web/lib/message-api.ts:100`：`markAllMessagesRead(messageIds?: number[])` → 建议改为 `messageIds?: string[]`
2. `frontend/apps/web/packages/ui/src/components/comment-thread.tsx:61-62`：`onDeleteComment?: (commentId: number)`、`onLikeToggle?: (commentId: number)` → 建议改为 `(commentId: string)`；该类型不匹配还会导致 `comment-list.tsx:103` 传入 `string` 的 `handleDelete` 类型冲突
3. `frontend/apps/web/src/__tests__/comment-thread.test.tsx`：`:57-68`（`id: 9, targetId: 7001, authorId: 2001`）、`:89-101`（`id: 10, ... parentId: 1`）、`:102`（`baseComment({ id: 1 })`）、`:127`（`toHaveBeenCalledWith(1)`）、`:140`（`toHaveBeenCalledWith(1)`）→ 建议全部改为 string 字面量（如 `"9"`/`"7001"`/`"2001"`/`"1"`）
4. `frontend/apps/web/src/__tests__/message-api.test.ts`：`:22-29`（`id: 1001, receiverId: 2001, senderId: 2002, relatedId: 3001`）、`:40-49`（`id: 5001, targetId: 7001, authorId: 2003, parentId: null`）、`:130`（`markAllMessagesRead([1001, 1002])`）、`:161-172`（`id: 5002, targetId: 7001, authorId: 2001, parentId: 5001`）→ 建议改为 string
5. `frontend/apps/web/src/__tests__/message-list.test.tsx`：`:13-18`（`id: number; relatedId: number | null`）、`:19-28`（`id: 1, receiverId: 1, senderId: 2`）、`:71`（`toHaveBeenCalledWith(1)`）→ 建议改为 string（`markMessageRead(messageId: string)` 应传 `"1"`）

---

## 4. 代码规范审查（人工替代，工具未执行）

shell 质量检查通道被权限层拦截，`mise exec -- mvn -s backend/settings/settings.xml -f backend/pom.xml checkstyle:check` 与 `mise exec -- pnpm --filter web lint` 均无法运行（`ls`/`find` 亦被拒）。以下以人工审查替代，结论不以工具输出为准：

- 后端：抽查已修复文件，行长未超过 120 字符，4 空格缩进，无制表符，`LambdaQueryWrapper` 均使用方法引用（`CommentDO::getTargetType` 等），DO 继承 `BaseAuditDO` 并实现 `beforeCreate/beforeUpdate/deleteById` 审计钩子（`CommentRepositoryImpl.java:133-145`），未发现 mapper.xml 直接 SQL 绕过仓储钩子。
- 前端：`"use client"`/`"use server"` 标记正确，Tailwind 使用 `rem`/spacing 工具类，使用 `cn()` 合并类名，`message-api.ts` 仅导出 server action 与 `export type`，符合前端 AGENTS.md。

**复查时仍须补运行 `mvn -Pchecks clean compile` 与 `pnpm --filter web lint` 并将实证附在 re-review#2 报告中。**

---

## 5. 总结论

**`gap`** —— 存在 2 条未落实的 major 异议（G-1 契约 ID 类型未同步/未重走 P1、G-2 前端残留 number 类型 ID），不满足 P2 re-review#1 通过条件。

B-01、M-02、M-03、M-04、M-06、m-07 均已落实；m-08/m-09/m-10/m-11 为 minor“按需修复”项，未在本次强制核对列表中，建议 dev 在修复 G-1/G-2 时一并处理。

**不执行 `git add`/`git commit`**，等待 dev 按下述修复后发起 `re-review#2`：

1. backend-dev：修改 `docs/contracts/message-comment-api.md` 将全部 ID 字段改为 `String`（含 JSON 示例），重新走 P1 契约评审。
2. frontend-dev：按 G-2 五条将前端 `number` ID 改为 `string`，覆盖 `message-api.ts`、`comment-thread.tsx` 及 3 个测试文件。
3. 修复后补运行后端 `mvn -Pchecks clean compile` 与前端 `pnpm --filter web lint`，将实证附在 re-review#2 报告中。

> 报告落盘：`docs/reviews/2026-10-22-message-comment-P2-re-review1.md`（本评审员编辑区产出，未改动任何被审代码文件）
