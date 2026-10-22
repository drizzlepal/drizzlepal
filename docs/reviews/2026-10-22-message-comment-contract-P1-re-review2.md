# P1 接口契约复查报告 — 消息/评论 API 契约（re-review#1，针对 G-1 ID 类型 Long→String）

| 项 | 内容 |
|---|---|
| 评审对象 | `docs/contracts/message-comment-api.md`（工作树中，re-review#1 修订稿，未提交） |
| 首份评审报告 | `docs/reviews/2026-10-22-message-comment-contract-P1.md` |
| 前次复查报告 | `docs/reviews/2026-10-22-message-comment-contract-P1-re-review1.md` |
| 评审类型 | P1 接口契约复查（实现前闸门，re-review#1） |
| 复查专项 | G-1：全部 ID 字段 Long/long/数字 → String/字符串（含 JSON 示例值加引号） |
| 评审日期 | 2026-10-22 |
| 评审者 | 代码评审工程师（审计员，只读） |
| 总结论 | **pass** —— P1 通过，ID 类型与后端/前端 String 对齐 |

---

## 1. 交叉核对范围与锚点

- 契约稿：`docs/contracts/message-comment-api.md`（379 行，6 个端点 + 6 个 DTO/命令对象）
- 复查依据：G-1 要求的 ID 字段类型变更清单；首份 P1 报告及 re-review#1 报告中 E-01～E-07 的已落实内容（回退检查）

---

## 2. 逐字段复查结果（ID 类型 Long→String）

### 2.1 MessageDTO（站内消息响应）

| 字段 | 契约位置 | 类型 | 结果 |
|---|---|---|---|
| id | :29 | String | pass |
| receiverId | :30 | String | pass |
| senderId | :31 | String | pass |
| relatedId | :35 | String | pass |

JSON 示例（:40-51）：`"id": "1001"`、`"receiverId": "2001"`、`"senderId": "2002"`、`"relatedId": "3001"` —— 均已加引号，pass。

### 2.2 MessagePageQuery（消息分页查询请求）

| 字段 | 契约位置 | 类型 | 结果 |
|---|---|---|---|
| relatedId | :62 | String | pass |

### 2.3 CommentDTO（评论响应）

| 字段 | 契约位置 | 类型 | 结果 |
|---|---|---|---|
| id | :70 | String | pass |
| targetId | :72 | String | pass |
| authorId | :73 | String | pass |
| parentId | :75 | String | pass |

JSON 示例（:84-112）：顶层 `"id": "5001"`、`"targetId": "7001"`、`"authorId": "2003"`、`"parentId": null`（可空，null 合法）；子评论 `"id": "5002"`、`"targetId": "7001"`、`"authorId": "2001"`、`"parentId": "5001"` —— 均已加引号，pass。

### 2.4 CommentCreateCmd（发表评论/回复请求）

| 字段 | 契约位置 | 类型 | 结果 |
|---|---|---|---|
| targetId | :121 | String | pass |
| parentId | :122 | String | pass |

JSON 示例（:127-134）：`"targetId": "7001"`、`"parentId": "5001"` —— 已加引号，pass。

### 2.5 CommentPageQuery（评论分页查询请求）

| 字段 | 契约位置 | 类型 | 结果 |
|---|---|---|---|
| targetId | :143 | String | pass |

### 2.6 read-all（POST /api/message/messages/read-all）

| 字段 | 契约位置 | 类型 | 结果 |
|---|---|---|---|
| messageIds | :224 | List<String> | pass |

请求示例（:232-234）：`["1001", "1002", "1003"]` —— 字符串数组，已加引号，pass。

### 2.7 路径变量

| 变量 | 契约位置 | 类型 | 结果 |
|---|---|---|---|
| messageId | :208 | String | pass |
| commentId | :335 | String | pass |

### 2.8 残留类型扫描

全文未再出现用于 ID 字段的 `Long`/`long`/`数字` 类型表述；全部 ID 相关字段已统一为 `String`/`字符串`，pass。

---

## 3. E-01～E-07 回退检查（与已 P1 pass 内容对齐）

依据首份 P1 报告异议清单及 re-review#1 报告，逐项确认本修订稿未出现回退：

| 异议 | 内容 | 本稿体现位置 | 状态 |
|---|---|---|---|
| E-01（blocker） | 响应体不嵌套 `{code, data, message}`，直接返回 DTO/PageResult；错误走 `ErrorResponse` | :18 概述；:172、:210、:225、:252、:293 端点响应体 | pass，无回退 |
| E-02（major） | 未登录由网关返回 401，端点业务层统一 403 | :18；:174、:212、:227、:254、:295、:339 | pass，无回退 |
| E-03（minor） | 分页字段统一 `page`/`size`，无 `pageSize` | :59-62、:143-145；响应示例 `"size": 20`（:196、:278-279） | pass，无回退 |
| E-04（minor） | `ErrorResponse` 补充 `traceId` | :154-158 | pass，无回退 |
| E-05（minor/comment） | read-all 请求体与响应体明确 | :224 `List<String> messageIds`；:225 `{"success": true, "processedCount": int}` | pass，无回退 |
| E-06（comment） | `parentId` 嵌套行为确定：已是一级回复则后端拒绝 400，不扁平化 | :122；:295 3.5 错误场景 | pass，无回退 |
| E-07（comment/建议） | 未读数可复用 `messages?readStatus=false` 的 `total`，或后续增补端点 | :373 第 6 节确认表 | pass，无回退 |

---

## 4. 总结论

**pass** —— `docs/contracts/message-comment-api.md` 中全部 ID 相关字段（`MessageDTO.id/receiverId/senderId/relatedId`、`CommentDTO.id/targetId/authorId/parentId`、`CommentCreateCmd.targetId/parentId`、`MessagePageQuery.relatedId`、`CommentPageQuery.targetId`、`read-all messageIds` 及路径变量 `messageId/commentId`）已从 `Long`/`long`/`数字` 改为 `String`/`字符串`；全部 JSON 示例中的 ID 值已加引号；与 E-01～E-07 已修正内容无回退。

> 标注：**P1 通过，ID 类型与后端/前端 String 对齐**。backend-dev 可基于本契约进入 P2 代码实现；实现期间如对字段类型、状态码或路径有调整，应同步更新本文档并重新评审。

---
报告落盘：`docs/reviews/2026-10-22-message-comment-contract-P1-re-review2.md`（本评审员编辑区产出，未改动任何被审代码文件或契约文档本体）
