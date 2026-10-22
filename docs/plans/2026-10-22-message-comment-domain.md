# 需求分析单：消息/评论域（message/comment）

**日期**：2026-10-22  
**状态**：等待用户确认（P0 闸门，确认后方可派 dev/itest 实现任务）  
**主导端**：backend-dev（后端）+ frontend-dev（前端）

---

## 1. 改动范围推断

### 1.1 后端（`backend/`）

新建业务域 `domains/message`，沿用现有五层六边形架构 + MyBatis-Plus + Liquibase 口径（参考 `domains/auth`、`domains/tag`）。

| 层级 | 路径 | 职责 |
|---|---|---|
| api | `domains/message/api/src/main/java/com/drizzlepal/domains/message/api/service/MessageApiService.java` | Dubbo 门面，对外暴露消息/评论能力 |
| application | `domains/message/application/src/main/java/.../service/*ServiceImpl.java` | 应用服务，聚合根编排、DO↔Cmd/Resp 转换 |
| domain | `domains/message/domain/src/main/java/.../domain/` | 聚合根（Message、Comment）、值对象、领域端口 |
| infrastructure | `domains/message/infrastructure/src/main/java/.../infrastructure/` | DO（继承 BaseAuditDO）、Repository、Mapper、MyBatis-Plus 配置、Dubbo 服务实现、微服务入口 |
| bootstrap | `domains/message/bootstrap/src/main/java/.../bootstrap/MessageApplication.java` | Spring Boot 入口 |

**新增表**（PostgreSQL，schema `message`，当前 Schema 由 `currentSchema=message` 承载）：

| 表 | 主键 | 关键字段 | 备注 |
|---|---|---|---|
| `messages` | `id` (String) | `receiver_id`, `sender_id`, `content`, `type`, `read_status`, `related_id`, `created_by/updated_by/deleted_by/deleted_at` | 站内消息 |
| `comments` | `id` (String) | `target_type`, `target_id`, `author_id`, `parent_id`, `content`, `like_count`, `status`, `created_by/...` | 内容评论（支持嵌套回复） |

**API 端点（前缀 `/api/message/`）**

| 方法 | 路径 | 用途 | 前端消费方 |
|---|---|---|---|
| GET | `/api/message/messages` | 分页查询我的消息 | MessageList |
| POST | `/api/message/messages/{id}/read` | 标单条已读 | MessageList |
| POST | `/api/message/messages/read-all` | 标全部已读 | MessageList |
| GET | `/api/message/comments` | 按 target 查评论列表（分页+嵌套） | CommentThread |
| POST | `/api/message/comments` | 发表评论/回复 | CommentThread |
| DELETE | `/api/message/comments/{id}` | 删除自己发的评论 | CommentThread |

**无新增第三方依赖**，复用 `domains/commons/*`、`domains/common/domain`、`TokenContextProvider`、`GlobalExceptionHandler`。

### 1.2 前端（`frontend/`）

新增两个公共组件：

| 组件 | 落位 | 类型 | 职责 |
|---|---|---|---|
| `CommentThread` | `packages/ui/src/components/comment-thread.tsx` | 通用 UI 原语 | 评论列表 + 发表/回复 + 删除，嵌入任意内容下方 |
| `MessageList` | `apps/web/components/message-list.tsx` | App 级业务组件 | 我的站内消息列表 + 标已读/全部已读 |

**API 调用方式**：沿用现有 Server Actions + `serverFetch` 模式（`apps/web/lib/server/fetch.ts`），新增 `apps/web/lib/message-api.ts`，不新增 `app/api/<domain>` BFF 路由，客户端不直接 axios。

**路由**：新增页面 `/messages`（消息中心），在 `apps/web/app/(dashboard)/messages/` 下；评论组件嵌入现有内容页（如 `/contents/*`）可复用。

---

## 2. 环境影响面

| 环境 | 要求 | 就绪方式 |
|---|---|---|
| 数据库 | PostgreSQL 15450（haproxy RW），schema `message` | 已就绪（dev 集群运行），由 infra 子代理探活 `status dev-postgres` |
| 后端容器 | `domains/message` 微服务 bootstrap 容器 | 新增，需 infra 拉起/重启验证 |
| 前端 | Next.js dev server（pnpm） | 本地 `mise exec -- pnpm --filter web dev` |
| 注册/配置 | Nacos 18948/18951/18954，.env 变量 | 已就绪，新增 `GATEWAY_BASE_URL` 等已有变量复用 |
| 仓库 | gitea-backend / gitea-frontend `main` 分支 | 已就绪，子树同步由 release 子代理 |

---

## 3. 验收标准（怎样算"做完了"）

### 后端
1. `domains/message` 五层模块全部编译通过（`mise exec -- mvn ... package -DskipTests`，BUILD SUCCESS）。
2. 新增 `messages`、`comments` 两张表，Liquibase changelog 三文件（master/schema/seed）位于 `db/changelog/message/`，能对 PostgreSQL 执行 `update`。
3. 消息/评论 CRUD 接口在后端测试套件中至少各有一条 JUnit 用例（`src/test/java/**`），`mvn test` 绿灯。
4. `checkstyle:check` 无新增违规（复用 `backend/settings/checkstyle.xml`）。

### 前端
1. `CommentThread` / `MessageList` 组件在 `apps/web` 中能被 TypeScript 编译通过（`pnpm --filter web build` 或 `tsc --noEmit`）。
2. 组件可渲染，评论发表/删除、消息标已读等交互走 Server Action，开发环境可与后端接口联调（`http://127.0.0.1:9005` 或配置的 `GATEWAY_BASE_URL`）。
3. `pnpm lint`（turbo lint）无新增违规（Tailwind v4 `rem` 单位、`cn()` 工具、`"use client"` 指令符合规范）。

### 全链路
4. `itest` 执行完备性审查 pass：每个新接口/字段在测试代码文件中有断言覆盖（JUnit / Vitest / Playwright / pytest），curl/手工验证不算覆盖。
5. `reviewer` P1/P2 pass（契约稿 ↔ 双端代码交叉核对，评审报告落 `docs/reviews/`）。
6. 由 reviewer `git add`+`git commit`（P2 pass 后），主会话 `git push origin main`。

---

## 4. 开发/发布链预期（供参考，不在此次确认中执行）

```
P0 需求分析（本单，等待确认)
→ P1 reviewer 契约评审（docs/ 接口契约稿）
→ backend-dev + frontend-dev 并行实现
→ P2 reviewer 代码+规范审查（pass 后 reviewer commit）
→ P3 itest 完备性审查+集成测试（docs/tests/ 报告）
→ 主会话 git push origin main
→ release 子树同步（backend→gitea-backend, frontend→gitea-frontend）
→ jenkins release/deploy job
```

---

**请确认**：以上需求分析单是否准确？确认后我将派 `backend-dev` + `frontend-dev` 并行进入实现阶段，并按 P1→P2→P3 强制闸门推进。
