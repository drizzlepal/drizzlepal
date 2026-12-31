# `src/lib/` 目录说明

> 全部请求的链路走向（哪条请求经过哪个文件夹）见 [REQUEST-FLOW.md](./REQUEST-FLOW.md)。

本目录按技术职责组织，打开任意文件夹即可判断其中代码的归属：

- `models/`：模型与类型定义
- `client/`：浏览器消费的 API 调用入口与客户端能力
- `server/`：服务端请求与运行时逻辑
- `utils/`：跨端通用工具与纯函数
- `data/`：静态数据

## 目录树

```text
lib/
├── README.md
├── models/
│   ├── appearance.ts
│   ├── article-card.ts
│   ├── canvas-model.ts
│   ├── medgo.model.ts
│   ├── tag-filter.ts
│   └── top-nav.ts
├── client/
│   ├── api-client.ts
│   ├── fetch-with-auth-refresh.ts
│   ├── session-auth-info.ts
│   ├── device-fingerprint.ts
│   └── apis/
│       ├── admin-api.ts
│       ├── agentic-api.ts
│       ├── audit-api.ts
│       ├── canvas-api.ts
│       ├── content-api.ts
│       ├── medgo-api.ts
│       ├── message-api.ts
│       ├── port-api.ts
│       ├── profile-api.ts
│       ├── resume-api.ts
│       ├── schedule-api.ts
│       ├── settings-api.ts
│       ├── system-backup-api.ts
│       ├── tag-api.ts
│       ├── tag-picker-api.ts
│       └── tool-api.ts
├── server/
│   ├── api/
│   │   ├── api-actions.ts
│   │   ├── api-action-types.ts
│   │   ├── api-registry.ts
│   │   └── domains/
│   │       ├── admin-api.ts
│   │       ├── agentic-api.ts
│   │       ├── audit-api.ts
│   │       ├── content-api.ts
│   │       ├── medgo-api.ts
│   │       ├── message-api.ts
│   │       ├── port-api.ts
│   │       ├── profile-api.ts
│   │       ├── resume-api.ts
│   │       ├── schedule-api.ts
│   │       ├── settings-api.ts
│   │       ├── system-backup-api.ts
│   │       ├── tag-api.ts
│   │       └── tool-api.ts
│   ├── assets/
│   │   ├── branding-assets.ts
│   │   └── tool-assets.ts
│   ├── http/
│   │   ├── abstract-route-handler.ts
│   │   ├── api-dispatch.ts
│   │   ├── backend-proxy.ts
│   │   ├── fetch.ts
│   │   └── strategies/
│   │       ├── types.ts
│   │       ├── bff.ts
│   │       ├── gateway-proxy.ts
│   │       ├── public-share.ts
│   │       └── session.ts
│   ├── logging/
│   │   └── file-logger.ts
│   └── session/
│       ├── appearance-session.ts
│       └── session.ts
├── utils/
│   ├── rpc-codec.ts
│   └── share-url.ts
└── data/
    └── blog-data.ts
```

## `models/`：模型与类型定义

| 文件 | 职责 |
|------|------|
| `appearance.ts` | 主题/外观相关类型、常量、默认值与纯函数（缩放、品牌、明暗主题变量计算等） |
| `article-card.ts` | 文章卡片、标签云、高亮片段的视图模型及内容映射函数 |
| `canvas-model.ts` | 无限画布数据结构、reducer、视口/缩放/命中检测等纯函数 |
| `medgo.model.ts` | 医院挂号领域（科室、医生、号源、挂号单）的 DTO 与类型定义 |
| `tag-filter.ts` | 标签筛选树节点模型、筛选 key 与树勾选状态计算纯函数 |
| `top-nav.ts` | 顶部导航项类型、导航配置数据与可见性过滤函数 |

## `client/`：浏览器客户端请求与客户端能力

| 文件 | 职责 |
|------|------|
| `api-client.ts` | 跨端 API 调用代理：浏览器与服务端均经 `/api/bff` → Route Handler 请求，统一走拦截链路 |
| `fetch-with-auth-refresh.ts` | 客户端 `fetch` 封装：401 时自动调用刷新接口并重试原请求 |
| `session-auth-info.ts` | 浏览器请求当前会话权限信息（`/api/session/info`） |
| `device-fingerprint.ts` | 浏览器设备指纹生成，用于设备标识与登录会话绑定 |
| `apis/*.ts` | 16 个业务域的 API 调用入口，供页面/组件调用；浏览器侧走 BFF，服务端可直调 |

`apis/` 各文件对应业务域：

| 文件 | 业务域 |
|------|--------|
| `admin-api.ts` | 后台管理：用户、角色、权限、资源 |
| `agentic-api.ts` | Agentic：供应商、会话、消息 |
| `audit-api.ts` | 审计日志、运行时日志、统计 |
| `canvas-api.ts` | 共享无限画布及资源上传（浏览器直连） |
| `content-api.ts` | 内容、附件、分享、版本 |
| `medgo-api.ts` | 医院挂号管理 |
| `message-api.ts` | 站内消息、评论、通知偏好 |
| `port-api.ts` | Port 管理 |
| `profile-api.ts` | 个人中心：资料、密码、会话、头像 |
| `resume-api.ts` | 简历、技能、项目、模板、知识库 |
| `schedule-api.ts` | 日程管理 |
| `settings-api.ts` | 系统/用户设置 |
| `system-backup-api.ts` | 系统备份与恢复 |
| `tag-api.ts` | 标签与标签分类 |
| `tag-picker-api.ts` | 公共标签选择器 API 适配 |
| `tool-api.ts` | 工具管理、工具执行与图标上传 |

## `server/`：服务端请求与运行时逻辑

### `server/api/`

| 文件 | 职责 |
|------|------|
| `api-actions.ts` | 集中式 Server Action 中间件：统一捕获、序列化错误 |
| `api-action-types.ts` | Server Action 跨边界传输的结果/错误类型 |
| `api-registry.ts` | 全部服务端 API 实现的注册表 |
| `domains/*.ts` | 14 个业务域的服务端 API 实现（调用下游服务并处理参数/错误） |

`domains/` 各文件对应业务域与 `client/apis/` 对齐：`admin`、`agentic`、`audit`、`content`、`medgo`、`message`、`port`、`profile`、`resume`、`schedule`、`settings`、`system-backup`、`tag`、`tool`（`canvas-api` 为浏览器直连，无服务端实现）。

### `server/http/`

| 文件 | 职责 |
|------|------|
| `abstract-route-handler.ts` | Route Handler 与各策略共用的抽象基类：计时、traceId、统一日志与异常兜底 |
| `api-dispatch.ts` | 统一 `/api/*` 分发器：按策略顺序匹配并交给对应策略 |
| `backend-proxy.ts` | 转发到后端网关，注入访问令牌、设备指纹、trace 等头 |
| `fetch.ts` | 服务端 `serverFetch`：读取 Cookie 令牌、调用网关、解析错误 |
| `strategies/types.ts` | 策略共享类型、HTTP 方法常量及 404/405 响应辅助函数 |
| `strategies/bff.ts` | BFF 策略：`/api/bff/[scope]/[method]` 调用服务端 API |
| `strategies/gateway-proxy.ts` | 通用网关代理策略：兜底转发 `/api/*` |
| `strategies/public-share.ts` | 公开分享策略：`/api/public/share/[token]` |
| `strategies/session.ts` | 会话策略：登录、刷新、登出、权限信息、外观设置等 |

### `server/assets/`

| 文件 | 职责 |
|------|------|
| `branding-assets.ts` | 品牌图标上传、保存内容附件并解析为预签名直链 |
| `tool-assets.ts` | 工具图标上传、缓存与预签名直链解析 |

### `server/logging/`

| 文件 | 职责 |
|------|------|
| `file-logger.ts` | 按 `scope` 分目录、按级别分文件的 JSONL 日志落盘，同时按级别输出控制台 |

### `server/session/`

| 文件 | 职责 |
|------|------|
| `session.ts` | 服务端会话 Cookie 名称、选项、读写访问令牌等辅助函数 |
| `appearance-session.ts` | 外观设置 Cookie 与服务端外观设置同步逻辑 |

## `utils/`：通用工具与纯函数

| 文件 | 职责 |
|------|------|
| `rpc-codec.ts` | 浏览器与 Route Handler 之间的 RPC 参数编解码，支持 JSON 与 multipart 文件参数 |
| `share-url.ts` | 将分享链接统一为当前站点同源地址 |

## `data/`：静态数据

| 文件 | 职责 |
|------|------|
| `blog-data.ts` | 博客静态文章数据、作者信息、日期格式化与按 slug 查询函数 |
