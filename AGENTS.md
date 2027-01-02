# DrizzlePal — Agent Instructions

Polyglot monorepo: Java 17 backend (Maven), TypeScript frontend (pnpm + Turborepo), Python agentic project (uv). Each stack has its own toolchain and conventions — do not assume one applies to another.

## Repo layout

| Directory | Stack | Role |
|-----------|-------|------|
| `backend/` | Java 17, Maven, Spring Boot 3.5 | Micro-service backend, ports 9000-9999 |
| `frontend/` | pnpm workspaces + Turborepo, Next.js 16 | Frontend monorepo (apps + packages) |
| `infrastructure/` | Docker Compose | Local dev infra (Postgres/Redis/Nacos/etc.), ports 10000-39999 |
| `agentic/` | Python 3.14+, uv, pytest | Agent tooling |
| `scripts/` | Bash | Repo-level ops: `infra.sh`, `jenkins-trigger.sh`, `jenkins-poll.sh`, `subtree-push.sh` |

Backend service → port mapping (from `backend/.env`): gateway 9005, auth 9010, tag 9020, schedule 9030, content 9040, workflow 9060, medgo-staffing 9070, medgo-shift 9080, medgo-registration 9090, auth-shift 9100, agentic 9110, tool 9120, resume 9130, audit 9140. Each service also has +1 Dubbo / +2 Metadata / +3 QOS. `backend/domains/` also contains `combined/`, `message/`, `port/`, `risk/` (CI-only or api-less modules — see `backend/Jenkinsfile.ci` `serviceMap()`).

---

## Backend (Java / Maven)

**Use `mvnd`, not `mvn`.** Always pass `-s settings/settings.xml`. `JAVA_HOME` must be Java 17 (workspace `.vscode` defaults to Java 21 — override it).

```bash
JAVA_HOME=$JAVA17 mvnd -s settings/settings.xml -f pom.xml <goals>
```

Build order matters (reactor handles it, but `-pl X -am` must respect it):
`commons/utils → commons/{jdbc,test,logging,security,cache} → domains/common/domain → commons/{web,rpc,gateway} → domains/* → bootstrap → gateway`

Common commands:

- Compile (skip tests): `mvnd -s settings/settings.xml -f pom.xml -Dmaven.test.skip=true clean compile`
- Single module unit test: `mvnd -s settings/settings.xml -f domains/tag/application/pom.xml clean test`
- Integration test (Testcontainers, full PG/Redis/Nacos, **one class at a time**):
  `mvnd -s settings/settings.xml -f domains/auth/infrastructure/pom.xml -Dapi.version=1.44 -Dtest=AuthQueryRepositoryImplIntegrationTest -DfailIfNoTests=false clean test`
- Quality gate (Checkstyle + PMD + SpotBugs via `-Pchecks`):
  `mvnd -s settings/settings.xml -f domains/tag/pom.xml -Pchecks clean install`
- Format (Spotless): `mvnd -s settings/settings.xml -f pom.xml -Pformat`

后端修改完成后，必须执行构建脚本验证：
- `bash scripts/rebuild-backend.sh` —— 清理、编译、打包并安装后端所有模块到本地 Maven 仓库。
  脚本会自动使用 Java 17（mise 管理的 liberica-17）和 mvnd 进行构建，无需手动设置 JAVA_HOME。
- 该脚本位于 `scripts/rebuild-backend.sh`，执行失败时需根据报错修复后再次执行，直至通过。
- **启动单体 Bootstrap 服务**：`bash scripts/start-bootstrap.sh`（前台）或 `bash scripts/start-bootstrap.sh -d`（后台）。
  脚本自动加载 `backend/.env`，强制使用 `SPRING_PROFILES_ACTIVE=monolith`，编译 bootstrap 及上游依赖，
  启动 `com.drizzlepal.bootstrap.DrizzlepalApplication`，并对 `/v3/api-docs/swagger-config` 做健康检查。
  后台模式下 PID 保存到 `bootstrap.pid`，日志写入 `nohup-bootstrap.out`。
- **停止服务**：`bash scripts/start-bootstrap.sh -k` —— 读取 `bootstrap.pid` 停止进程，若无 PID 文件则按端口 9005 查找并杀死相应进程。
- 只有构建通过后，才能继续后续的测试、部署或前端接口对接工作。

Checkstyle rules: 120 columns (imports/comments exempt), 4-space indent, methods ≤80 lines, Chinese Javadoc, import-control bans hutool outside `commons/utils`, `org.junit` only in `commons/test`.

Test conventions:
- Every test must instrument `TestIo.input/output` (`commons/test` auto-registers the extension); reports via `backend/scripts/test-report.sh`.
- Integration tests use Testcontainers; run **serially** (`forkCount=1`) to avoid container port conflicts.
- `@ConditionalOnMissingBean` must not go directly on a `@Component` scanned by `@ComponentScan` — use `@Configuration + @Bean` (or AutoConfiguration + imports).
- Cross-domain Dubbo: consumer domain defines the port interface + `XxxPortImpl` (`@Resource ApiService`); provider exposes `XxxApiServiceImpl` (`@Component @DubboService`).
- Audit operator: `TokenContextProvider.getUserId()`, persisted in repository hooks — never bypass via mapper.xml.

ArchUnit 架构规则（`commons/archunit`，`backend-ci` 会自动运行，本地修改 domain 层前务必确认）：

- domain 层不得依赖 api/application/infrastructure/bootstrap 层，且不得使用 IBatis/MyBatis/Hibernate/JPA 等技术框架包（`org.apache.ibatis..`、`com.baomidou..`、`org.hibernate..`、`jakarta.persistence..`、`javax.persistence..`）。
- domain 层各包结构必须实现对应的基础接口，且类名必须以特定后缀结尾：

  | 包结构 | 必须实现接口 | 类名后缀 |
  |--------|-------------|----------|
  | `.domain.model.aggregate` | `DomainAggregate` | `DomainAggregate` |
  | `.domain.model.entity` | `DomainEntity` | `DomainEntity` |
  | `.domain.model.valueobject` | `DomainValueObject` | `DomainValueObj` |
  | `.domain.model.enums` | `DomainEnum` | `DomainEnum` |
  | `.domain.exception` | `DomainException` | `DomainException` |
  | `.domain.port` | `DomainPort` | `DomainPort` |
  | `.domain.repository` | `DomainRepository` | `DomainRepository` |
  | `.domain.service` | `DomainService` | `DomainService` |

  例如：`com.drizzlepal.domains.message.domain.repository.CommentRepositoryDomainRepository` 必须实现 `DomainRepository`，类名以 `DomainRepository` 结尾；`com.drizzlepal.domains.message.domain.model.NotificationPrefDomainObj` 属于 `domain.model` 包（不在 repository 子包下），不应继承 `DomainRepository`，否则 ArchUnit 会报 `ports_and_repositories_implemented_in_infrastructure` 违规。

- **类命名不要有冗余**：类名中不要重复包路径中已表达的语义。例如，位于 `.domain.repository` 包下的接口不应再命名为 `XxxRepositoryDomainRepository`（`Repository` 已在包路径和后缀中体现），应简化为 `XxxDomainRepository`；位于 `.domain.model` 包下的值对象不应命名为 `XxxDomainValueObjDomainObj`，应简化为 `XxxDomainValueObj`。

- 基础设施层：实现 `domain.port` / `application.port` / `domain.repository` 接口的类必须位于 `infrastructure` 层，不可放在 domain 层。

- **严禁修改 Checkstyle / PMD / SpotBugs / JaCoCo / ArchUnit 相关配置**：
  - `backend/settings/checkstyle.xml`、`backend/settings/import-control.xml`
  - `backend/pom.xml` 中的 PMD/SpotBugs/JaCoCo 配置
  - `backend/commons/archunit/` 下的架构规则
  - 任何 Jenkinsfile 中的检查阶段配置
  - 如需调整检查标准，必须通过 Jenkins 变更流程，禁止私自修改。

Env / config:
- `backend/.env` is hand-maintained: service ports, Nacos/Redis/PG/JDBC, Dubbo ports. Domain JDBC URLs must use `currentSchema=<domain>` — no database-level fallback URL.
- Nacos config sources live in `backend/config/nacos/*.yaml` (committed with git). Publish to Nacos: `backend/scripts/nacos-import.sh` (honors `NACOS_SERVER_ADDRS`/`NAMESPACE`/`GROUP` env).
- `SPRING_PROFILES_ACTIVE=microservice` is required for independent micro-service deployment (loads Dubbo `ReferenceBean` + Nacos `application-microservice.yml`).

API docs:
- Monolith (`bootstrap`): `/swagger-ui.html`, `/v3/api-docs`, `/drizzlepal/apidoc/<group>/swagger` — groups: auth/tag/schedule/content/workflow/medgo-staffing/medgo-shift/medgo-registration (no `medgo` aggregate; unknown group → 500).
- Micro-services: `/docs/<domain>/swagger-ui.html` and `/docs/<domain>/v3/api-docs` via gateway, or direct to service port. medgo sub-domains use `/docs/medgo-staffing/**`, etc.

入口 trace 日志（设计与数据契约见 `doc/tracing/`）：
- `RequestContextFilterOrder01`（入口）收集 traceId/IP/指纹/UA/Path（含查询串）入 MDC，`finally` 中 `LogContext.clear()`；`AccessLogFilterOrder02`（出口）**打点前重解析 IP 与 Status** 再 `GatewayLogUtils.trace`，不依赖入口 MDC 残留值（Filter 未实现 Ordered 时顺序不确定）。
- IP 解析顺序固定 `X-Forwarded-For`（首跳）→ `X-Real-IP` → MDC → `remoteAddr`；代理头永远在 `remoteAddr` 前（Docker/SSR/反代下 remoteAddr 是回环或网桥地址）。
- trace 格式含 `Ip/Method/Path/Status/Ua/Fp`；设备标识统一读 `X-Device-Id`，缺失回退 `X-Device-Fingerprint`（前端合并后的浏览器指纹）。

Release (Jenkins `backend-release-<svc>`):
- Version single source of truth: `backend/pom.xml` `<revision>`. Strip `-SNAPSHOT` for release. Never derive from `TAG_NAME`/`BUILD_NUMBER`.
- Git tag `<svc>-v<version>`, images `drizzlepal/<svc>:<version>` / `:sha-<short>` / `:latest` pushed to Nexus (`localhost:18082`).

---

## Frontend (TypeScript / pnpm / Turborepo)

Package manager: **pnpm 10.4.1** (managed by mise). Node ≥ 20.9 (`apps/web` pins 22.21.1). `node_modules` at repo root and per-workspace.

No root `test`/`typecheck` scripts — always scope to a package:

```bash
pnpm --filter web dev        # Next.js 16, port 3000
pnpm --filter web dev:test   # dev server on 10003 — test/secondary instance
pnpm --filter web build
pnpm --filter web lint
pnpm --filter web typecheck  # tsc --noEmit
pnpm --filter web test       # vitest
pnpm --filter web e2e        # playwright (requires backend on 9005/9000)
pnpm --filter ui-docs dev    # port 3001
pnpm --filter med-go dev:weapp
```

CI stage order (enforced by Jenkins `frontend-ci-<app>`): **install → lint → typecheck → test → build**. E2E is non-blocking and skipped if backend unreachable.

- **启动前端 Web 服务**：`bash scripts/start-frontend-web.sh`（前台）或 `bash scripts/start-frontend-web.sh -d`（后台，端口 10003）。
  脚本自动检查 pnpm/node/node_modules/端口占用，启动 `pnpm --filter web dev:test`（Next.js dev server）。
  后台模式下 PID 保存到 `frontend-web.pid`，日志写入 `nohup-frontend-web.out`。
- **停止前端服务**：`bash scripts/start-frontend-web.sh -k` / `--kill` —— 读取 `frontend-web.pid` 停止进程，兜底按端口 10003 和进程名 `next dev` 查找并杀死。

Apps: `apps/web` (Next.js management), `apps/ui-docs` (MDX docs site), `apps/med-go` (Taro + React mini-program).
Shared packages: `packages/ui` (Radix + Tailwind v4), `packages/taro-ui`, `packages/business-ui`, `packages/commons`, `packages/domains/*`, `packages/eslint-config`, `packages/typescript-config`.

Quirks:
- `apps/web` uses Next.js 16 — APIs/conventions may differ from training data; check `node_modules/next/dist/docs/` before writing code. The `apps/web/AGENTS.md` block is regenerated by `next dev`; committing it keeps the tree clean.
- `reactStrictMode: false` in `next.config.mjs` (FlowRendererRegistry crash under double-invocation).
- Port 3000 is often held by a **standalone preview server** (`next start` running from `.next/standalone/apps/web`) serving the last production build — it does NOT hot-reload source edits. For testing source changes use `pnpm --filter web dev:test` (port 10003) or restart the preview via a fresh `next build`.
- **Restart dev servers after dependency changes**: `pnpm install` rewrites `node_modules/.pnpm` paths (hash changes with the dep tree); a dev server started before the install keeps stale module paths and every SSR render fails with `ENOENT`/`MODULE_NOT_FOUND` (jest-worker) → plain 500s. Symptom seen as "Internal Server Error" on pages the gateway serves fine.
- Theme flash-free refresh: theme is resolved pre-paint by the inline `theme-init` script in `src/app/layout.tsx`, which mirrors the resolved preference/mode into `drizzlepal_theme` / `drizzlepal_theme_mode` cookies; SSR (`getThemeCookieOverride` in `src/lib/server/session/appearance-session.ts`) reads them first, so the nav ThemeToggle (localStorage-only) still SSRs consistently. Don't reintroduce `next/script afterInteractive` for it.
- Hydration mismatch reports full of `--darkreader-inline-*` / `data-darkreader-inline-*` attrs = the **Dark Reader browser extension** mutating the DOM pre-hydration (not app code). The app self-hosts dark mode, so `<meta name="darkreader-lock" />` in `src/app/layout.tsx` disables the extension for this site — keep it.
- API calls: server `apps/web/src/lib/server/http/fetch.ts` (httpOnly token + gateway direct); browser `apps/web/src/lib/client/api-client.ts` (unified API proxy, `{success,data,message}` envelope).
- 认证错误处理：`packages/commons/src/errors/index.ts` 提供 `TOKEN_INVALID_MESSAGE` 常量和 `isAuthError()` 函数，用于判断错误是否由令牌过期/认证失败导致（状态码 401 或消息等于 "当前用户不存在或访问令牌无效"）。客户端组件在捕获 Server Action 错误时，应先调用 `isAuthError(err)`，若为真则提示"登录已过期，请重新登录"并 `router.push("/login?reason=expired")`；否则显示通用错误提示。已应用于 `comment-list.tsx`、`message-list.tsx`、`compose-page-client.tsx`、`notifications-page-client.tsx`。
- Auth: `apps/web/src/components/auth-context.tsx` (sessionStorage + client permission filtering).
- Default gateway base URL: `http://127.0.0.1:9005` (overridable via `GATEWAY_BASE_URL`/`NEXT_PUBLIC_GATEWAY_BASE_URL`).
- Route rewrites in `next.config.mjs` map `/api/*` to gateway/backend paths — check there before adding new API proxies.
- Vitest aliases `@workspace/*` → `packages/*/src` (no build step for UI packages).
- 文章详情页左侧大纲导航（`apps/web/src/components/article-toc.tsx`）：
  - `packages/ui/src/lib/markdown.ts` 的 `renderToken` heading case 会给每个标题注入 `id="<slug>"`（中文保留，重复追加 `-N` 后缀），所有 markdown 消费方受益；TOC 从水合后的 `.markdown-body h[id]` 提取标题列表，SSR 先渲染为空避免水合差异。
  - TOC 是 `fixed` 定位左侧悬浮 rail，`left-[calc(50%-40.5rem)]` 配合 `max-w-3xl`（48rem）+ `px-6` 版心，右侧留 3rem（48px）间隙，`w-60`（15rem）宽；`top-40` 位于导航头（h-16）与粘性元信息条之下；仅 `2xl` 以上显示（窄视口无法并置）。
  - 点击条目按导航高度 + 粘性元信息条高度（`data-article-sticky` 标记，h-16 + 约 12px 余量）滚动定位，并把 `history.replaceState` 的 `#<id>` 写回地址栏；滚动监听（rAF 节流的 `scroll` 监听器）按视口阈值高亮当前章节，滚到底部兜底点亮最后一项。
  - 页面需在 `src/app/article/[id]/page.tsx` 的 `<article>` 内渲染 `<ArticleToc />`，并把吸顶容器标上 `data-article-sticky` 供 TOC 读取实际高度。
  - 只在 `bodyFormat === "MARKDOWN"` 路径有效（`MarkdownPreview` 渲染），纯文本/`pre` 路径无标题，TOC 自动隐藏。
- 首页标签云吸顶（`apps/web/src/app/page.tsx` + `apps/web/src/components/blog-shell.tsx`）：
  - `blog-shell.tsx` 移除了 `<main>` 的 `overflow-auto`，页面统一在 html 层面滚动；否则侧边栏的 `position: sticky` 相对未滚动的 main 会失效，随文档一起滚出视口。
  - `home-article-feed.tsx` 里标签云 `<aside>` 的 `lg:top-6` 改为 `lg:top-24`（`top-24` = 6rem = 导航头高度 `h-16` 再加 2rem 间距），并加 `z-20`，使标签云滚动时紧贴吸顶导航头下方且与顶部保留一定间距，不被导航遮挡。
- 页面中间区域最低高度（`packages/ui/src/components/page-layout.tsx`）：
  - `pageLayoutVariants` 改为 `flex min-h-screen flex-col`，确保布局容器至少占满一个视口高度。
  - `pageLayoutSectionVariants.middle` 为 `flex-1`，且 `PageLayoutSection` 会给 middle 分区加上内联样式 `min-height: calc(100vh - var(--dp-layout-top-h,0px) - var(--dp-layout-bottom-h,0px))`，使中间区域最小高度精确等于 `100vh - page-layout-top - page-layout-bottom`。
  - `PageLayout` 是 `"use client"` 客户端组件，在 `useLayoutEffect` 中通过 `querySelector` 测量 top/bottom 分区的实际高度，直接写入布局容器的 CSS 变量 `--dp-layout-top-h` / `--dp-layout-bottom-h`，无闪烁、无重新渲染。
  - `PageLayoutHeader`、`PageLayoutBody`、`PageLayoutFooter` 为 `React.forwardRef` 客户端组件，`PageLayout` 不再通过 `cloneElement` 透传 ref，而是在 `useLayoutEffect` 中按 `data-slot` 查找 top/bottom 分区。
  - 内容不足时页脚被推至视口底部，内容超出时正常撑开。

- 追踪日志透传（设计与数据契约见 `doc/tracing/`）：`proxy.ts` middleware 为所有请求种 Cookie（`drizzlepal_trace_id`/`drizzlepal_user_agent`/`drizzlepal_client_ip`/`drizzlepal_device_fingerprint`），并为无 Cookie 客户端（爬虫等）注入 `x-device-fingerprint` 请求头（当次请求即生效）。`serverFetch`/`backend-proxy`/`api-client` 三通道取值统一「Cookie 优先、注入头兜底、headers() 回退」，透传 UA/IP/指纹/Trace-Id 四个头。**首页等 SSR 取数必须走 serverFetch 直连网关**（`api-client` 按 host 头拼 URL 的 BFF 回环会绕公网一圈，公网爬虫访问时产生大量 BFF 日志与延迟）。设备标识只有浏览器指纹一个（`deviceId` 已合并废弃），Cookie 缺失时读 `headers()` 兜底，别再回落 `drizzlepal_device_id`。
- 字体设计令牌（`packages/ui/src/styles/globals.css`）：
  - `--dp-font-family`: Inter / PingFang SC / Microsoft YaHei / sans-serif（中英文兼容）
  - 基础字号 `--dp-font-size-md`: 1rem（16px，从 0.875rem 调整），行高 `--dp-leading-body`: 1.6（从 1.5 调整），提升中文可读性
  - 其他级联：xs 0.75rem / sm 0.875rem / lg 1.125rem / xl 1.5rem / display 2rem，紧凑行高 1.25
  - 全局 `body` 使用 `var(--dp-font-family)`、`var(--dp-font-size-md)`、`var(--dp-leading-body)`；各页面标题及组件应优先使用 `text-dp-*` / `ui-page-title` / `ui-eyebrow` 等设计令牌类，避免硬编码字号

Release (Jenkins `frontend-release-<app>`):
- Version single source: `apps/<app>/package.json` `version`. Tag `<app>-v<version>`. Root `package.json` version is only advisory.

---

## Infrastructure (Docker Compose)

Two tool scripts — don't confuse them:

- `scripts/infra.sh` (repo root): guarded, agent-safe channel. Subcommands: `ps [filter]`, `status <c>`, `logs <c> [n]`, `restart|start|stop <c…>`, `exec <c> <cmd…>` (read-only whitelist: ls/cat/head/tail/grep/ps/df/du/stat/date/curl/psql SELECT-only), `compose-up <file.yml…>`, `compose-restart <file.yml…>`, `compose-down <file.yml…> confirm`. Script-enforced red lines: no `docker rm/rmi/prune/volume`, no `-f/--force`, no write commands in `exec`.
- `infrastructure/docker/scripts/dev.sh`: developer loop — `up [svc]`, `down`, `ps`, `config [svc]` (render-validate), `logs`, `up-all`, `down-all`. Service name = yml basename under `docker/developments/`.

```bash
bash scripts/infra.sh compose-up nacos-without-auth              # guarded compose up
bash infrastructure/docker/scripts/dev.sh up redis-7.2-cluster   # developer loop up
bash infrastructure/docker/scripts/dev.sh config postgres-18-ha  # render-validate compose
bash infrastructure/docker/scripts/redis-cluster-init.sh 7.2     # extra init AFTER Redis 7.2 cluster containers are up
```

Gotchas:
- `dev.sh` pre-renders `.tpl` templates (`postgres/18-ha/haproxy.cfg.tpl`, `postgres/18-ha/keepalived.conf.tpl`, `mysql/8.0-mgr/proxysql.cnf.tpl`, `nexus3/nexus.properties.tpl`) — Docker Compose does **not** expand `${VAR}` inside mounted files, so bring these services up through `dev.sh`, not raw `docker compose`.
- `dev.sh` exports runtime host env (`MINIO_HOST_IP`, `KEEPALIVED_IFACE`, `POSTGRES18_HA_VIRTUAL_IP` = current-subnet `.200`): WSL network changes break the MinIO grid and keepalived VIP if the stale `.env` snapshot is used.

Compose files live in `infrastructure/docker/developments/<name>.yml`, host networking (no port mappings), all ports/passwords in `infrastructure/docker/developments/.env` (infra 10000-39999, backend 9000-9999). Data volumes under `data/` (gitignored).

Deploy (Jenkins `deploy-backend-<svc>` / `deploy-frontend-<app>`): compose rolling rebuild with image tag; readiness probe is HTTP (gateway `/`, bootstrap `/v3/api-docs/swagger-config`, micro-services `/docs/<domain>/v3/api-docs/swagger-config`).

---

## Agentic (Python)

Python 3.14+, `uv`. Commands: `uv sync --dev`; unit tests `uv run pytest -v -m "not integration"`; integration tests (`-m integration`) only run when `INTEGRATION_API_KEY` or `OPENAI_API_KEY` is set. Deps: httpx, openai, pydantic. Entry script: `agentic = "agentic:main"`.

---

## Cross-cutting gotchas

- Local dev uses `mvnd`; backend Jenkins pipelines use plain `mvn` (JAVA_HOME `/var/lib/jenkins/.mise-java`, Nexus mirror in `settings/settings.xml`, local repo `/var/lib/jenkins/.m2/repository`). Don't rewrite `mvn` → `mvnd` inside Jenkinsfiles.
- Backend CI (`backend-ci-<svc>`) stage order: compile+Checkstyle → unit tests (`-Dtest='!*IntegrationTest'`, `rerunFailingTestsCount=2`) → Testcontainers integration tests (serial) → PMD/SpotBugs → JaCoCo coverage gate.
- Nacos password must not contain `# ? /` (Dubbo URL parsing truncates at `#`).
- Liquibase changelogs live per-domain under `domains/<domain>/infrastructure/db/changelog/<domain>/`; deploy compose does `down -v` to avoid Liquibase checksum failures.
- Infra ports are centralized in `infrastructure/docker/developments/.env` and validated by `infrastructure/docker/scripts/check-ports.sh`; per-service configs/init scripts go in `docker/developments/<service>/` subdirectories.
- 推送子树：`scripts/subtree-push.sh [all|backend|infrastructure|frontend] [-f]` —— 推单仓库 origin/main 及各子树（frontend→gitea-frontend:main 等）到本地 Gitea。`all` 推全部；`-f` 强制推送。每次 `git commit` 后记得同步推送相关子树。
- **子树推送策略（每次 commit 后必须执行）**：
  1. 先检查哪些子树有文件变更：`git diff --name-only HEAD~1 HEAD`（或 `git diff --name-only <上一提交> <当前提交>`）
  2. 根据变更文件所在的目录前缀判断哪些子树有变更：
     - `backend/` 开头 → 推送 `backend` 子树（`scripts/subtree-push.sh backend`）
     - `frontend/` 开头 → 推送 `frontend` 子树（`scripts/subtree-push.sh frontend`）
     - `infrastructure/` 开头 → 推送 `infrastructure` 子树（`scripts/subtree-push.sh infrastructure`）
  3. 只推送有变更的子树，没有变更的子树无需推送，避免无效推送。
  4. 如果多个子树都有变更，分别推送每个有变更的子树。
  5. 单仓库 `origin/main` 每次 commit 后也必须推送（`git push origin main:main`）。
- 上下文压缩与分支约束：上下文超过百分之五十时自动压缩上下文；**禁止切换到子树相关的分支**（如 gitea-frontend/main 等子树上游分支），仅在本地 main 操作，再通过 `subtree-push.sh` 推送。
