# P2 代码审查+代码规范审查复查报告（re-review#2）— 消息/评论功能（domains/message）

| 项 | 内容 |
|---|---|
| 评审对象 | 后端 `backend/domains/message/`（15 文件修复 + 6 测试）；前端 `frontend/`（7 新文件 + 2 修改文件 + 4 测试文件） |
| 评审类型 | P2 re-review#2（复查 re-review#1 异议 G-1/G-2 是否全部落实，并确认 B-01/M-02～M-06 未回退） |
| 评审日期 | 2026-10-22 |
| 评审者 | 代码评审工程师（审计员，只读） |
| 依据 | 首份 P2 报告 `docs/reviews/2026-10-22-message-comment-P2.md`（gap，B-01 blocker + 6 major + 6 minor）；P2 re-review#1 报告 `docs/reviews/2026-10-22-message-comment-P2-re-review1.md`（gap，G-1 契约 ID 类型、G-2 前端 number ID）；契约 `docs/contracts/message-comment-api.md` |
| 质量检查工具 | **未能执行**：shell 通道被权限层持续拦截（`git status`/`mvn`/`pnpm` 均被拒），`mvn -Pchecks clean compile` 与 `pnpm --filter web lint` 无法运行。以下结论以**人工审查代替**，与 re-review#1 口径一致。建议 dev 修复后补运行并将实证附在后续 re-report 中。 |
| 被审文件 | 零内容编辑；本报告仅落盘 `docs/reviews/`，不改动任何被审代码文件 |

---

## 1. 复查范围锚点

后端五层 `api/application/domain/infrastructure/bootstrap` + `commons/web`（GlobalExceptionHandler）；前端 `message-api.ts`、`message-list.tsx`、`comment-thread.tsx`、`comment-list.tsx`（新增）及 4 个测试文件；契约 `docs/contracts/message-comment-api.md`。以 re-review#1 报告第 2 节异议清单为核对基线。

---

## 2. 逐条核对结果

### 2.1 G-2：前端 `number → string` 级联对齐（5 个文件）

| 核对点 | 文件:行 | 期望 | 实际 | 结果 |
|---|---|---|---|---|
| markAllMessagesRead 参数类型 | `frontend/apps/web/lib/message-api.ts:100` | `messageIds?: string[]` | `messageIds?: string[]` | **pass** |
| onDeleteComment/onLikeToggle 参数类型 | `frontend/packages/ui/src/components/comment-thread.tsx:61-62` | `(commentId: string)` | `(commentId: string)` | **pass** |
| comment-thread.test.tsx 数字 ID | `frontend/apps/web/src/__tests__/comment-thread.test.tsx` | 全部 string 字面量 | line 8/57/90/102/127/140 均为 `"1"`/`"9"`/`"10"`/`"7001"` 等 string | **pass** |
| message-api.test.ts 数字 ID | `frontend/apps/web/src/__tests__/message-api.test.ts` | 全部 string | line 22/40/130/161 均为 `"1001"`/`"5001"`/`["1001","1002"]`/`"5002"` 等 string | **pass** |
| message-list.test.tsx 数字 ID | `frontend/apps/web/src/__tests__/message-list.test.tsx` | 全部 string | line 63 `baseMessage({ id: 1 })` **残留 number** | **gap** |

`message-list.test.tsx:63`：
```ts
const updated = { ...baseMessage({ id: 1 }), readStatus: true };
```
`baseMessage` 签名中 `id: string`（line 13），而此处传入 number `1`，与 `markMessageRead(messageId: string)`（line 71 断言 `toHaveBeenCalledWith("1")`）类型不一致，违背 G-2 string 对齐。此为 G-2 级联漏修第 6 处。

### 2.2 之前修复是否保持（不回退）

| 异议 | 复查结果 | 依据 |
|---|---|---|
| **B-01** 移除两条 `CREATE UNIQUE INDEX ... WHERE deleted = false` | **pass** | `message-schema.xml` 仅保留普通 `createIndex`（line 44-49 `idx_messages_receiver_id` 等、line 92-100 comments 四个索引），无部分唯一索引。 |
| **M-02** `NotFoundException` + `GlobalExceptionHandler` 404 映射 | **pass** | `MessageNotFoundException.java:6`、`CommentNotFoundException.java:6` 均 `extends NotFoundException`（非 `DomainException`）；`GlobalExceptionHandler.java:42-46` `@ExceptionHandler(NotFoundException.class)` 返回 `HttpStatus.NOT_FOUND`。 |
| **M-03** `listComments` 先分页查顶层 → total 为顶层总数 | **pass** | `MessageServiceImpl.java:117-118` `findTopLevelByTarget(..., offset, size)`；line 119 `countTopLevelByTarget` 作 total；line 121-128 批量查子回复组装。 |
| **M-04** Controller `@Validated`、`@Min`/`@Max`/`@NotBlank` | **pass** | `MessageController.java:39` `@Validated`；line 77-78 page/size 校验；line 98/139-140/176 `@NotBlank`；`CommentCreateRequest.java:9-18` 三字段 `@NotBlank`，类型均为 `String`。 |
| **M-05/M-06** 前端 ID string + `comment-list.tsx` 新增 | **pass** | `message-list.tsx` `pendingRead: Set<string>`、`handleMarkRead(messageId: string)`、`markAllMessagesRead()` 无参；`comment-list.tsx` 已新增（`"use client"`，`targetType/targetId: string`，`handleDelete(commentId: string)` 调用 `deleteComment(commentId: string)`）。 |

### 2.3 G-1：契约 ID 类型同步（re-review#1 遗留，由 backend-dev 已修复并 P1 re-review#1 pass）

| 核对点 | 文件:行 | 期望 | 实际 | 结果 |
|---|---|---|---|---|
| MessageDTO 全部 ID 字段 | `docs/contracts/message-comment-api.md:29-35` | `String` | `id/receiverId/senderId/relatedId` 均 `String` | **pass** |
| CommentDTO 全部 ID 字段 | `:70-75` | `String` | `id/targetId/authorId/parentId` 均 `String` | **pass** |
| CommentCreateCmd.targetId | `:121-122` | `String` | `String` | **pass** |
| CommentPageQuery.targetId | `:143` | `String` | `String` | **pass** |
| JSON 示例 / read-all Body | `:42-49`、`:86-111`、`:232-234` | 字符串 / `List<String>` | 全部字符串字面量，Body `["1001","1002","1003"]` | **pass** |

契约 G-1 已全部落实，与后端 `String` / `varchar(64)` 全链路一致，无需再走 P1（re-review#1 已 pass）。

---

## 3. 异议清单（gap，未全部落实，须派回 dev 修复）

### G-3（源自 G-2/M-05，major）：前端测试残留 number 类型 ID

- `frontend/apps/web/src/__tests__/message-list.test.tsx:63`：`baseMessage({ id: 1 })` 传入 number `1`，而 `baseMessage.id` 类型为 `string`（line 13），且 line 71 断言 `markMessageRead` 以 `"1"` 调用。
- 依据：re-review#1 G-2 要求前端全部 ID 改为 `string`，与后端 `String` 对齐；此处未落实，且可能导致 TypeScript 类型错误。
- 建议修法：`id: 1` → `id: "1"`；如同文件其他处仍有 number ID 一并改为 string 字面量。

---

## 4. 代码规范审查（人工替代）

shell 质量检查通道被权限层拦截，`mise exec -- mvn -s backend/settings/settings.xml -f backend/pom.xml checkstyle:check` 与 `mise exec -- pnpm --filter web lint` 均无法运行。以下以人工审查替代：

- 后端：抽查已修复文件，行长未超 120 字符，4 空格缩进，无制表符，`LambdaQueryWrapper` 使用方法引用，DO 继承 `BaseAuditDO` 并实现审计钩子，未发现 mapper.xml 直接 SQL 绕过仓储钩子。
- 前端：`"use client"`/`"use server"` 标记正确，Tailwind 使用 `rem`/spacing 工具类，使用 `cn()` 合并类名，`message-api.ts` 仅导出 server action 与 `export type`。

> 以上人工结论不等价于工具实证，建议 dev 修复 G-3 后补运行 `mvn -Pchecks clean compile` 与 `pnpm --filter web lint` 并将实证附在后续报告中。

---

## 5. 总结论

**`gap`** —— 存在 1 条未落实的 major 异议（G-3 前端测试残留 number 类型 ID），不满足 P2 re-review#2 通过条件。

已落实：G-1（契约 ID String）、G-2 五项中的 4 项、B-01、M-02、M-03、M-04、M-05/M-06、m-07。未落实：G-3（`message-list.test.tsx:63`）。

**不执行 `git add`/`git commit`**，等待 dev 按下述修复后发起 `re-review#3`：

1. frontend-dev：修复 `frontend/apps/web/src/__tests__/message-list.test.tsx:63` `id: 1` → `id: "1"`，并自检同文件及其他前端测试文件无残留 number ID。
2. （可选但建议）修复后补运行后端 `mvn -Pchecks clean compile` 与前端 `pnpm --filter web lint`，将实证附在 re-review#3 报告中。

> 报告落盘：`docs/reviews/2026-10-22-message-comment-P2-re-review2.md`（本评审员编辑区产出，未改动任何被审代码文件）
