# 03-API建模

**模块**：消息中心（Message Center / 站内信 + 评论系统）  
**基准**：现有后端 `MessageInfraController`（`/api/message/*`）与前端 `apps/web/lib/message-api.ts`  
**协议**：HTTP/JSON，信封格式 `{ success, data, message, traceId }`  
**认证**：httpOnly access token（Bearer），通过 `serverFetch` 自动附加  
**前端调用方式**：全部为 Next.js Server Action（`"use server"`），浏览器不直接调用后端

---

## 1. 站内信（Messages）API

### 1.1 分页查询我的消息

```
GET /api/message/messages
```

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `page` | int | 否 | 页码，默认 1 |
| `size` | int | 否 | 每页大小，默认 20 |
| `readStatus` | boolean | 否 | 过滤：true=已读 / false=未读 / 不传=全部 |
| `relatedId` | string | 否 | 按关联业务主键过滤 |

**响应：**
```json
{
  "success": true,
  "data": {
    "records": [
      {
        "id": "msg_001",
        "receiverId": "user_123",
        "senderId": "sys_001",
        "content": "您的文章有新评论",
        "type": "COMMENT_REPLY",
        "readStatus": false,
        "relatedId": "comment_001",
        "createdAt": "2026-11-14T10:00:00Z"
      }
    ],
    "total": 42,
    "page": 1,
    "size": 20
  },
  "message": null,
  "traceId": "trace_xxx"
}
```

**状态码：** 200 成功；401 未登录/token 失效（前端自动 redirect `/login?reason=expired`）

---

### 1.2 标单条消息已读

```
POST /api/message/messages/{messageId}/read
```

| 参数 | 位置 | 类型 | 说明 |
|------|------|------|------|
| `messageId` | path | string | 消息 ID |

**权限：** 仅 `receiverId == 当前登录用户` 可操作，否则 403；消息不存在或已删除 404。

**响应：** 200 成功（返回更新后的 MessageDTO）

---

### 1.3 标记全部已读

```
POST /api/message/messages/read-all
```

**请求 Body（可选）：**
```json
{
  "messageIds": ["msg_001", "msg_002"]
}
```

- 不传 `messageIds`：标记当前用户全部未读消息为已读
- 传 `messageIds`：仅标记指定 ID 且属于当前用户的消息

**响应：**
```json
{
  "success": true,
  "data": {
    "success": true,
    "processedCount": 5
  },
  "message": null,
  "traceId": "trace_xxx"
}
```

---

## 2. 评论（Comments）API

### 2.1 按目标查询评论列表

```
GET /api/message/comments
```

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `targetType` | string | 是 | 目标资源类型（如 ARTICLE / POST / VIDEO / PRODUCT） |
| `targetId` | string | 是 | 目标资源主键 ID |
| `page` | int | 否 | 页码，默认 1 |
| `size` | int | 否 | 每页大小，默认 20 |

**响应：**
```json
{
  "success": true,
  "data": {
    "records": [
      {
        "id": "cmt_001",
        "targetType": "ARTICLE",
        "targetId": "article_001",
        "authorId": "user_456",
        "authorName": "张三",
        "parentId": null,
        "content": "写得很好",
        "likeCount": 3,
        "status": "NORMAL",
        "createdAt": "2026-11-14T10:00:00Z",
        "children": [
          {
            "id": "cmt_002",
            "authorId": "user_789",
            "authorName": "李四",
            "parentId": "cmt_001",
            "content": "赞同",
            "likeCount": 1,
            "status": "NORMAL",
            "createdAt": "2026-11-14T10:05:00Z",
            "children": null
          }
        ]
      }
    ],
    "total": 15,
    "page": 1,
    "size": 20
  },
  "message": null,
  "traceId": "trace_xxx"
}
```

**嵌套规则：** 返回最多 2 层（顶层评论 + 一级回复），`children` 为该顶层评论的直接回复，回复本身不再包含 `children`。

---

### 2.2 发表评论/回复

```
POST /api/message/comments
```

**请求 Body（`CommentCreateInfraRequest`）：**
```json
{
  "targetType": "ARTICLE",
  "targetId": "article_001",
  "parentId": null,
  "content": "写得很好"
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `targetType` | string | 是 | 目标资源类型 |
| `targetId` | string | 是 | 目标资源主键 ID |
| `parentId` | string | 否 | 父评论 ID，顶层评论不传 |
| `content` | string | 是 | 评论内容，长度 ≤ 1024 |

**校验规则：**
- `parentId` 若非空，父评论必须存在且未删除，且父评论不能已是二级回复（嵌套上限 2 层），否则 400
- `content` 不可为空，否则 400

**响应：** 201 Created，返回新建的 `CommentDTO`

---

### 2.3 删除评论

```
DELETE /api/message/comments/{commentId}
```

| 参数 | 位置 | 类型 | 说明 |
|------|------|------|------|
| `commentId` | path | string | 评论 ID |

**权限：** 仅 `authorId == 当前登录用户` 可删除自己的评论，否则 403；评论不存在或已删除 404。

**响应：** 204 No Content（软删除，`deleted=true`）

---

## 3. 错误码与状态码

| HTTP 状态 | 场景 | 说明 |
|-----------|------|------|
| 200 | 成功 | 标单条已读、查询列表 |
| 201 | 创建成功 | 发表评论 |
| 204 | 删除成功 | 删除评论（无内容） |
| 400 | 参数校验失败 | 内容为空、嵌套非法、父评论不存在 |
| 401 | 未登录 / token 失效 | 前端 `serverFetch` 自动 redirect `/login?reason=expired` |
| 403 | 无权限 | 非接收方标已读、非作者删除评论 |
| 404 | 资源不存在 | 消息/评论不存在或已被软删除 |

---

## 4. 前端 Server Action 映射

| Server Action（`apps/web/lib/message-api.ts`） | HTTP 接口 | 备注 |
|------------------------------------------------|-----------|------|
| `fetchMessages(query)` | `GET /api/message/messages` | 服务器端调用，带 httpOnly token |
| `markMessageRead(messageId)` | `POST /api/message/messages/:id/read` | 乐观更新配合 |
| `markAllMessagesRead(messageIds?)` | `POST /api/message/messages/read-all` | 可选批量 ID |
| `fetchComments(query)` | `GET /api/message/comments` | 嵌套子评论，最多 2 层 |
| `createComment(cmd)` | `POST /api/message/comments` | 返回 201 |
| `deleteComment(commentId)` | `DELETE /api/message/comments/:id` | 返回 204 |

**命名冲突提醒：** `apps/web/lib/agentic-api.ts` 也有 `fetchMessages` / `sendMessage`，但对应 `/api/agentic/sessions/{sessionId}/messages`（AI 会话消息），**与本模块无关**，新增代码勿混淆。

---

## 5. 接口契约建议（待固化）

1. 固化 `docs/contracts/message-comment-api.md`（当前代码注释多次引用但文件缺失）
2. 消息类型 `type` 收敛为枚举：`SYSTEM / NOTICE / MENTION / LIKE / COMMENT_REPLY`
3. 新增 `GET /api/message/messages/unread-count` 接口，供前端 sidebar 未读数徽章使用（当前缺项）
4. 若后续需要 Dubbo 跨域调用，在 `MessageRpcApi` 补全 `listUnreadCount(receiverId)` 等方法（当前为空预留）
