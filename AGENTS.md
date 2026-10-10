## Workspace

- Monorepo uses `pnpm` workspaces (`apps/*`, `packages/*`) plus Turborepo. Root scripts are only `build`, `dev`, `lint`, and `format`; there is no root `test` or `typecheck` script.
- Runtime targets are `apps/web` (Next.js 16 App Router app), `apps/ui-docs` (Next.js 16 MDX docs app for `@workspace/ui` components) and `packages/ui` (shared React/Tailwind UI package). Shared lint/TS presets live in `packages/eslint-config` and `packages/typescript-config`.

## Commands That Actually Exist

- Tooling is managed with `mise`; root `mise.toml` pins `pnpm = "10.4.1"`, and `apps/web/mise.toml` pins `node = "22.21.1"`. Prefer `mise install` / `mise exec -- pnpm ...` if the active shell version is in doubt.
- Install with `pnpm install`. Repo expects Node `>=20.9.0` and `pnpm@10.4.1`.
- Start all workspace dev tasks with `pnpm dev`, or only the app with `pnpm --filter web dev`.
- `pnpm --filter web dev` is a long-running watch process. Verify startup with a short timeout or run it in the background; do not block a session waiting on it.
- Docs app commands mirror web: `pnpm --filter ui-docs dev` / `build` / `lint` / `typecheck`. Because `next.config.mjs` uses `output: "standalone"`, `next start` warns it won't serve that build — use `node .next/standalone/server.js` for production serving if needed.
- Build everything with `pnpm build`.
- Lint everything with `pnpm lint`.
- Typecheck is package-local, not wired at root: use `pnpm --filter web typecheck` and `pnpm --filter @workspace/ui typecheck`.
- Unit tests exist only in `apps/web`: `pnpm --filter web test`, `pnpm --filter web test -- src/__tests__/auth-context.test.tsx`, `pnpm --filter web test:coverage`.
- E2E tests exist only in `apps/web`: `pnpm --filter web e2e`, or a single spec with `pnpm --filter web exec playwright test e2e/auth.spec.ts`.

## App Wiring

- `apps/web/app/layout.tsx` is the real root shell: it imports `@workspace/ui/globals.css`, wraps the app in `Providers`, `AuthProvider`, and renders the global `AppHeader` + `Toaster`.
- `apps/web/app/page.tsx` immediately redirects `/` to `/schedules`; most product pages live under `apps/web/app/(dashboard)/...` and share `SidebarLayout` from `@workspace/ui`.
- `apps/web/tsconfig.json` maps `@/*` to `apps/web` and maps `@workspace/ui/*` directly to `../../packages/ui/src/*`. Changes in `packages/ui/src` affect the app immediately without a package build step.
- `apps/ui-docs` is the component library docs app. Components are listed in `apps/ui-docs/lib/registry.ts`; each entry maps to an MDX file in `apps/ui-docs/app/[slug]/docs/` (imported statically via `docs/index.ts`). Docs pages use `<Playground>` (react-live live editor/preview), `<PropTable>` and `<CodeBlock>` from `apps/ui-docs/components/`. Add new docs by adding a registry entry + MDX file; no other wiring needed.

## API And Env Gotchas

- Browser API calls go through `apps/web/lib/client.ts`; default base URL is `process.env.NEXT_PUBLIC_API_URL || "/api"`.
- That Axios client unwraps backend responses shaped like `{ success, data, message }` and turns `success: false` into rejected requests with toast errors. Preserve that contract when touching API helpers.

## Domain & API Layer (MUST — follow existing domains like tags/agentic)

The API layer is **engineering-agnostic and lives in the domain package, never under `app/api`**. `app/api` is reserved for the frame-level `session/*` routes only.

- `packages/domains/<domain>/src/`:
  - `domain/index.ts` — entities/value objects (no framework, no transport).
  - `application/index.ts` — command/query DTOs (`*Payload`, `*Query`) and form state (`*FormState`, `EMPTY_*_FORM`).
  - `infrastructure/<domain>-api.ts` — transport-agnostic request definitions, `create<Domain>Api(request: ApiRequest)`, built with `toQueryString` from `@workspace/commons/utils/query`.
  - `infrastructure/index.ts` — barrel re-exports.
  - `package.json` depends on `@workspace/commons` + `@workspace/domains-common`; `eslint.config.js` re-exports `@workspace/eslint-config/base`; keep `tsconfig.json` `paths` in sync.
- Composition root `apps/web/lib/<domain>-api.ts`: starts with `"use server"`, binds `create<Domain>Api(serverFetch)`. It may export **only async server actions and `export type`** — never constant values (import `EMPTY_*_FORM` directly from `@workspace/domains-<domain>/application` in client components).
- Pages: `apps/web/app/(dashboard)/<domain>/.../page.tsx` is an **async RSC** (`searchParams` is a `Promise`) that awaits the `lib/<domain>-api` server actions and passes `initial*` props to a page-local client component (`.../components/<domain>-client.tsx`).
- Client components import server actions from `@/lib/<domain>-api` for create/update/delete and call `router.refresh()` on success; reuse `@workspace/business-ui` (AdminToolbar/DialogFooterActions/DataTableState) and `@workspace/ui` (Dialog/Table/Pagination/confirm/sonner).
- Do **not** add BFF route handlers under `app/api/<domain>/**`; the agentic domain initially did this and it was removed in favor of the pattern above.

## UI Package Conventions

- Shared styles live in `packages/ui/src/styles/globals.css`; the web app imports that file instead of owning its own global CSS.
- Tailwind v4 source scanning is declared inside `packages/ui/src/styles/globals.css` via `@source` lines. If you add new top-level source locations, update those globs or classes may disappear.
- `packages/ui/src/components/providers.tsx` sets `next-themes` with `defaultTheme="dark"`; do not assume light theme is the startup default.

### Component Stack

- Components are shadcn/ui-style, built on headless primitives from `radix-ui` (plus `vaul` for drawers, `sonner` for toasts, `next-themes` for theming, `react-day-picker` for the calendar). `@headlessui/react` is NOT used — keep it that way and reuse Radix instead.
- Styling uses Tailwind v4 + `cva` (variant/size via `class-variance-authority`), with `cn()` (from `@workspace/ui/lib/utils`, wraps `clsx` + `tailwind-merge`) for class merging and `lucide-react` for icons. Components mark themselves with `data-slot` and support `asChild` via `Slot.Root`.
- **All length units must be `rem`, never `px`** — including existing components, new components, inline styles, CSS modules and `globals.css`. Use arbitrary values like `text-[0.8125rem]`, `rounded-[1rem]`, `-translate-y-[0.0625rem]`, `h-[0.0625rem]`. Tailwind padding shorthand `px-*` (e.g. `px-2`, generates rem-based spacing) and `rgba()` colors are fine. Exception: runtime-computed dynamic values computed in JS (e.g. `${level * indent}px`, `${width}px` grid templates) must stay as-is — do not convert or "fix" them.
- **Length-unit priority: Tailwind utility first → `rem` arbitrary value second → dynamic `px` (JS-computed) last.** Reach for the spacing-scale utility before an arbitrary `rem` value before a JS-computed `px`. When a rem value is an integer multiple of `0.25rem`, use the spacing-scale utility instead of an arbitrary value: `w-[17.5rem]` → `w-70`, `h-[26.25rem]` → `h-105`, `max-w-[31.25rem]` → `max-w-125`. Keep arbitrary `rem` values only for non-scale lengths like `0.0625rem` (1px); dynamic `px` only for values that must be computed in JS at runtime.

### Extending UI vs Business Components

- **UI common components** (`packages/ui/src/components/*.tsx`): generic, no business semantics. Build on Radix primitives + `cva` variants + `cn()`. New files export automatically through the package `exports` map (`./components/*`). They are visible to the app immediately via the source-map in `apps/web/tsconfig.json` — no build step.
- **Business common components** (`apps/web/components/*.tsx`): app-specific wrappers/composites that bind to business models or API contracts. Prefer wrapping or composing UI primitives (e.g. `tag-badge.tsx` adapts the generic badge to `Tag`/`TagCategory` models). Re-export the public surface from `apps/web/components/index.ts`.
- Demo/documentation of primitives lives under `apps/web/app/(dashboard)/ui-components`; the full component reference docs app is `apps/ui-docs`.

## Testing Notes

- Vitest config is in `apps/web/vitest.config.ts`: `jsdom`, globals enabled, setup file `apps/web/src/test/setup.ts`, and test discovery only under `src/**/*.{test,spec}.*`.
- The shared test setup already mocks `next/navigation` and `sessionStorage`; reuse that instead of re-mocking globally in every test.
- Playwright config is in `apps/web/playwright.config.ts`; `webServer` runs `APP_ENV=test node node_modules/next/dist/bin/next dev -p 3000` on `http://127.0.0.1:3000` (do not use `pnpm dev` — under Jenkins' `jenkins` user pnpm resolves to the mise binary and fails with `EACCES`), and local runs reuse an existing server (`reuseExistingServer`).
- Run E2E with `pnpm --filter web e2e`, or a single spec `pnpm --filter web exec playwright test e2e/agentic-providers.spec.ts`. Specs live in `apps/web/e2e/`.
- E2E login uses the backend dev credentials `admin / Admin@123456` (placeholders 「用户名或用户编码」/「密码」). Prefer accessible selectors (`getByRole`/`getByLabel`/`getByPlaceholder`) over `data-testid`.
- Gotcha: if Playwright reuses a manually started `APP_ENV=dev` server, the login page does NOT render the 「测试账号」 note, so `auth.spec.ts` fails. Stop the manual dev server and let Playwright start its own `APP_ENV=test` server.

## CI/CD (Jenkins)

Frontend apps are built and shipped by Jenkins, not only locally. Jobs exist per app (`web`, `ui-docs`, `med-go`), seeded from `infrastructure/jenkins/seed-jobs.sh` (`FRONTEND_APPS`):

- `frontend-ci-<app>` (`Jenkinsfile.ci`): `pnpm install --frozen-lockfile` → `pnpm --filter <app> lint` → (web only) `pnpm --filter web typecheck` + `@workspace/ui typecheck` → (web only) `pnpm --filter web test -- --run` → `pnpm --filter <app> build` → (web only) **non-blocking E2E**.
- The E2E stage (web only) is wrapped in `catchError(buildResult: 'SUCCESS', stageResult: 'FAILURE')`: it probes the backend (monolith `:9005` / gateway `:9000`) and **skips** when unreachable, and never turns the build red even if browsers are missing or specs fail. So it only surfaces on the stage panel.
- `frontend-release-<app>` (`Jenkinsfile.release`): version from `apps/<app>/package.json`, tags `<app>-v<ver>`, builds a Next.js standalone image `drizzlepal/<app>`, Trivy scan, pushes to Nexus.
- `deploy-frontend-<app>` (`Jenkinsfile.deploy`): `docker compose -f frontend-<app>.yml up -d --force-recreate`.

Changes must pass `frontend-ci-<app>`; do not treat local `pnpm dev` as sufficient.

## Editing Guidance

- Prefer importing shared primitives from `@workspace/ui/...`; only put wrappers in `apps/web/components` when they are app-specific.
- When changing auth flow, note that `apps/web/components/auth-context.tsx` persists the signed-in user in `sessionStorage` under `auth_user` and filters permissions client-side after login.
