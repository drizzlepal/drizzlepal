# P1 接口契约复查报告 — 消息/评论 API 契约（re-review#1）

| 项 | 内容 |
|---|---|
| 评审对象 | `docs/contracts/message-comment-api.md`（工作树中，re-review#1 修订稿，未提交） |
| 首份评审报告 | `docs/reviews/2026-10-22-message-comment-contract-P1.md` |
| 评审类型 | P1 接口契约复查（实现前闸门，re-review#1） |
| 评审日期 | 2026-10-22 |
| 评审者 | 代码评审工程师（审计员，只读） |
| 复查依据 | 首份报告异议清单 E-01（blocker）、E-02（major）、E-03～E-05（minor）、E-06（comment）、E-07（建议）及各自建议修法 |
| 总结论 | **pass** —— P1 通过，可进入实现阶段 |

---

## 1. 交叉核对范围与锚点

- 契约稿：`docs/contracts/message-comment-api.md`（379 行，6 个端点 + 6 个 DTO/命令对象）
- 既有模式基准（与首份报告一致，未重复跟踪代码细节，仅以首份报告已确认的依据为准）：
  - 后端 `PageResult`（`records/total/page/size`）、`ErrorResponse`（`code/type/message/traceId`）、`GlobalExceptionHandler`（`AccessDeniedException`→403，无 401 映射）、`TokenContextProvider.getUserId()`
  - 前端 `serverFetch` 期望 `{success, data, message}`，前端 `PageResult` 字段为 `size`
  - 既有端点 `/api/auth/**`、`/api/admin/tags/**` 均直接返回 DTO，无 `{code, data, message}` 全局成功包装

---

## 2. 逐条复查结果

### E-01（blocker）：响应体包装形状 —— pass

- 契约位置：`:18` 概述；`:172`、`:180-198`（3.1）；`:210`（3.2）；`:225`（3.3）；`:252`、`:260-281`（3.4）；`:293`、`:311-325`（3.5）
- 依据：概述已明确“成功响应直接返回业务 DTO 或 PageResult<DTO>，不再嵌套 {code, data, message} 通用包装；统一错误响应复用 ErrorResponse（{code, type, message}）”；3.1 响应体为 `PageResult<MessageDTO>`，示例仅 `{records, total, page, size}`；3.2 为 `200 + 完整的 MessageDTO`；3.4 为 `PageResult<CommentDTO>`；3.5 为 `201 + CommentDTO`；3.3 响应体 `{"success": true, "processedCount": int}` 为 E-05 约定的业务体，不属通用 `{code, data, message}` 包装；错误场景统一走 `ErrorResponse` / `AccessDeniedException`
- 结论：已全部落实，与后端 Controller 直返回 DTO 的模式及前端 `serverFetch` 期望一致

### E-02（major）：未登录 401 vs 现有 403 —— pass

- 契约位置：`:18` 概述；`:174`（3.1）；`:212`（3.2）；`:227`（3.3）；`:254`（3.4）；`:295`（3.5）；`:339`（3.6）；`:347`（第4节认证与鉴权契约第1条）
- 依据：全部 6 个端点错误场景不再出现“本端点返回 401：未登录”，统一表述为“403：未登录/权限不足（AccessDeniedException；401 由网关层拦截，不在本端点返回）”；第4节第1条写明“401 未登录由网关/前置过滤器在 Controller 前拦截，不在本契约端点返回；业务层未登录或权限不足抛 AccessDeniedException，统一返回 403”
- 结论：与后端现有 `GlobalExceptionHandler`（AccessDeniedException→403，无 401 映射）模式对齐

### E-03（minor）：分页字段 pageSize → size —— pass

- 契约位置：`:59-60`（MessagePageQuery）；`:145`（CommentPageQuery）；`:170`（3.1 请求参数）；`:196`（3.1 响应示例）；`:250`（3.4 请求参数）；`:278-279`（3.4 响应示例）
- 依据：请求参数与响应字段全部为 `page`/`size`，响应示例 `"size": 20`；全文未再出现 `pageSize`
- 结论：与后端 `PageResult.size`、`Pageable.size` 及前端 `PageResult.size` 一致

### E-04（minor）：ErrorResponse 补充 traceId —— pass

- 契约位置：`:154-158`（2.6 ErrorResponse）
- 依据：2.6 表内已补充 `traceId | String | 否 | 链路追踪 ID，映射自响应头 X-Trace-Id`
- 结论：与后端 `ErrorResponse` 第4字段及 `GlobalExceptionHandler` 回写 `X-Trace-Id` 的既有行为一致

### E-05（minor/comment）：read-all 请求体与响应体 —— pass

- 契约位置：`:224`（3.3 请求 Body）；`:225`（3.3 响应体）；`:232-233`（请求示例）
- 依据：请求 Body 为 `List<Long> messageIds`；响应体明确 `200 + {"success": true, "processedCount": int}`（`processedCount` 为实际标记已读的记录数）；请求示例 `[1001, 1002, 1003]` 为数字数组，与 `List<Long>` 一致；已删除“待实现确认”的模糊表述
- 结论：前端可按此确定消费方式

### E-06（comment）：parentId 嵌套行为 —— pass

- 契约位置：`:122`（2.4 CommentCreateCmd.parentId）；`:295`（3.5 错误场景）
- 依据：已定案为“回复目标若已是一级回复（即已有 parentId），后端拒绝，返回 400 InvalidNestedReplyException，不扁平化”；3.5 错误场景亦列出 `InvalidNestedReplyException`
- 结论：二义性已消除，前后端可对齐

### E-07（comment/建议）：未读数专门端点说明 —— pass

- 契约位置：`:373`（第6节待 frontend-dev 确认表，“消息未读数专门端点”行）
- 依据：已补充“本阶段不强制：可复用 GET /api/message/messages?readStatus=false 的 total 字段计算未读数，或后续增补专门未读数端点（frontend-dev 已确认）”
- 结论：建议项已回复，无需增补端点

---

## 3. 新发现问题

无。契约内部自洽，与首份报告所引用的既有后端/前端模式无新的出入。

---

## 4. 总结论

**pass** —— P1 接口契约评审通过，E-01～E-07 已全部落实。

> 标注：**P1 通过，可进入实现阶段**。backend-dev 可基于本契约进入 P2 代码实现；实现期间如对字段类型、状态码或路径有调整，应同步更新本文档并重新评审。

---

报告落盘：`docs/reviews/2026-10-22-message-comment-contract-P1-re-review1.md`（本评审员编辑区产出，未改动任何被审代码文件）
