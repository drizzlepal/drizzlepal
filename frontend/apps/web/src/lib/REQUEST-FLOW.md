# 请求链路说明

本文说明 Web 应用里**所有请求分别经过 `src/lib/` 下哪些文件夹**。目录与文件职责索引见 [README.md](./README.md)。

一共有 4 条链路：1 条 BFF 统一链路（浏览器 + 服务端组件都走），3 条按 URL 前缀分发的链路（会话、公开分享、网关兜底）。所有链路的出网口都是同一个后端网关（默认 `http://127.0.0.1:9005`）。

## 全链路总览

```mermaid
flowchart TD
    subgraph Browser["浏览器"]
        Comp["页面 / 组件（客户端组件）"]
        Entry["client/apis/*-api.ts<br/>16 个业务域入口"]
        Canvas["canvas-api.ts<br/>（16 个入口中唯一不走 BFF 的）"]
        FWA["client/fetch-with-auth-refresh.ts<br/>401 自动刷新"]
    end

    subgraph Server["服务端（RSC 页面 / Server Action）"]
        SComp["页面 / 组件（服务端组件）"]
        SEntry["client/apis/*-api.ts<br/>与浏览器相同的入口"]
    end

    Comp -->|"调用"| Entry
    SComp -->|"调用"| SEntry
    Canvas --> FWA

    Branch{"client/api-client.ts<br/>始终走 HTTP"}
    Entry --> Branch
    SEntry --> Branch

    Branch -->|"浏览器：fetch + credentials<br/>utils/rpc-codec.ts 编码参数"| BFFReq["POST /api/bff/&#123;scope&#125;/&#123;method&#125;"]
    Branch -->|"服务端：fetch + 手动注入<br/>Authorization / 追踪头"| BFFReq

    subgraph Edge["浏览器专用：src/proxy.ts（边缘中间件）"]
        Trace["traceId 注入、匿名访客放行、token 过期预检<br/>鉴权核心：server/session/proxy-auth-core.ts"]
    end

    BFFReq -->|"浏览器请求先经过"| Edge
    Edge -->|"再到 Route Handler"| Route
    BFFReq -->|"服务端请求直接命中<br/>（不经过 middleware）"| Route

    FWA -->|"canvas-api 等非 BFF 路径<br/>浏览器先经过 proxy"| Edge
    FWA -->|"服务端直接命中 Route Handler"| Route
    SessReq["/api/session/**<br/>登录/刷新/登出/info/外观"] --> Edge
    SessReq -->|"服务端直接命中"| Route
    ShareReq["/api/public/share/[token]"] --> Edge
    ShareReq -->|"服务端直接命中"| Route

    subgraph Route["唯一 Route Handler：src/app/api/[...path]/route.ts"]
        Log["AbstractRouteHandler<br/>计时 + 单条 JSONL 日志"]
        Dispatch["server/http/api-dispatch.ts<br/>策略顺序：session → bff → public-share → gateway-proxy"]
    end

    Route --> Log --> Dispatch

    Dispatch --> S1["strategies/session.ts"]
    Dispatch --> S2["strategies/bff.ts"]
    Dispatch --> S3["strategies/public-share.ts"]
    Dispatch --> S5["strategies/gateway-proxy.ts<br/>（兜底其余 /api/**）"]

    subgraph ServerApi["server/api/"]
        Actions["api-actions.ts<br/>Server Action 中间件、错误序列化"]
        Reg["api-registry.ts<br/>scope → 实现映射"]
        Domains["domains/*-api.ts<br/>14 个业务域服务端实现"]
    end

    S2 --> Actions
    Actions --> Reg --> Domains

    S1 -->|"cookie 读写、外观会话、品牌图标上传"| Sess["server/session/*<br/>server/assets/branding-assets.ts"]
    S5 --> BP["server/http/backend-proxy.ts<br/>注入 authorization / x-device-id 等"]

    SF["server/http/fetch.ts<br/>serverFetch（读 httpOnly cookie token）"]
    Domains --> SF
    Sess --> SF
    S3 --> SF
    BP --> GW["后端网关 :9005"]
    SF --> GW
```

## 链路 1：BFF 统一链路（浏览器 + 服务端组件）

16 个业务域入口中的 15 个走这条链路（canvas 除外）。**浏览器和服务端组件（RSC / Server Action）都走同一条 HTTP 链路**，通过 `fetch("/api/bff/{scope}/{method}")` 命中 Route Handler，不再有服务端进程内直调。

| 环节 | 文件 | 职责 |
|------|------|------|
| 1. 调用入口 | `client/apis/*-api.ts` | 业务域 API 入口（admin/tag/content/message 等），由 `createServerApiClient` 生成，页面/组件只 import 这里 |
| 2. 跨端代理 | `client/api-client.ts` | 浏览器与服务端均把调用编码为 `POST /api/bff/{scope}/{method}`；服务端从 httpOnly Cookie 读取 access token，注入 `Authorization` 及 `x-trace-id`、`x-device-id`、`user-agent` 等追踪头 |
| 3. 参数编码 | `utils/rpc-codec.ts` | 请求参数编解码（JSON 与 multipart 文件），错误信封还原为 `ApiError` |
| 4. 边缘代理 | `src/proxy.ts`（项目根 `src/`，非 lib 内） | **仅浏览器请求经过** Next.js middleware：注入 `x-trace-id`、匿名访客菜单资源码放行、token 过期预检；鉴权核心在 `server/session/proxy-auth-core.ts`。**服务端组件的 `fetch` 不会经过此 middleware，直接命中 Route Handler。** |
| 5. 统一入口 | `src/app/api/[...path]/route.ts` | 唯一 Route Handler，`AbstractRouteHandler` 计时并输出单条 JSONL 日志 |
| 6. 分发 | `server/http/api-dispatch.ts` | 按策略顺序匹配 URL：session → bff → public-share → gateway-proxy |
| 7. BFF 策略 | `server/http/strategies/bff.ts` | 解析 `{scope}/{method}`，调用 `invokeServerApi` |
| 8. 中间件 | `server/api/api-actions.ts` | 统一捕获异常并序列化为 `SerializedApiError` 信封 |
| 9. 注册表 | `server/api/api-registry.ts` | scope（如 `"tag"`）→ 服务端实现的映射 |
| 10. 域实现 | `server/api/domains/*-api.ts` | 14 个业务域的服务端实现（工具图标上传用 `server/assets/tool-assets.ts`） |
| 11. 出网 | `server/http/fetch.ts`（`serverFetch`） | 读 httpOnly cookie 中的访问令牌，直连网关，解析错误 |
| 12. 后端 | 网关 `:9005` | Spring Cloud Gateway 及下游微服务 |

## 链路 2：会话请求 `/api/session/**`

登录、令牌刷新、登出、权限信息、外观设置。触发方包括登录表单、`client/fetch-with-auth-refresh.ts`（401 自动 POST `/api/session/refresh`）、`client/session-auth-info.ts`（GET `/api/session/info`）。

| 环节 | 文件 | 职责 |
|------|------|------|
| 1~5 | 浏览器 → `src/proxy.ts` → `route.ts` → `api-dispatch.ts` | 与链路 1 相同 |
| 6. 会话策略 | `server/http/strategies/session.ts` | 路由表：`login` / `refresh` / `logout` / `logout-all` / `info` / `appearance`（GET/PUT）/ `appearance/upload`（POST） |
| 7. 会话支撑 | `server/session/session.ts`、`server/session/appearance-session.ts` | 服务端 Cookie（令牌读写、外观偏好同步） |
| 8. 资源 | `server/assets/branding-assets.ts` | 品牌图标上传、保存内容附件并解析直链（仅本链路使用） |
| 9. 出网 | `server/http/fetch.ts` 或 `server/http/backend-proxy.ts` | 到网关 `:9005` |

## 链路 3：公开分享 `/api/public/share/[token]`

匿名访客免登录读取分享内容。`src/proxy.ts` 按「匿名访客」角色授予的资源码放行页面与接口。

| 环节 | 文件 | 职责 |
|------|------|------|
| 1~5 | 浏览器 → `src/proxy.ts` → `route.ts` → `api-dispatch.ts` | 与链路 1 相同 |
| 6. 分享策略 | `server/http/strategies/public-share.ts` | 校验 token、读取分享内容 |
| 7. 出网 | `server/http/fetch.ts` | 到网关 `:9005` |

## 链路 4：网关兜底代理（其余全部 `/api/**`）

不匹配上述前缀的一切 `/api/*` 请求原样转发到网关。典型流量：共享画布 `/api/canvases/shared`（`canvas-api.ts` 是 16 个域入口中唯一不走 BFF 的，经 `client/fetch-with-auth-refresh.ts` 直达本链路）、内容附件 raw（`<img src="/api/contents/.../raw">`）等。

| 环节 | 文件 | 职责 |
|------|------|------|
| 1~5 | 浏览器 → `src/proxy.ts` → `route.ts` → `api-dispatch.ts` | 与链路 1 相同 |
| 6. 兜底策略 | `server/http/strategies/gateway-proxy.ts` | 匹配全部 `/api/**`，全方法转发 |
| 7. 后端代理 | `server/http/backend-proxy.ts` | 透传请求并注入 `authorization`（httpOnly cookie 令牌）、`x-device-id`、`x-device-fingerprint`、`user-agent`、trace 头 |
| 8. 后端 | 网关 `:9005` | — |

## 横切关注点

| 关注点 | 文件 | 说明 |
|--------|------|------|
| 统一日志 | `server/http/abstract-route-handler.ts` + `server/logging/file-logger.ts` | 每请求一条 JSONL（`time/level/scope/method/path/status/durationMs/traceId`），控制台与 `<API_LOG_DIR>/<scope>/<level>.log` 双写；`scope` 即链路标识：`session` / `bff` / `public-share` / `gateway-proxy` |
| 401 自动刷新 | `client/fetch-with-auth-refresh.ts` | 浏览器请求收到 401 时，先走链路 2 刷新令牌再重试原请求（含并发去重）。服务端组件不自动刷新，由 Route Handler 返回 401 给调用方处理 |
| 设备指纹 | `client/device-fingerprint.ts` | 浏览器生成设备指纹，链路 4/登录时经头传给后端 |
| 边缘鉴权核心 | `server/session/proxy-auth-core.ts` | `src/proxy.ts` 的运行时无 `next/headers`，故把 token 判定/刷新做成 runtime-agnostic 模块 |

## 速查表

| 请求 | 策略（`server/http/strategies/`） | 最终出网 |
|------|-----------------------------------|----------|
| `POST /api/bff/{scope}/{method}` | `bff.ts` → `server/api/*` | `serverFetch` |
| `/api/session/**` | `session.ts` | `serverFetch` / `backend-proxy` |
| `/api/public/share/**` | `public-share.ts` | `serverFetch` |
| 其余 `/api/**`（含 `/api/canvases/**`） | `gateway-proxy.ts` | `backend-proxy` |
| 页面路由（非 `/api`） | 不进 Route Handler，仅过 `src/proxy.ts` | — |
