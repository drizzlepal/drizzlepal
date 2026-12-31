<div align="center">

# 🖥️ DrizzlePal Frontend

**pnpm workspaces + Turborepo 前端 monorepo**

[![pnpm](https://img.shields.io/badge/pnpm-10.4.1-f69220?logo=pnpm&logoColor=white)]()
[![Next.js](https://img.shields.io/badge/Next.js-16-000000?logo=nextdotjs&logoColor=white)]()
[![Taro](https://img.shields.io/badge/Taro-4-2f9e44)]()
[![React](https://img.shields.io/badge/React-19-61dafb?logo=react&logoColor=white)]()
[![Tailwind](https://img.shields.io/badge/Tailwind-v4-38bdf8?logo=tailwindcss&logoColor=white)]()

</div>

> 工程规范详见根目录 [AGENTS.md](../AGENTS.md)。

---

## 📖 目录

- [架构总览](#-架构总览)
- [应用](#-应用apps)
- [共享包](#-共享包packages)
- [数据流向](#-数据流向)
- [常用命令](#-常用命令)
- [CI 阶段](#-ci-阶段)
- [要点](#-要点)

---

## 🏗️ 架构总览

```mermaid
flowchart TB
    subgraph Apps["apps（可部署应用）"]
        WEB["web<br/>Next.js 16 管理端"]
        MEDGO["med-go<br/>Taro 小程序"]
        UIDOCS["ui-docs<br/>MDX 文档站"]
        AGENT["agent<br/>Nuxt 3 智能体"]
    end

    subgraph Packages["packages（共享能力）"]
        UI["ui<br/>Radix + Tailwind v4"]
        TAROUI["taro-ui<br/>小程序组件"]
        BIZ["business-ui<br/>业务组件"]
        COMMONS["commons<br/>共享工具"]
        DOMAINS["domains/*<br/>领域 API/模型"]
        CONF["eslint-config / typescript-config"]
    end

    WEB --> UI & BIZ & COMMONS & DOMAINS
    MEDGO --> TAROUI & BIZ & COMMONS & DOMAINS
    UIDOCS --> UI
    AGENT --> COMMONS
    Apps --> CONF
```

- **构建编排**：Turborepo（`turbo.json`），`build` 依赖 `^build`，`dev` 不缓存。
- **源码直引**：`@workspace/ui/*`、`@workspace/domains-*` 直接引用 `src`，**免构建**（Vitest 别名 `@workspace/*` → `packages/*/src`）。
- **包管理**：pnpm 10.4.1（mise 管理），Node ≥ 20.9（`apps/web` 锁定 22.x）。

---

## 📦 应用（apps）

| 应用 | 说明 | 命令 |
|------|------|------|
| [`apps/web`](apps/web) | Next.js 16 管理端（认证/标签/日程/内容/工作流/挂号管理），端口 3000 / 测试 10003 | `pnpm --filter web dev` / `build` / `lint` / `typecheck` / `test` / `e2e` |
| [`apps/ui-docs`](apps/ui-docs) | `@workspace/ui` 组件文档站（MDX + Playground），端口 3001 | `pnpm --filter ui-docs dev` |
| [`apps/med-go`](apps/med-go) | 医院挂号小程序（Taro 4 + React 18，微信小程序/H5） | `pnpm --filter med-go dev:weapp` / `build:weapp` / `build` |
| [`apps/agent`](apps/agent) | 基于 Nuxt 3 SSR + PI Agent 的独立文件工作区智能体 | `pnpm --filter agent dev` |

---

## 🧩 共享包（packages）

| 包 | 内容 |
|----|------|
| [`packages/ui`](packages/ui) | 通用 UI 组件（Radix + Tailwind v4 + cva，`@workspace/ui/*` 源码直引免构建） |
| [`packages/taro-ui`](packages/taro-ui) | 小程序端通用组件（`@workspace/taro-ui`） |
| [`packages/business-ui`](packages/business-ui) / [`packages/commons`](packages/commons) | 业务组件与共享工具 |
| [`packages/domains/*`](packages/domains) | 领域 API/领域层（`@workspace/domains-tag` 等，transport-agnostic） |
| [`packages/eslint-config`](packages/eslint-config) / [`packages/typescript-config`](packages/typescript-config) | 共享 lint / ts 预设 |

---

## 🔀 数据流向

```mermaid
sequenceDiagram
    autonumber
    participant C as 浏览器组件
    participant SA as Server Action / Route Handler
    participant F as lib/server/fetch.ts
    participant GW as 网关 :9005
    participant BE as 后端领域

    C->>SA: 调用 Server Action
    SA->>F: fetch(网关直连, httpOnly token)
    F->>GW: /api/<域>/** 或 /drizzlepal/apidoc
    GW->>BE: 路由 + 鉴权
    BE-->>GW: {success,data,message}
    GW-->>F: 信封
    F-->>SA: 解包 data
    SA-->>C: 结果 / 错误(isAuthError→登录过期)
```

- **服务端**：`apps/web/src/lib/server/http/fetch.ts`（httpOnly token + 网关直连）
- **浏览器**：`apps/web/src/lib/client/api-client.ts`（解包 `{success,data,message}` 信封）
- **认证错误**：`packages/commons/src/errors/index.ts` 提供 `TOKEN_INVALID_MESSAGE` 与 `isAuthError()`；捕获后提示"登录已过期"并跳 `/login?reason=expired`

---

## 🛠️ 常用命令

```bash
pnpm --filter web dev          # Next.js 16，端口 3000
pnpm --filter web dev:test     # 测试实例，端口 10003
pnpm --filter web build
pnpm --filter web lint
pnpm --filter web typecheck    # tsc --noEmit
pnpm --filter web test         # vitest
pnpm --filter web e2e          # playwright（需后端 9005/9000）
pnpm --filter ui-docs dev      # 端口 3001
pnpm --filter med-go dev:weapp
```

> 一键启动脚本：`bash scripts/start-frontend-web.sh -d`（后台，端口 10003）/ `-k`（停止）。

---

## ✅ CI 阶段

CI 顺序（Jenkins `frontend-ci-<app>`）：**install → lint → typecheck → test → build**。E2E 非阻塞，后端不可达则跳过。

```mermaid
flowchart LR
    I["install"] --> L["lint"] --> T["typecheck"] --> TE["test"] --> B["build"]
    B -.-> E["e2e（非阻塞）"]
```

---

## 📌 要点

- API 调用：服务端 `apps/web/src/lib/server/http/fetch.ts`（httpOnly token + 网关直连）；浏览器 `apps/web/src/lib/client/api-client.ts`（解包信封）
- 后端接口映射见 `frontend/.opencode/skills/backend-api/SKILL.md`
- 认证：`apps/web/src/components/auth-context.tsx`（sessionStorage 持久化 + 客户端权限过滤）
- 默认网关地址 `http://127.0.0.1:9005`（可用 `GATEWAY_BASE_URL` 覆盖）
- **依赖变更后必须重启 dev server**：`pnpm install` 会重写 `node_modules/.pnpm` 路径，旧进程会 `ENOENT`/`MODULE_NOT_FOUND`
- 无根 `test`/`typecheck` 脚本，按包执行

<div align="center">

[⬆ 返回根 README](../README.md)

</div>