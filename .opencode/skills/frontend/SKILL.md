# frontend skill

`frontend/` monorepo（pnpm workspace + Turborepo）的已验证事实与坑位。只写实测确认过的东西。

## 构建与校验命令

统一走 `mise exec -- pnpm ...`；**不要带管道后缀**（`|`、`>`、`&&` 会被权限层按前缀匹配拒绝）。

- `mise exec -- pnpm --filter web lint`
- `mise exec -- pnpm --filter web typecheck`
- `mise exec -- pnpm --filter web test -- --run`
- `mise exec -- pnpm --filter web build`
- `mise exec -- pnpm --filter @workspace/ui typecheck`（UI 包有独立 typecheck，CI `frontend-ci-web` 也会跑，**不是**被 `--filter web typecheck` 覆盖）

`pnpm install` 会报一行 WARN：`resolutions` 字段在根 `package.json` 无效，应改用 `pnpm-workspace.yaml` 的 `overrides`。这是既有噪音，不影响结果，不必处理。

`--filter web build` 成功的关键行：`✓ Compiled successfully` + `Finished TypeScript` + `✓ Generating static pages using 15 workers (31/31)`。产物为 Next.js standalone。

## 类型约定（踩过坑）

- 共享 TS 预设 `packages/typescript-config/base.json` 开了 **`noUncheckedIndexedAccess: true`** 与 `strict`。后果：
  - 数组索引访问（含解构 `const [x] = arr`）类型一律多出 `undefined`。测试里用 `getAllByRole(...)[0]` 会直接报 TS2345，需显式收窄。
  - 对象索引访问同理（`replyContent[id]` 天然为 `string | undefined`）。
- `packages/ui` 通过 `apps/web/tsconfig.json` 的 paths 直连源码（`@workspace/ui/*` → `../../packages/ui/src/*`），**没有构建步骤**。所以 `--filter web typecheck` 会把 `packages/ui` 里的报错一并报出来（路径形如 `../../packages/ui/src/...`），改 UI 包后务必同时确认 `@workspace/ui typecheck`。
- 可选链 `a?.b` 在后续独立访问 `a.b` 时**不会自动收窄**，配合 `noUncheckedIndexedAccess` 常出 TS18048。解法是把可选值先取到局部 const（`const children = comment.children;`），再用 `children !== undefined && children.length > 0` 收窄。

## 既有约定（别违背）

- 布尔 query 参数不能直接传给 `toQueryString`：其签名是 `Record<string, string | number | null | undefined>`。既有约定是在调用侧用 **`String(value)` 显式转成字符串**再传（见 `apps/web/lib/port-api.ts` 的 `enabled`、`lib/message-api.ts` 的 `readStatus`、`packages/domains/content` 的 `archived`/`asc`、`workflow-api.ts` 的 `approve`）。**不要**为了省事放宽 `toQueryString` 的签名——那会改动 `@workspace/commons` 的公共契约，波及 15+ 处调用方。后端 Spring `@RequestParam Boolean` 能正常解析 `"true"/"false"` 字符串。
- `apps/web/lib/<domain>-api.ts` 是 composition root：`"use server"` 开头，只能导出 async server action 与 `export type`，不能导出常量。
- Vitest 只发现 `apps/web/src/**/*.{test,spec}.*`；ESLint 对测试里的 `any` 是 warning 级别（不阻塞），但 `--filter web typecheck` 会把 `src/__tests__` 一并检查，测试文件的类型错误同样会让 CI 变红。

## Lint 基线

`--filter web lint` 当前基线：**0 errors / 103 warnings**（大量既有的 `no-unused-vars`、react-hooks 警告，与改动无关）。判断自己改动是否引入问题时看 errors 计数与"是否落在自己改的文件里"，不要试图把 warnings 清零。
