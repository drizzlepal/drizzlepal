---
title: RouteHandler公共日志基类
version: v1.1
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
previous:
  - docs/requirements/20261231-RouteHandler公共日志基类-v1.0.md
---

# 需求确认单：RouteHandler公共日志基类

| 版本 | 日期 | 状态 | 变更说明 |
|------|------|------|----------|
| v1.0 | 2026-12-31 | 已确认 | 统一抽象基类覆盖 Route Handler 与四类策略；单次请求通过参数传递日志上下文只输出一条日志；按 scope 分文件夹、按级别分文件全部写入文件 |
| v1.1 | 2026-12-31 | 已确认 | 在保留文件落盘的基础上，同一行日志同时按级别输出到控制台（`console.info`/`console.warn`/`console.error`） |

**原始需求**：控制台也输出一下吧

**专业改写**：在 v1.0 单次日志与文件落盘的基础上，日志输出改为双写：同一条 JSON 日志在写入 `<logDir>/<scope>/<level>.log` 的同时，按日志级别输出到控制台——`info` 用 `console.info`、`warn` 用 `console.warn`、`error` 用 `console.error`。仍保证每个请求只产生一条日志。

**涉及领域与术语**：
- 双写：控制台输出与文件落盘共用同一份日志条目（同一 JSON 字符串）。
- 模板方法、scope、level、traceId、日志上下文（`RequestLogContext`）沿用 v1.0 定义。

**目标**：Route Handler 与四类策略共享同一传入日志上下文，单次请求只写一条日志，并同时输出到控制台与按 scope/级别划分的文件。

**范围**
- 做：
  - 在 `lib/server/file-logger.ts` 新增 `emitApiLog(entry)`：按 level 调用对应 console 方法输出单行 JSON，并调用 `writeApiLog(entry)` 写入文件。
  - `AbstractRouteHandler` 改用 `emitApiLog` 输出日志。
  - 更新单测覆盖控制台输出与文件输出一致。
- 不做：
  - 不修改 v1.0 的抽象基类继承关系、单次日志参数传递机制、文件路径与级别规则。
  - 不记录请求体、响应体、Cookie、Authorization。
  - 不做日志轮转。

**需求细节**
- R1-R8：沿用 v1.0（抽象基类、继承范围、文件落盘、级别规则、日志字段、异常兜底、单次日志参数传递、写入失败不影响业务），其中文件写入失败时仍不抛错；控制台输出异常同样不影响接口响应。
- R9（双写）：`emitApiLog` 按 level 选择 `console.info` / `console.warn` / `console.error` 输出与文件内容完全一致的 JSON 行；每个处理器每次调用只输出一条。

**验收标准**
| 编号 | 对应需求 | 前置条件 | 操作 | 预期结果 | 验证方式 |
|------|----------|----------|------|----------|----------|
| AC1 | R1-R8 | 完成改动 | 回归 v1.0 的 AC1-AC9 | 基类继承、单次日志、scope 目录、级别文件、traceId、异常兜底与写入失败容错均保持通过 | 单测 |
| AC2 | R9 | `API_LOG_DIR` 为临时目录，请求返回 200 | 调用基类 `handle` | `console.info` 被调用一次，参数为单行 JSON；同时 `test-scope/info.log` 有一行内容与之相同；`console.warn`/`console.error` 未被调用 | 单测 |
| AC3 | R9 | 同上，分别返回 404 与 500 | 调用基类 `handle` | 404 调用 `console.warn` 且写 `warn.log`；500/异常调用 `console.error` 且写 `error.log` | 单测 |
| AC4 | R9 | 通过统一入口请求策略接口 | 捕获控制台输出与日志文件 | 每次请求只输出一条控制台日志、只写一条文件日志，scope 一致 | 单测 + 接口调用 |
| AC5 | R9 | 完成改动 | 运行 `tsc --noEmit`、受影响单测、`next build` | 全部通过（既有无关失败除外） | 命令验证 |

**实现方案**：
- `lib/server/file-logger.ts`：新增 `emitApiLog(entry)`，按 level 选择 console 方法输出 `JSON.stringify(entry)`，随后 `await writeApiLog(entry)` 落盘。
- `lib/server/abstract-route-handler.ts`：`writeRequestLog` 改调 `emitApiLog`。
- 测试：更新 `abstract-route-handler.test.ts` 断言控制台输出（含级别方法选择与文件内容一致），补充 `file-logger.test.ts` 的 `emitApiLog` 测试。

**假设与风险**：
- 控制台输出采用单行 JSON，与文件内容一致，便于日志系统同时采集 stdout/stderr。
- 日志写入失败仍不影响接口响应；控制台方法本身若被替换为抛错实现，同样不影响响应（沿用 try/catch 或调用包裹）。

## 验收结果

| 编号 | 结果 | 证据 |
|------|------|------|
| AC1 | 通过 | v1.0 相关单测（基类继承、单次日志、scope/level 文件、traceId、异常兜底、写入失败容错）全部通过 |
| AC2 | 通过 | `abstract-route-handler.test.ts` 断言 200 请求仅调用 `console.info` 一次且参数与 `info.log` 内容一致，`console.log/warn/error` 未调用 |
| AC3 | 通过 | `abstract-route-handler.test.ts` 断言 404 调用 `console.warn` 并写 `warn.log`，502 调用 `console.error` 并写 `error.log`；异常用例断言 `console.error` 参数与 `error.log` 一致 |
| AC4 | 通过 | `next start` 实测 `/api/crypto/public-key`、`POST /api/session/refresh` 各输出一条控制台 JSON 与一条文件 JSON，内容逐字一致 |
| AC5 | 通过 | `tsc --noEmit` 通过；受影响 8 个测试文件 63 项全部通过；`next build` 通过 |
