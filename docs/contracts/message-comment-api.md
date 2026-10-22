# 消息/评论接口契约文档

**文档状态**：re-review#1（已按 P1 异议清单 E-01～E-07 修订，等待 reviewer 复查）  
**业务域**：`domains/message`  
**接口前缀**：`/api/message/`  
**技术栈**：Java 17 + Spring Boot + MyBatis-Plus + PostgreSQL（schema `message`）  
**分页组件**：`domains/common/domain.PageResult` + MyBatis-Plus 分页拦截器  
**软删除**：`deleted` Boolean + `deletedAt` / `deletedBy`（由 `BaseAuditDO` 自动填充，不对外暴露）

---

## 1. 概述

本文档定义 `domains/message` 业务域的对外 HTTP 契约，涵盖站内消息（`messages` 表）与内容评论（`comments` 表，支持嵌套回复）两块能力。

- 所有接口均要求登录，当前登录用户 `userId` 由 `TokenContextProvider.getUserId()` 从 Token 载荷获取。
- 审计字段（`createdAt/createdBy/updatedAt/updatedBy/deleted/deletedAt/deletedBy`）由 `BaseAuditDO` 自动填充，DTO 中仅暴露业务需要的字段。
- 成功响应直接返回业务 DTO 或 `PageResult<DTO>`，**不**再嵌套 `{code, data, message}` 通用包装；统一错误响应复用 `ErrorResponse`（`{code, type, message}`），HTTP 状态码由异常类型承载（400 参数/业务异常，500 服务端异常），请求追踪通过响应头 `X-Trace-Id` 透出；**401 由网关/前置过滤器在 Controller 前拦截，本契约端点的业务层统一返回 403（`AccessDeniedException`）**。
- 分页复用 `domains/common/domain.PageResult`，遵循 MyBatis-Plus 分页拦截器约定。

---

## 2. 数据模型（请求/响应 DTO）

### 2.1 MessageDTO（站内消息）

| 字段名 | Java 类型 | 是否必填 | 描述 |
|--------|-----------|----------|------|
| id | String | 是 | 消息主键 ID |
| receiverId | String | 是 | 接收方用户 ID |
| senderId | String | 是 | 发送方用户 ID |
| content | String | 是 | 消息内容 |
| type | String | 是 | 消息类型（如 SYSTEM / LIKE / COMMENT / MENTION 等，枚举值由后端定义） |
| readStatus | Boolean | 是 | 是否已读（true=已读，false=未读） |
| relatedId | String | 否 | 关联业务主键 ID（如评论 ID、动态 ID，无关联时为 null） |
| createdAt | LocalDateTime | 是 | 创建时间（ISO-8601） |

**JSON 示例**

```json
{
  "id": "1001",
  "receiverId": "2001",
  "senderId": "2002",
  "content": "您有一条新的系统通知",
  "type": "SYSTEM",
  "readStatus": false,
  "relatedId": "3001",
  "createdAt": "2026-10-22T10:15:30"
}
```

---

### 2.2 MessagePageQuery（消息分页查询请求）

| 字段名 | Java 类型 | 是否必填 | 描述 |
|--------|-----------|----------|------|
| page | int | 是 | 页码，从 1 开始 |
| size | int | 是 | 每页大小 |
| readStatus | Boolean | 否 | 按已读状态过滤，不传则查全部 |
| relatedId | String | 否 | 按关联业务 ID 过滤，不传则不过滤 |

---

### 2.3 CommentDTO（评论响应）

| 字段名 | Java 类型 | 是否必填 | 描述 |
|--------|-----------|----------|------|
| id | String | 是 | 评论主键 ID |
| targetType | String | 是 | 目标资源类型（如 POST / VIDEO / PRODUCT 等） |
| targetId | String | 是 | 目标资源主键 ID |
| authorId | String | 是 | 评论作者用户 ID |
| authorName | String | 是 | 评论作者昵称/展示名 |
| parentId | String | 否 | 父评论 ID，顶层评论为 null |
| content | String | 是 | 评论内容 |
| likeCount | Integer | 是 | 点赞数 |
| status | String | 是 | 评论状态（如 NORMAL / HIDDEN / DELETED） |
| createdAt | LocalDateTime | 是 | 创建时间（ISO-8601） |
| children | List<CommentDTO> | 否 | 嵌套子评论（回复），最多 2 层，即顶层评论 + 一级回复；一级回复的 children 为空 |

**JSON 示例**

```json
{
  "id": "5001",
  "targetType": "POST",
  "targetId": "7001",
  "authorId": "2003",
  "authorName": "张三",
  "parentId": null,
  "content": "这篇文章写得很好",
  "likeCount": 12,
  "status": "NORMAL",
  "createdAt": "2026-10-22T11:00:00",
  "children": [
    {
      "id": "5002",
      "targetType": "POST",
      "targetId": "7001",
      "authorId": "2001",
      "authorName": "李四",
      "parentId": "5001",
      "content": "谢谢夸奖",
      "likeCount": 2,
      "status": "NORMAL",
      "createdAt": "2026-10-22T11:05:00",
      "children": []
    }
  ]
}
```

---

### 2.4 CommentCreateCmd（发表评论/回复请求）

| 字段名 | Java 类型 | 是否必填 | 描述 |
|--------|-----------|----------|------|
| targetType | String | 是 | 目标资源类型 |
| targetId | String | 是 | 目标资源主键 ID |
| parentId | String | 否 | 父评论 ID，为空表示发表顶层评论；有值表示回复该评论；**回复目标若已是一级回复（即已有 `parentId`），后端拒绝，返回 400 `InvalidNestedReplyException`，不扁平化** |
| content | String | 是 | 评论内容 |

**JSON 示例**

```json
{
  "targetType": "POST",
  "targetId": "7001",
  "parentId": "5001",
  "content": "谢谢夸奖"
}
```

---

### 2.5 CommentPageQuery（评论分页查询请求）

| 字段名 | Java 类型 | 是否必填 | 描述 |
|--------|-----------|----------|------|
| targetType | String | 是 | 目标资源类型 |
| targetId | String | 是 | 目标资源主键 ID |
| page | int | 是 | 页码，从 1 开始 |
| size | int | 是 | 每页大小 |

---

### 2.6 ErrorResponse（已有，引用）

复用现有 `ErrorResponse` 结构，无需重新定义：

| 字段名 | Java 类型 | 描述 |
|--------|-----------|------|
| code | String | 业务错误码 |
| type | String | 异常类型（对应 HTTP 状态码分类） |
| message | String | 错误提示信息 |
| traceId | String | 否 | 链路追踪 ID，映射自响应头 `X-Trace-Id` |

---

## 3. API 端点契约

### 3.1 GET /api/message/messages — 分页查询我的消息

| 项目 | 说明 |
|------|------|
| HTTP 方法 | GET |
| 路径 | `/api/message/messages` |
| 请求参数 | `page` (int, 必填), `size` (int, 必填), `readStatus` (Boolean, 可选), `relatedId` (String, 可选) |
| 请求 Body | 无 |
| 响应体 | `PageResult<MessageDTO>`（直接返回，不嵌套 code/data/message） |
| 成功状态码 | 200 |
| 错误场景 | 400：分页参数非法；403：未登录/权限不足（`AccessDeniedException`；401 由网关层拦截，不在本端点返回）；500：服务端异常 |
| 鉴权规则 | 仅返回 `receiverId == userId` 的消息 |
| 前端调用时机 | 前端在页面挂载时加载 page=1，后续分页由前端分页控件触发 |

**响应示例**

```json
{
  "records": [
    {
      "id": "1001",
      "receiverId": "2001",
      "senderId": "2002",
      "content": "您有一条新的系统通知",
      "type": "SYSTEM",
      "readStatus": false,
      "relatedId": "3001",
      "createdAt": "2026-10-22T10:15:30"
    }
  ],
  "total": 1,
  "page": 1,
  "size": 20
}
```

---

### 3.2 POST /api/message/messages/{messageId}/read — 标单条已读

| 项目 | 说明 |
|------|------|
| HTTP 方法 | POST |
| 路径 | `/api/message/messages/{messageId}/read` |
| 路径变量 | `messageId` (String, 必填) |
| 请求 Body | 无 |
| 响应体 | 200 + 完整的 `MessageDTO`（更新后的，含 `readStatus: true`） |
| 成功状态码 | 200 |
| 错误场景 | 403：未登录/权限不足（`AccessDeniedException`）；非消息接收方，无权标记；404：消息不存在或已删除；500：服务端异常 |
| 鉴权规则 | `receiverId == userId` |

---

### 3.3 POST /api/message/messages/read-all — 标全部已读

| 项目 | 说明 |
|------|------|
| HTTP 方法 | POST |
| 路径 | `/api/message/messages/read-all` |
| 请求参数 | 无 |
| 请求 Body | `List<String> messageIds`（可选；前端标全部已读时不发 Body 或发空数组 `[]`，由后端标记当前用户全部未读消息为已读；保留可选 ID 列表用于“勾选批量已读”场景） |
| 响应体 | 200 + `{"success": true, "processedCount": int}`（`processedCount` 为实际标记已读的记录数） |
| 成功状态码 | 200 |
| 错误场景 | 403：未登录/权限不足（`AccessDeniedException`）；400：messageIds 中包含非当前用户的消息 ID；500：服务端异常 |
| 鉴权规则 | 仅更新 `receiverId == userId` 的消息 |

**请求示例（指定 ID 列表）**

```json
["1001", "1002", "1003"]
```

**请求示例（标全部，无 Body 或空 Body）**

```json
[]
```

---

### 3.4 GET /api/message/comments — 按 target 查评论列表

| 项目 | 说明 |
|------|------|
| HTTP 方法 | GET |
| 路径 | `/api/message/comments` |
| 请求参数 | `targetType` (String, 必填), `targetId` (String, 必填), `page` (int, 必填), `size` (int, 必填) |
| 请求 Body | 无 |
| 响应体 | `PageResult<CommentDTO>`（已嵌套子评论，直接返回，不嵌套 code/data/message） |
| 成功状态码 | 200 |
| 错误场景 | 400：targetType/targetId 非法或分页参数非法；403：未登录/权限不足（`AccessDeniedException`；401 由网关层拦截）；500：服务端异常 |
| 鉴权规则 | 无额外资源归属限制（公开目标下的评论列表可见） |
| 前端调用时机 | 评论组件挂载时加载第 1 页，更多分页由“查看更多”或分页控件触发；发表评论/回复成功后，前端刷新第 1 页或在列表头部插入新评论 |

**响应示例**

```json
{
  "records": [
    {
      "id": "5001",
      "targetType": "POST",
      "targetId": "7001",
      "authorId": "2003",
      "authorName": "张三",
      "parentId": null,
      "content": "这篇文章写得很好",
      "likeCount": 12,
      "status": "NORMAL",
      "createdAt": "2026-10-22T11:00:00",
      "children": []
      }
    ],
    "total": 1,
    "page": 1,
    "size": 20
}
```

---

### 3.5 POST /api/message/comments — 发表评论/回复

| 项目 | 说明 |
|------|------|
| HTTP 方法 | POST |
| 路径 | `/api/message/comments` |
| 请求参数 | 无 |
| 请求 Body | `CommentCreateCmd` |
| 响应体 | `CommentDTO`（新创建的评论，含系统填充的 id/authorId/authorName/createdAt 等） |
| 成功状态码 | 201 |
| 错误场景 | 400：targetType/targetId/content 非法，`parentId` 指向不存在的评论，或回复目标已是一级回复（`InvalidNestedReplyException`）；403：未登录/权限不足（`AccessDeniedException`；401 由网关层拦截）；500：服务端异常 |
| 鉴权规则 | `authorId` 自动填充为当前 `userId`，无需前端传入 |

**请求示例**

```json
{
  "targetType": "POST",
  "targetId": "7001",
  "parentId": "5001",
  "content": "谢谢夸奖"
}
```

**响应示例**

```json
{
  "id": "5002",
  "targetType": "POST",
  "targetId": "7001",
  "authorId": "2001",
  "authorName": "李四",
  "parentId": "5001",
  "content": "谢谢夸奖",
  "likeCount": 0,
  "status": "NORMAL",
  "createdAt": "2026-10-22T11:05:00",
  "children": []
}
```

---

### 3.6 DELETE /api/message/comments/{commentId} — 删除自己发的评论（软删除）

| 项目 | 说明 |
|------|------|
| HTTP 方法 | DELETE |
| 路径 | `/api/message/comments/{commentId}` |
| 路径变量 | `commentId` (String, 必填) |
| 请求 Body | 无 |
| 响应体 | 无 |
| 成功状态码 | 204 |
| 错误场景 | 403：未登录/权限不足（`AccessDeniedException`）；非评论作者，无权删除；404：评论不存在或已删除；500：服务端异常 |
| 鉴权规则 | `authorId == userId` |
| 软删除行为 | 设置 `deleted=true`、`deletedAt`、`deletedBy`，不物理删除行 |

---

## 4. 认证与鉴权契约

1. **全部接口需要登录**：当前登录用户 `userId` 由 `TokenContextProvider.getUserId()` 从 Token 载荷获取。**401 未登录由网关/前置过滤器在 Controller 前拦截，不在本契约端点返回；**业务层未登录或权限不足抛 `AccessDeniedException`，统一返回 403。
2. **消息资源归属**：查询/标已读操作仅允许操作 `receiverId == userId` 的消息，越界访问返回 403。
3. **评论删除归属**：仅允许删除 `authorId == userId` 的评论，越界访问返回 403。
4. **审计字段**：创建/更新/删除时，`createdBy/updatedBy/deletedBy` 自动填充 `userId`，由 `BaseAuditDO` 处理，前端无需且不能传入。
5. **追踪头**：所有响应携带 `X-Trace-Id` 响应头，用于链路追踪与问题定位。

---

## 5. 分页与错误补充约定

- **分页**：请求参数 `page` / `size` 交给 MyBatis-Plus 分页拦截器处理，响应封装为 `domains/common/domain.PageResult`（包含 `records/total/page/size` 等字段，具体字段名以 `PageResult` 类定义为准）。
- **错误响应**：统一返回 `ErrorResponse`，HTTP 状态码由异常类型承载（400 参数/业务异常，500 服务端异常），错误详情见 `GlobalExceptionHandler` 既有映射。
- **软删除**：`deleted` 为 Boolean 类型，查询接口默认过滤掉 `deleted=true` 的记录。

---

## 6. 待 frontend-dev 确认

以下事项需要 frontend-dev 在契约评审阶段确认，以免前后端对齐出现偏差：

| 确认事项 | 说明 | frontend-dev 已确认（最终值） |
|----------|------|-------------------------------|
| 前端调用时机 | 页面挂载、事件触发（如点击“查看更多”、发布按钮等） | frontend-dev 已确认：页面挂载/进入可见区域加载 page=1 |
| 分页前端展示页码 | 前端展示的页码是从 0 开始还是从 1 开始 | frontend-dev 已确认：从 1 开始 |
| 评论嵌套层数上限 | 子评论（回复）最多支持嵌套几层 | frontend-dev 已确认：2 层（顶层评论 + 一级回复），超出层数后端拒绝或前端折叠 |
| 消息未读数实时刷新还是轮询 | 未读数如何在前端保持实时性 | frontend-dev 已确认：轮询（每 30～60 秒，或页面切回可见时刷新），WebSocket 不在本阶段 |
| 消息未读数专门端点 | 是否需单独提供未读数查询接口 | 本阶段不强制：可复用 `GET /api/message/messages?readStatus=false` 的 `total` 字段计算未读数，或后续增补专门未读数端点（frontend-dev 已确认） |
| read-all 请求体 | 是否始终随 Body 传 `messageIds`，还是无 Body 表示全部 | frontend-dev 已确认：无 Body / 空 Body 表示全部，保留可选 ID 列表作为批量已读扩展 |
| 单条标已读响应体 | 是返回 204 空体，还是返回更新后的 `MessageDTO` | frontend-dev 已确认：返回完整的 `MessageDTO`，状态码 200 |

---

> 本文档为契约起草草稿，待 reviewer（P1）评审通过后，backend-dev 进入实现阶段。实现期间如对字段类型、状态码或路径有调整，应同步更新本文档并重新评审。