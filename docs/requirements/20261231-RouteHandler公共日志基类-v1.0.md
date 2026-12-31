---
title: RouteHandler公共日志基类
version: v1.0
date: 2026-12-31
status: 已确认
modules:
  - frontend/apps/web/lib/server/abstract-route-handler.ts
  - frontend/apps/web/lib/server/file-logger.ts
  - frontend/apps/web/app/api/[...path]/route.ts
  - frontend/apps/web/lib/server/strategies/session.ts
  - frontend/apps/web/lib/server/strategies/bff.ts
  - frontend/apps/web/lib/server/strategies/public-share.ts
  - frontend/apps/web/lib/server/strategies/gateway-proxy.ts
  - frontend/apps/web/lib/server/api-dispatch.ts
  - frontend/apps/web/lib/server/strategies/types.ts
  - frontend/apps/web/src/lib/server/abstract-route-handler.test.ts
  - frontend/apps/web/src/lib/server/file-logger.test.ts
previous: []
---

# 需求确认单：RouteHandler公共日志基类

| 版本 | 日期 | 状态 | 变更说明 |
|------|------|------|----------|
| v1.0 | 2026-12-31 | 已确认 | 统一抽象基类覆盖 Route Handler 与四类策略；单次请求通过参数传递日志上下文只输出一条日志；按 scope 分文件夹、按级别分文件全部写入文件 |

**原始需求**：我要routerhandler有个公共抽象父类能输出请求日志的；也希望各策略类（session、BFF、公开分享、网关代理）继承同一个抽象基类，日志按scope分文件夹按级别分文件输出；日志打印所有输出到文件的；1，我要输出一次日志参数传递日志信息，2按推荐

**专业改写**：新增公共抽象基类 `AbstractRouteHandler`（模板方法模式），统一处理请求计时、traceId 解析、结构化日志落盘与未捕获异常兜底。统一入口 Route Handler 与四类策略（session、BFF、public-share、gateway-proxy）均继承该基类。每个请求只输出一条日志：入口 Route Handler 创建日志上下文（`traceId`、`startedAt`、`scope`），作为参数经分发器传给策略；策略处理时回填自己的 scope；最终由基类一次性写入日志文件。日志全部写入文件，按 `logs/<scope>/<level>.log` 组织，不使用 `console.*`。

**涉及领域与术语**：
- 模板方法（Template Method）：父类 `handle(request, logContext?)` 固定请求生命周期（计时 → 调子类 `handleRequest` → 落盘日志 → 异常兜底）；未传 `logContext` 时创建日志上下文并在结束时写一条日志，传入 `logContext` 时在共享上下文下执行且不重复写日志。
- scope：日志归属域，取值为 `api-route`、`session`、`bff`、`public-share`、`gateway-proxy`；对应独立子目录。
- level：日志级别，取值为 `info`、`warn`、`error`；对应独立 `.log` 文件。
- 结构化日志：JSON Lines（每行一条 JSON），追加写入文件。
- traceId：优先取请求头 `x-trace-id`，其次取 Cookie `drizzlepal_trace_id`，均无则生成 UUID。
- 日志上下文（`RequestLogContext`）：入口创建并沿调用链传参的共享对象，包含 `traceId`、`startedAt`、`scope`。

**目标**：Route Handler 与所有策略共享同一套日志基类；单次请求只落一条日志，按最终处理策略的 scope 分目录、按级别分文件输出到磁盘。

**范围**
- 做：
  - 新增 `lib/server/abstract-route-handler.ts`：`AbstractRouteHandler` 抽象类，构造接收 `scope`；提供 `handle(request, logContext?)` 模板方法、`protected abstract handleRequest(request, context)`；日志上下文支持跨层传参，单次请求只写一条日志。
  - 新增 `lib/server/file-logger.ts`：文件日志写入器，目录为 `${API_LOG_DIR ?? path.join(process.cwd(), "logs")}/<scope>/<level>.log`，自动递归建目录、按行追加 JSON、串行化同一文件的写入。
  - `app/api/[...path]/route.ts` 的 `ApiRouteHandler` 继承基类，scope 为 `api-route`；7 个 HTTP 方法委托给 `handle`。
  - 四类策略改为类并继承同一基类，同时实现 `ApiStrategy` 接口：
    - `SessionStrategy`，scope = `session`
    - `BffStrategy`，scope = `bff`
    - `PublicShareStrategy`，scope = `public-share`
    - `GatewayProxyStrategy`，scope = `gateway-proxy`
  - `resolve(pathname)` 返回该路径允许的 HTTP 方法列表；分发器匹配后更新日志上下文 `scope` 并调用 `strategy.handle(request, context)`，策略在共享上下文下执行，不重复输出日志。
  - 新增基类与文件日志单测；更新现有策略/路由测试。
- 不做：
  - 不修改各策略业务逻辑、URL、响应体、状态码、Cookie 行为。
  - 不引入第三方日志库，不使用 `console.log/info/warn/error` 输出请求日志。
  - 不记录请求体、响应体、Cookie、Authorization 等敏感或大体积内容。
  - 不做日志轮转/压缩/按天切分（当前只按 scope 文件夹与级别文件划分）。

**需求细节**
- R1（公共抽象基类）：`AbstractRouteHandler` 为抽象类；`handle(request, logContext?)` 为模板方法，内部调用 `protected abstract handleRequest(request, context)`；子类通过构造参数声明 scope。
- R2（继承范围）：`ApiRouteHandler` 与四类策略类均直接继承 `AbstractRouteHandler`；分发器使用的策略实例即这些类实例。
- R3（日志落盘）：所有日志仅写入文件，不调用 `console.*`。默认根目录为 `process.cwd()/logs`，可通过环境变量 `API_LOG_DIR` 覆盖；文件路径为 `<logDir>/<scope>/<level>.log`，目录不存在时自动创建。
- R4（日志级别规则）：响应的 HTTP 状态码 `< 400` 记为 `info`；`400–499` 记为 `warn`；`>= 500` 或捕获到未捕获异常记为 `error`。
- R5（日志字段）：每条日志为一行 JSON，包含 `time`（ISO 时间）、`level`、`scope`、`method`、`path`（pathname + search）、`status`、`durationMs`、`traceId`；异常时追加 `error.name`、`error.message`、`error.stack`。
- R6（异常兜底）：`handleRequest` 抛出的未捕获异常由入口基类捕获，记为 `error` 日志并返回 `500` JSON `{"message":"服务器内部错误"}`，响应头带 `x-trace-id`。
- R7（单次日志与参数传递）：每个请求只输出一条日志。入口 `handle` 创建 `RequestLogContext`；分发器命中策略后更新 `context.scope = strategy.scope`，并将 `context` 作为参数传给策略 `handle(request, context)`；策略检测到已有上下文时只执行业务、不写日志；最终由入口基类的 `handle` 统一写一条日志。命中策略时 scope 为策略值（如 `session`），未命中策略的 404/405 保持 `api-route`。
- R8（写入失败不影响业务）：日志写入失败不得导致接口失败或返回异常；失败时保持接口原响应（无 console 输出）。

**验收标准**
| 编号 | 对应需求 | 前置条件 | 操作 | 预期结果 | 验证方式 |
|------|----------|----------|------|----------|----------|
| AC1 | R1/R2 | 完成改动 | 检查基类、Route Handler 与四个策略类 | 基类为抽象类含 `handle` + `handleRequest`；`ApiRouteHandler`、`SessionStrategy`、`BffStrategy`、`PublicShareStrategy`、`GatewayProxyStrategy` 均继承同一基类 | 代码检查 + 单测 |
| AC2 | R3/R4/R5 | 将 `API_LOG_DIR` 设为临时目录，请求成功返回 200 | 调用统一 Route Handler | 不产生任何 console 输出；临时目录下对应 scope 生成 `info.log`，内容为合法单行 JSON，含 time/level/scope/method/path/status/durationMs/traceId | 单测 + 文件读取 |
| AC3 | R4/R5 | 同上，分别请求返回 4xx 与 5xx 的处理 | 调用基类 `handle` | 4xx 写入 `<scope>/warn.log`，5xx 写入 `<scope>/error.log`，对应 level 字段正确 | 单测 |
| AC4 | R6 | 子类 `handleRequest` 抛异常 | 调用 `handle` | 返回 500 JSON `{"message":"服务器内部错误"}` 且带 `x-trace-id`；`<scope>/error.log` 记录异常名称/消息/堆栈；无 console 输出 | 单测 |
| AC5 | R5 | 请求头与 Cookie 带不同 traceId | 分别构造请求 | 优先取 `x-trace-id` 头，其次 Cookie `drizzlepal_trace_id`，均无则生成非空 UUID | 单测 |
| AC6 | R2/R7 | 完成改动 | 通过统一入口分别请求 session、BFF、公开分享、通用代理接口 | 每个请求只产生一条日志，位于对应策略 scope 目录下（如 `session/info.log`），`logs/api-route/` 不新增该请求日志 | 单测 + 文件计数 + 接口调用 |
| AC7 | R7 | 请求 `/api/session/unknown` 或错误方法 | 调用统一入口 | 仅 `api-route` scope 生成一条对应级别日志，scope 字段为 `api-route` | 单测 |
| AC8 | R8 | 将 `API_LOG_DIR` 指向不可写路径 | 请求统一入口 | 接口响应正常返回，不因日志写入失败报错或产生 console 输出 | 单测 |
| AC9 | R1-R8 | 完成改动 | 运行 `tsc --noEmit`、受影响单测、`next build`、`next start` 冒烟 | 全部通过（既有无关失败除外）；浏览器/测试访问后磁盘日志目录结构符合预期 | 命令验证 |

**实现方案**：
- `lib/server/file-logger.ts`：导出 `LogLevel`、`ApiLogEntry`、`writeApiLog(entry)`；路径为 `path.join(resolveLogDir(), sanitizeScope(entry.scope), `${entry.level}.log`)`；`mkdir(..., {recursive:true})` 后 `appendFile`；用 `Map<filePath, Promise<void>>` 串行化同一文件的追加；内部 `try/catch` 吞掉写入异常（不 console）。
- `lib/server/abstract-route-handler.ts`：`AbstractRouteHandler` 构造参数 `scope`；`handle(request, logContext?)` 无上下文时创建 `{ traceId, startedAt, scope: this.scope }`，调用 `handleRequest` 成功后按状态码级别写日志；异常时按 error 写日志并返回 500 JSON；有上下文（策略被分发器调用）时直接调用 `handleRequest`，不写日志；`resolveTraceId`、`levelForStatus`、`serializeError` 辅助函数。
- `lib/server/strategies/types.ts`：`ApiStrategy` 增加 `scope` 与 `handle(request, context)`；`ResolvedRoute` 简化为 `{ methods: HttpMethod[] }`；提供 `methodNotAllowedResponse`、`notFoundResponse` 共享响应。
- `lib/server/api-dispatch.ts`：`dispatchApiRequest(request, context)` 按策略表匹配路径与方法；命中方法后设置 `context.scope = strategy.scope` 并调用 `strategy.handle(request, context)`；保留 404/405 语义。
- 策略文件重构为类，`handleRequest` 将 `context.scope` 设为自身 scope 并执行原逻辑：
  - `session.ts`：保留 `SESSION_ROUTES` 表，`resolve` 返回支持的方法列表，`handleRequest` 按 pathname+method 查表执行。
  - `bff.ts`：`resolve` 匹配 `^/api/bff/([^/]+)/([^/]+)$` 返回 `["POST"]`，`handleRequest` 解析 scope/method 后执行原逻辑。
  - `public-share.ts`：`resolve` 匹配 token 返回 `["GET"]`，`handleRequest` 解析 token 后 `proxyBackendRequest`。
  - `gateway-proxy.ts`：`resolve` 匹配 `/api`、`/api/*` 返回全部方法，`handleRequest` 调用 `proxyBackendRequest`。
- `app/api/[...path]/route.ts`：`ApiRouteHandler extends AbstractRouteHandler`，`super("api-route")`，`handleRequest` 调用 `dispatchApiRequest(request, context)`，7 个导出方法统一委托 `handler.handle(request)`。
- 测试：新增 `file-logger.test.ts`、`abstract-route-handler.test.ts`；`src/test/setup.ts` 默认将 `API_LOG_DIR` 指向系统临时目录，避免测试污染工作区；单测中按需覆盖为独立临时目录。

**假设与风险**：
- 日志根目录默认 `process.cwd()/logs`，可用 `API_LOG_DIR` 覆盖；测试环境指向系统临时目录。
- 日志写盘采用每请求 `await` 追加并串行化，保证测试与生产不丢行；高并发下磁盘 IO 会成为请求延迟的一部分。
- 不实现日志轮转，长期运行下 `*.log` 会持续增长；如需按天/大小轮转后续另提需求。

## 验收结果

| 编号 | 结果 | 证据 |
|------|------|------|
| AC1 | 通过 | `AbstractRouteHandler` 含 `handle` 模板方法与 `handleRequest` 抽象方法；`ApiRouteHandler`、`SessionStrategy`、`BffStrategy`、`PublicShareStrategy`、`GatewayProxyStrategy` 均直接继承基类；`abstract-route-handler.test.ts` 验证 |
| AC2 | 通过 | 单测验证 200 请求仅生成 `<scope>/info.log` 一条合法 JSON，字段齐全且 console 四个方法均未被调用 |
| AC3 | 通过 | 单测验证 404 写入 `warn.log`、502 写入 `error.log`，level 字段分别为 warn/error |
| AC4 | 通过 | 单测验证抛出异常时返回 500 `{"message":"服务器内部错误"}`、响应头带 `x-trace-id`，`error.log` 含 error.name/message/stack |
| AC5 | 通过 | 单测验证 traceId 优先级：`x-trace-id` 头 > `drizzlepal_trace_id` Cookie > 生成的 UUID |
| AC6 | 通过 | `proxy-routes.test.ts` 验证 gateway 请求仅写 `gateway-proxy/info.log`、session 请求仅写 `session/warn.log`，`api-route` 目录不存在；`next start` 实测 `/api/crypto/public-key`、`/api/session/refresh`、`/api/bff/content/fetchContentPage`、`/api/public/share/test-token` 分别只写入对应策略目录一条日志 |
| AC7 | 通过 | 单测验证 `/api/session/unknown` 仅在 `api-route/warn.log` 写入一条 scope=api-route 日志；`next start` 实测一致 |
| AC8 | 通过 | `file-logger.test.ts` 将 `API_LOG_DIR` 指向不可写路径，`writeApiLog` 不抛错；接口响应不受影响 |
| AC9 | 通过 | `tsc --noEmit` 通过；受影响 8 个测试文件 61 项全部通过；`next build` 通过；`next start` 冒烟 5 类请求日志目录与文件内容正确；全量 vitest 仅剩 3 个既有无关失败文件（overview-client/canvas-api/markdown-editor-sync） |
