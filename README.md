# DrizzlePal Frontend

pnpm workspaces + Turborepo 前端 monorepo。工程规范详见 [AGENTS.md](AGENTS.md)。

## 应用

| 应用 | 说明 | 命令 |
|------|------|------|
| `apps/web` | Next.js 16 管理端（认证/标签/日程/内容/工作流/挂号管理） | `pnpm --filter web dev` / `build` / `lint` / `typecheck` / `test` |
| `apps/ui-docs` | `@workspace/ui` 组件文档站（MDX + Playground） | `pnpm --filter ui-docs dev` |
| `apps/med-go` | 医院挂号小程序（Taro + React，微信小程序/H5） | `pnpm --filter med-go dev:weapp` / `build:weapp` / `build` |

## 共享包

| 包 | 内容 |
|----|------|
| `packages/ui` | 通用 UI 组件（Radix + Tailwind v4 + cva，`@workspace/ui/*` 源码直引免构建） |
| `packages/taro-ui` | 小程序端通用组件（`@workspace/taro-ui`） |
| `packages/business-ui` / `packages/commons` | 业务组件与共享工具 |
| `packages/domains/*` | 领域 API/领域层（`@workspace/domains-tag` 等，transport-agnostic） |
| `packages/eslint-config` / `typescript-config` | 共享 lint / ts 预设 |

## 要点

- API 调用：服务端 `apps/web/lib/server/fetch.ts`（httpOnly token + 网关直连）；浏览器 `apps/web/lib/client.ts`（解包 `{success,data,message}` 信封）
- 后端接口映射见 `frontend/.opencode/skills/backend-api/SKILL.md`
- 认证：`apps/web/components/auth-context.tsx`（sessionStorage 持久化 + 客户端权限过滤）
- Node ≥ 20.9，pnpm 10.4.1（mise 管理）；无根 test/typecheck 脚本，按包执行
