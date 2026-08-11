---
name: backend-api
description: 对接后端接口、查阅接口文档、拉取 OpenAPI/Swagger、编写 serverFetch 调用。Use when the user asks to 对接接口, 看接口文档, 接口有更新, 拉 openapi/swagger, integrate a backend API, or when writing/modifying "use server" API modules (lib/*-api.ts) and their models. Covers the gateway doc URLs and the exact frontend→backend invocation contract.
---

# Backend API Integration (drizzlepal)

前端 `apps/web` 对接后端 gateway（Spring Cloud，多域微服务）。所有后端调用都走
`serverFetch`（服务端，"use server"），**不允许**在浏览器端用 axios 直连业务接口。

## 1. 接口文档地址（经 gateway 代理，`http://localhost:8088`）

每个域的 Swagger UI + OpenAPI JSON 地址印在后端启动日志里，格式固定：

| 域 | Swagger UI | OpenAPI JSON |
| --- | --- | --- |
| auth | `http://localhost:8088/docs/auth/swagger-ui/index.html` | `http://localhost:8088/docs/auth/v3/api-docs/auth` |
| tag | `http://localhost:8088/docs/tag/swagger-ui/index.html` | `http://localhost:8088/docs/tag/v3/api-docs/tag` |
| schedule | `http://localhost:8088/docs/schedule/swagger-ui/index.html` | `http://localhost:8088/docs/schedule/v3/api-docs/schedule` |

拉最新契约（比看 Swagger UI 快且可脚本化）：

```bash
curl -s "http://localhost:8088/docs/schedule/v3/api-docs/schedule" -o /tmp/opencode/schedule-openapi.json
# 无 python/jq 时用 node 解析：
node -e "const d=JSON.parse(require('fs').readFileSync('/tmp/opencode/schedule-openapi.json','utf8'));for(const[p,ms]of Object.entries(d.paths))for(const[m,o]of Object.entries(ms))if(['get','post','put','delete','patch'].includes(m))console.log(m.toUpperCase().padEnd(7),p,o.summary||'')"
```

## 2. 调用逻辑（前端 → 后端）

### 数据链路
```
管理页 Server Component (page.tsx)
  → "use server" API 模块 (lib/{admin,schedule,tag}-api.ts)
    → serverFetch() 读 httpOnly cookie 里的 token
      → 直连后端 gateway (http://127.0.0.1:8088)
    → 数据经 props 下传给纯展示的客户端 shell (components/*-client.tsx)
```
- 浏览器端只通过 Server Action 调 `lib/*-api.ts`；不直接 fetch 后端。
- 客户端 JS 只接触非敏感 user 数据；access/refresh token 存 httpOnly cookie
  （`drizzlepal_access_token` / `drizzlepal_refresh_token`），见 `lib/server/session.ts`。

### `serverFetch`（`apps/web/lib/server/fetch.ts`）
签名：`serverFetch<T>(path, { method?, body?, token?, timeoutMs? })`。

路径 → 后端 URL 映射（`resolveBackendUrl`）：

| 传入 path | 落到后端 |
| --- | --- |
| `/api/*` | `{BACKEND_BASE}/api/*` |
| `/admin/*` | `{BACKEND_BASE}/api/admin/<去掉/admin/ 后的部分>` |
| `/auth/*` | `{BACKEND_BASE}/api/auth/<去掉/auth/ 后的部分>` |
| `/schedules` 或 `/schedules/*` | `{BACKEND_BASE}/api/schedules<去掉 /schedules 后的部分>`（⚠️ 不带 id 的 `/schedules` 必须精确匹配，否则会落到 `{BASE}/schedules` 404） |
| `/tags/*`、`/tag-categories/*` | `{BACKEND_BASE}/tag/...`（旧路径，已基本被 `/admin/*` 取代） |
| 其它 | `{BACKEND_BASE}{path}`（兜底，通常是 bug） |

- `BACKEND_BASE` = `GATEWAY_BASE_URL` || `NEXT_PUBLIC_GATEWAY_BASE_URL` || `http://127.0.0.1:8088`。
- 默认自动带 `Authorization: Bearer <accessToken>`（从 cookie 读）；公开接口（login/refresh）传 `token: null`。
- 固定加 `Content-Type: application/json`、`cache: "no-store"`，默认 15s 超时。

### 响应与错误处理
- 后端成功响应可能是裸 JSON，也可能包 `{ success, data }` 信封：`serverFetch` 检测到 `success` 字段时解包 `.data` 返回。
- `success: false` 或 HTTP 非 2xx → 抛 `ApiError(message, status)`（`lib/errors.ts`）。
- 业务错误返回形如 `{ code, type, message }`（如 `INVALID_REQUEST_BODY`、`CurrentUserNotFound`、`TYPE_MISMATCH`），message 会进 ApiError；页面用 `getErrorMessage(error, fallback)` 取文案。

### 日期时间格式（重要）
- 后端字段是 LocalDateTime，期望 **ISO-8601 `yyyy-MM-ddTHH:mm:ss`**（`T` 分隔，无时区）。
- 用 `apps/web/app/(dashboard)/schedules/components/date-utils.ts` 的 `toBackendDateTime(date)` 生成；查询参数（startTime/endTime）也是同一格式。
- 传 `yyyy-MM-dd HH:mm:ss`（空格分隔）会直接 `TYPE_MISMATCH` / `请求体解析失败`。

### 认证 / 登录
- 浏览器登录走 Next 代理：`POST /api/session/login`（body `{username,password}`）→ 后端
  `POST /api/auth/login`（`token: null`）返回 `AuthTokenResponse`（`accessToken`/`refreshToken`/`userId`/`sessionId`），token 写入 httpOnly cookie。
- `POST /api/session/refresh`（body `{refreshToken}`）、`POST /api/session/logout` 同理。
- 演示账号：`admin / Admin@123456`。
- 个人日程接口（`/schedules`）读当前登录用户 token，无有效 token 返回 `CurrentUserNotFound`。

### 分页 / 查询参数约定
- 分页接口统一 `page`/`size`，响应 `{ records | data, total, page, size }`。
- 后端分页页号从 **1** 开始；URL 里 `page=1`/`size=20` 不写入 URL（客户端 `updateParams` 处理）。
- 管理页搜索：`keyword` 400ms 防抖 + `router.replace` + `startTransition`；写操作成功后 `router.refresh()`。

## 3. 各域端点清单（从 OpenAPI 生成，后端可能更新——以实际拉取为准）

### auth（`lib/admin-api.ts`、`lib/auth-api.ts`）
- `POST /api/auth/login` 用户登录（返回 token）
- `POST /api/auth/refresh` / `POST /api/auth/logout` / `POST /api/auth/logout-all`
- `GET|POST /api/admin/users`、`GET|PUT|DELETE /api/admin/users/{id}`
- `GET|POST /api/admin/roles`、`GET|PUT|DELETE /api/admin/roles/{id}`、`GET /api/admin/roles/all`
- `GET|POST /api/admin/permissions`、`GET|PUT|DELETE /api/admin/permissions/{id}`、`GET /api/admin/permissions/all`
- `GET|POST /api/admin/resources`、`GET|PUT|DELETE /api/admin/resources/{id}`、`GET /api/admin/resources/all`
- `GET|POST /api/admin/organizations`、`GET|PUT|DELETE /api/admin/organizations/{id}`、`GET /api/admin/organizations/tree`

### tag（`lib/tag-api.ts`）
- `GET|POST /api/admin/tag-categories`、`GET|PUT|DELETE /api/admin/tag-categories/{id}`、`GET /api/admin/tag-categories/tree`
- `GET|POST /api/admin/tags`、`GET|PUT|DELETE /api/admin/tags/{id}`（分页查询支持 `keyword`、`categoryId`；`TagResponse.color` 形如 `rgba(161, 88, 245, 1)`）

### schedule（`lib/schedule-api.ts`）
- 个人日程（带当前用户 token）：
  - `POST /api/schedules` 创建、`PUT /api/schedules/{id}` 更新、`DELETE /api/schedules/{id}` 删除、`GET /api/schedules/{id}` 详情、`GET /api/schedules` 按 `startTime`/`endTime` 范围查
- 日程管理（admin）：
  - `GET /api/admin/schedules` 分页（`page`/`size`/`keyword`/`ownerId`/`startTime`/`endTime`）、`GET /api/admin/schedules/{id}` 详情、`DELETE /api/admin/schedules/{id}` 删除
- ⚠️ 日程无 admin 级创建/更新接口；增改走个人日程接口。
- 创建/更新请求体（`ScheduleCreateRequest`/`ScheduleUpdateRequest`）必填 `title`/`startTime`/`endTime`，可选 `description`/`allDay`/`location`/`priority`(`LOW|MEDIUM|HIGH`)/`status`(`PENDING|IN_PROGRESS|COMPLETED|CANCELLED`)/`tagIds`。
- `ScheduleResponse.tags` 返回 `ScheduleTagResponse[]`（`id`/`name`/`categoryId`/`color`）。

## 4. 对接新接口的标准步骤

1. `curl` 拉对应域 OpenAPI JSON（见第 1 节），用 node 打印端点/字段，**逐字段对比前端现有调用是否还匹配**（新增/改名/删字段都算破坏性变化）。
2. 更新模型：`apps/web/lib/models/<domain>.model.ts`（类型字段与后端契约对齐；响应里的新对象建新 interface，请求里新增的字段加进 Payload）。
3. 更新/新增 `"use server"` 模块 `apps/web/lib/<domain>-api.ts`：一律用 `serverFetch` + `toQueryString`，遵守第 2 节映射与信封规则。
4. 页面接入：Server Component 读 `searchParams` 取数 → props 下传 → 客户端 shell 管 URL 状态与写操作。
5. 验证：
   - `mise exec -- pnpm --filter web typecheck && mise exec -- pnpm lint && mise exec -- pnpm build`
   - 浏览器冒烟（dev server `http://127.0.0.1:3000`，登录 admin）覆盖列表/新建/编辑/删除；临时脚本放 `apps/web/` 下用完后删除。
