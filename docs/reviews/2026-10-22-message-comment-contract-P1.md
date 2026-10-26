# P1 接口契约评审报告 — 消息/评论 API 契约

| 项       | 内容                                                                                                |
| -------- | --------------------------------------------------------------------------------------------------- |
| 评审对象 | `docs/contracts/message-comment-api.md`（工作树中，未提交，`git status` 显示 `?? docs/contracts/`） |
| 评审类型 | P1 接口契约评审（实现前闸门）                                                                       |
| 评审日期 | 2026-10-22                                                                                          |
| 评审者   | 代码评审工程师（审计员，只读）                                                                      |
| 总结论   | **gap** —— 存在 blocker/major 级异议，派回 backend-dev 修订，修完后进入 re-review#1                 |

---

## 1. 交叉核对范围与锚点

- 契约稿：`docs/contracts/message-comment-api.md`（389 行，6 个端点 + 6 个 DTO）
- 后端实际代码（样本，作为既有模式基准）：
  - `backend/domains/common/domain/src/main/java/com.drizzlepal.domains.common.domain.repository.PageResult.java`
  - `backend/domains/common/domain/src/main/java/com/drizzlepal/domains/common/domain/structure/Pageable.java`
  - `backend/domains/common/domain/src/main/java/com/drizzlepal/domains/common/domain/exception/ErrorResponse.java`
  - `backend/commons/web/src/main/java/com/drizzlepal/commons/web/exception/GlobalExceptionHandler.java`
  - `backend/commons/security/src/main/java/com/drizzlepal/commons/security/TokenContextProvider.java`
  - `backend/domains/tag/infrastructure/src/main/java/com/drizzlepal/domains/tag/infrastructure/controller/admin/TagAdminController.java`
  - `backend/domains/tag/infrastructure/src/main/java/com/drizzlepal/domains/tag/infrastructure/controller/admin/dto/TagPageResponse.java`
  - `backend/commons/web/src/main/java/com/drizzlepal/commons/web/spring/WebAutoConfiguration.java`
- 前端实际代码/模式（样本）：
  - `frontend/apps/web/lib/server/fetch.ts`（serverFetch）
  - `frontend/packages/domains/common/src/domain/index.ts`（前端 PageResult）
  - `frontend/packages/domains/tag/src/infrastructure/tag-api.ts`（前端 tag 域分页参数 page/size）
- 既有接口基准：`/api/auth/**`、`/api/admin/tags/**`（命名、返回体、鉴权方式）

---

## 2. 交叉核对要点（简述）

### 2.1 契约 ↔ 后端实际代码

- **端点可支撑性**：6 个端点（GET messages / POST messages/{id}/read / POST messages/read-all / GET comments / POST comments / DELETE comments/{id}）均可用既有模式（Spring MVC Controller + MyBatis-Plus 分页拦截器 + TokenContextProvider + BaseAuditDO + GlobalExceptionHandler）实现，无架构层阻碍。
- **路径前缀**：`/api/message/` 为新顶级前缀，与 `/api/auth/**`、`/api/admin/tags/**` 不冲突，命名风格一致。
- **分页**：契约要求 page 从 1 开始，与后端 `Pageable(Math.max(page,1))`（PageResult.java:10）及 `PageResult.page/size` 一致；但契约参数名/响应字段写 `pageSize`，后端/前端均用 `size`（见 E-03）。
- **错误处理**：契约复用 `ErrorResponse` + `GlobalExceptionHandler` 一致；但契约要求全部端点未登录返回 **401**，而后端现有模式未登录抛 `AccessDeniedException` → **403**，且 `GlobalExceptionHandler` 无 401 映射（见 E-02，major）。
- **返回体**：契约示例响应用 `{ code, data, message }` 包装，但后端 Controller 直接返回 `ResponseEntity<DTO>`，无全局成功包装（WebAutoConfiguration 无 `ResponseBodyAdvice`），与前端 `serverFetch` 期望也不一致（见 E-01，blocker）。

### 2.2 契约 ↔ 前端实际代码/模式

- 前端 `serverFetch`（fetch.ts:62-123）期望响应形状 `{ success, data, message }`（有 `success` 才 unwrap `body.data`，:105-117），无 `success` 字段时返回整个对象；契约示例 `{ code, data, message }` 会导致前端类型不匹配（见 E-01）。
- 前端 `PageResult` 字段为 `records/total/page/size`（domains/common/src/domain/index.ts:4-8），分页从 1 开始，与契约页码从 1 一致（contract:59,144）。
- 前端现有 **无 `message`/`comment` 域**（`frontend/packages/domains/` 下无 message 目录），契约为新域，前端模式本身可消费，但需按契约修正响应示例后方可实现。
- frontend-dev 已确认的 6 项：调用时机✓（contract:175,259）、页码从 1✓（contract:59,144）、嵌套 2 层✓（contract:80,382）、read-all 无 Body✓（contract:227,242）、单条标已读返回完整 DTO✓（contract:213）；**轮询未读数**在契约 6 个端点中无专门体现（见 E-07，建议）。

### 2.3 契约 ↔ 既有行为

- 鉴权：契约要求全部接口登录且 `userId` 由 `TokenContextProvider.getUserId()` 获取（contract:16,358），与后端模式一致；但 401 vs 403 差异见 E-02。
- `ErrorResponse` 含 `traceId` 且 `X-Trace-Id` 响应头回写（AGENTS.md，GlobalExceptionHandler:172-177），契约 2.6 表仅列 code/type/message，缺漏 traceId（见 E-04）。
- 软删除：`deleted` Boolean + `BaseAuditDO` 自动填充，契约 contract:8,360,370 与后端模式一致。

---

## 3. 异议清单（逐条：契约文件:行 + 依据 + 严重级 + 建议修法）

### E-01（blocker）：响应体包装形状与后端/前端均不一致

- 契约位置：`docs/contracts/message-comment-api.md:181-200`（3.1 响应示例 `{code:200, data, message}`）、`:219-235`（3.5 响应示例 `{code:201, data, message}`）
- 依据：
  - 后端 `TagAdminController` 直接返回 `ResponseEntity<DTO>`，无 `code`/`message` 包装（`backend/domains/tag/.../controller/admin/TagAdminController.java:60,130`）；
  - 无全局成功响应包装（`backend/commons/web/.../spring/WebAutoConfiguration.java:18-38` 仅注册 Filter/异常处理器，无 `ResponseBodyAdvice`）；
  - 前端 `serverFetch` 期望 `{success, data, message}`，有 `success` 字段才 unwrap `body.data`，无 `success` 时返回整个对象（`frontend/apps/web/lib/server/fetch.ts:105-117`）。按契约示例，前端拿到 `{code,data,message}` 整体，访问 `.records` 将为 `undefined`，类型不匹配。
- 建议修法：契约 3.x 响应示例应直接返回 DTO（如 `PageResult<MessageDTO>`、`MessageDTO`、`CommentDTO`），去掉 `code`/`message` 包装；错误场景继续用 `ErrorResponse`。若后端决定统一包装，则需同步修改 `GlobalExceptionHandler`/新增 `ResponseBodyAdvice` 并同步前端 `serverFetch`，契约亦须同步更新。

### E-02（major）：契约要求未登录返回 401，但后端现有模式未登录→403，且无 401 映射

- 契约位置：`docs/contracts/message-comment-api.md:173`（3.1 错误场景 "401：未登录"）、`:215`（3.2）、`:230`（3.3）、`:257`（3.4）、`:302`（3.5）、`:350`（3.6）
- 依据：
  - `GlobalExceptionHandler` 无 401/UNAUTHORIZED 处理器（全文 1-184 行）；`AccessDeniedException` 映射 403（:44-48）；
  - `TagAdminController.currentUserId()` 未登录时抛 `AccessDeniedException` → 403（:154-156）；
  - `TokenContextProvider.getUserId()` 未登录返回 `Optional.empty()`（`backend/commons/security/.../TokenContextProvider.java:43-45`）。
- 建议修法：契约保留“全部端点未登录返回 401”；要求后端新增映射为 401 的异常（如 `AuthenticationException` 继承 `ApplicationException` 并在 `GlobalExceptionHandler` 增加 401 处理），或在 message 域 Controller 中 `getUserId().orElseThrow(() -> 新建401异常)`，勿复用 admin 域的 403 做法。

### E-03（minor）：分页字段名 pageSize 与既有 size 不一致

- 契约位置：`docs/contracts/message-comment-api.md:59`（MessagePageQuery.pageSize）、`:169`（3.1 请求参数 pageSize）、`:197`（3.1 响应示例 `"pageSize": 20`）、类似地 3.4/3.5。
- 依据：
  - 后端 `PageResult` 字段为 `size`（`backend/domains/common/domain/.../structure/PageResult.java:13,46-48`），`Pageable` 亦用 `size`（:3,9-11）；
  - 前端 `PageResult` 字段亦为 `size`（`frontend/packages/domains/common/src/domain/index.ts:4-8`）；
  - 前端 tag 域分页参数用 `page`/`size`（`frontend/packages/domains/tag/.../infrastructure/tag-api.ts:19-21`）。
- 建议修法：契约分页请求参数与响应字段统一用 `size`（与后端 `PageResult`/`Pageable`、前端 `PageResult` 一致）；若保留 `pageSize` 作为 HTTP 请求参数名，需在契约中说明后端用 `@RequestParam("pageSize")` 显式绑定，且响应示例应改为 `"size"`。

### E-04（minor）：ErrorResponse 字段缺漏 traceId

- 契约位置：`docs/contracts/message-comment-api.md:154-157`（2.6 ErrorResponse 表仅列 code/type/message）
- 依据：实际 `ErrorResponse` 记录含第 4 字段 `traceId`（`backend/domains/common/domain/.../exception/ErrorResponse.java:20`）；AGENTS.md 已确认 traceId 既回写 `X-Trace-Id` 响应头，也带入响应体（`GlobalExceptionHandler.java:172-177`）。
- 建议修法：契约 2.6 表补充 `traceId`（String，可空，与 `X-Trace-Id` 响应头一致），或在契约 4.5 追踪头处已说明，此处表内亦补全字段，避免前端漏接 traceId。

### E-05（minor/comment）：read-all 请求体类型与响应体不明确

- 契约位置：`docs/contracts/message-comment-api.md:227`（请求 Body `List<String> messageIds`）、`:228`（响应体“无（或返回已更新记录数，待实现确认）”）、`:237`（字符串数组示例 `["1001","1002","1003"]`）
- 依据：`MessageDTO.id` 为 Long（contract:31），read-all `messageIds` 用 `List<String>` 与 ID 类型不一致；响应体未定，前端无法确定消费方式。
- 建议修法：将 `messageIds` 统一为 `List<Long>`（或在契约中说明后端接收字符串 ID 并转换）；明确 read-all 成功返回 200 + 已更新记录数（整数）或 204，二选一并固定，删除“待实现确认”的模糊表述。

### E-06（comment）：CommentCreateCmd.parentId 回复嵌套行为不确定

- 契约位置：`docs/contracts/message-comment-api.md:122`（"后端拒绝（400）或将其扁平化为顶层评论下的回复"）
- 依据：契约用“或”未确定具体行为，前端与后端无法对齐；嵌套上限 2 层已在 contract:80、:382 确认，一级回复 children 为空。
- 建议修法：确定一种行为（建议：回复目标若已是一级回复，后端拒绝并返回 400），在契约 2.4/3.5 中明确，删除“或”的二义性。

### E-07（comment/建议）：轮询未读数无专门端点

- 契约位置：frontend-dev 已确认“轮询未读数”（`docs/contracts/message-comment-api.md:383`），但 6 个端点（contract:163-352）中无专门未读数查询端点。
- 依据：contract:6 frontend-dev 已确认轮询（每 30~60 秒，或页面切回可见时刷新），WebSocket 不在本阶段；contract 无 `GET /api/message/messages/unread-count` 等端点。
- 建议修法：补充未读数端点（如 `GET /api/message/messages/unread-count` 返回未读数整数），或明确通过 `GET /api/message/messages?readStatus=false` 的 `total` 间接获取，并在契约中说明。

---

## 4. frontend-dev 已确认 6 项在契约中的体现情况

| frontend-dev 确认事项               | 契约体现位置                             | 状态      |
| ----------------------------------- | ---------------------------------------- | --------- |
| 页面挂载/进入可见区域加载 page=1    | contract:175（3.1）、contract:259（3.4） | ✓ 已体现  |
| 分页页码从 1 开始                   | contract:59、contract:144                | ✓ 已体现  |
| 评论嵌套 2 层（顶层+一级回复）      | contract:80、contract:382                | ✓ 已体现  |
| 未读数轮询（30~60 秒）              | 无专门端点                               | ✗ 见 E-07 |
| read-all 无 Body / 空 Body 表示全部 | contract:227、contract:242               | ✓ 已体现  |
| 单条标已读返回完整 MessageDTO，200  | contract:213                             | ✓ 已体现  |

---

## 5. 总结论

**gap** —— 契约整体结构、6 个端点、分页、鉴权、软删除、ErrorResponse 复用等与既有后端/前端模式基本一致，但存在 **E-01（响应包装形状不一致，blocker）** 和 **E-02（未登录 401 vs 现有 403，major）** 两处需修正后方可进入实现；E-03/E-04/E-05/E-06 为字段/类型/二义性问题，E-07 为建议补充。

**后续动作**：派回 backend-dev 修订 `docs/contracts/message-comment-api.md`，完成后提交 re-review#1；P1 pass 后才进入 P2 代码审查与规范审查闸门。

---

报告落盘：`docs/reviews/2026-10-22-message-comment-contract-P1.md`（本评审员编辑区，未改动任何被审代码文件）
