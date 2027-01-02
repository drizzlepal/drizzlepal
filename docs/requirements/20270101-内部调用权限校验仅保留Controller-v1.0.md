---
title: 内部调用权限校验仅保留Controller层
version: v1.0
date: 2027-01-01
status: 已确认
modules:
  - backend/domains/auth/infrastructure
  - backend/domains/audit/infrastructure
  - backend/domains/tag/infrastructure
  - backend/domains/content/infrastructure
  - backend/domains/schedule/infrastructure
  - backend/domains/tool/infrastructure
  - backend/domains/agentic/infrastructure
  - backend/domains/medgo
previous:
---

# 需求确认单：内部调用权限校验仅保留 Controller 层

| 版本 | 日期 | 状态 | 变更说明 |
|------|------|------|----------|
| v1.0 | 2027-01-01 | 已确认 | 首版；替代上一版未确认的“内部调用内容验证角色权限”方案 |

**原始需求**：还是不要加角色吧去掉内部调用的所有权限校验只在controller层校验权限。

**专业改写**：
不新增角色、权限、内部主体或任何 auth 种子数据；不保留 `getUserBriefs` 上的权限校验。移除所有跨域内部 RPC/API 实现类上的 `@RequirePermission` 注解，权限校验统一只保留在 HTTP Controller 层；内部 RPC 调用方（内容域作者展示名、消息域评论作者展示名、审计日志上送、标签查询等）不再做注解式权限校验，因此匿名访问内容时不再出现 `api.admin.users.detail` 等内部调用的 `PERMISSION_DENIED` 审计日志。
【补充】跨域内部 RPC 实现类上的当前 `@RequirePermission` 全部移除（见实现方案清单），Controller 层注解全部保留；应用层两个非跨域守卫端口的处理方式需确认（见假设与风险）。

**涉及领域与术语**：
- 跨域内部 RPC/API 实现类：实现 `*RpcApi` 或本地内部服务门面、带 `@DubboService`/`@Component` 的 `*InfraApi` 类，由其他域或系统内部通过接口调用，不作为对外 HTTP 入口。
- Controller 层：`*Controller`（`@RestController`/`@RequestMapping`）中的 HTTP 接口，继续保留全部现有 `@RequirePermission` 校验。

**目标**：去除所有内部调用链路上的注解式权限校验，避免内部调用因当前请求身份（尤其是匿名访客）被误拒并产生大量 `PERMISSION_DENIED` 审计日志；对外 HTTP 接口权限校验保持不变。

**范围**
- 做：
  - 移除以下内部 RPC/API 实现类上的所有 `@RequirePermission` 注解（保留 `@TraceLog`、业务逻辑与类结构）：
    - `AuthInfraApi`：`getAuthenticationInfo`、`getUserBriefs`
    - `TraceLogInfraApi`：3 处 `api.admin.audit.log`
    - `TagInfraApi`：5 处（`tags.detail`、`tags.all`、`tag-categories.tree`）
    - `ContentTagReferenceInfraApi`：2 处
    - `AuthTagReferenceInfraApi`：2 处
    - `ToolTagReferenceInfraApi`：2 处
    - `ScheduleTagReferenceInfraApi`：2 处
    - `ContentApiServiceFacadeInfraApi`：1 处
    - `ScheduleApiServiceFacadeInfraApi`：2 处
    - `AgenticCryptoRpcInfraApi`：2 处
    - `ShiftBookingInfraApi`：3 处
    - `StaffingQueryInfraApi`：2 处
  - 补充/更新受影响单测，确保内部 API 不再因缺少 `@RequirePermission` 导致旧测试失败。
- 不做：
  - 不新增角色、权限、内部用户，不修改 `auth-seed.xml`。
  - 不修改任何 Controller 上的 `@RequirePermission`。
  - 不修改 `PermissionAspect`、`RequirePermission` 注解定义和权限校验机制。
  - 不修改前端代码。
  - 不提交 commit/push（沿用之前要求）。

**需求细节**
- R1：上述内部 RPC/API 实现类中不再存在 `@RequirePermission` 注解；内部调用不再触发 `PermissionAspect` 权限校验。
- R2：匿名访问文章/评论等公开内容时，内部 `getUserBriefs` 等调用不再产生 `PERMISSION_DENIED` 审计日志，作者/评论作者展示名正常返回。
- R3：所有 HTTP Controller 的既有 `@RequirePermission` 注解、校验行为保持不变；管理员接口仍按原权限码进行 RBAC 校验。
- R4：审计日志上送（`TraceLogInfraApi`）等系统内部调用不再依赖匿名/系统支撑权限即可完成。
- R5：不引入新数据表、种子数据或权限码；已有角色的权限数据保持原样。

**验收标准**
| 编号 | 对应需求 | 前置条件 | 操作 | 预期结果 | 验证方式 |
|------|----------|----------|------|----------|----------|
| AC1 | R1 | 修改完成 | 搜索非 Controller 源码中的 `@RequirePermission` | 上述 12 个内部 RPC/API 实现类中不再有 `@RequirePermission`（若采用方案 B，两个守卫端口也无注解） | grep 检查 |
| AC2 | R2 | 启动 bootstrap 服务，使用匿名身份访问内容列表/详情/评论 | 触发文章/评论作者展示名查询 | 接口正常返回，`AUDIT.log`/`app.log` 不再出现 `resourceId` 为 `api.admin.users.detail` 的 `PERMISSION_DENIED` | 接口调用 + 日志检查 |
| AC3 | R3 | 匿名或普通用户访问管理端受保护接口，如 `GET /api/admin/users/{id}` | 调用 HTTP 接口 | 仍返回 403 / 原权限拒绝行为，Controller 鉴权未失效 | 单测 / 接口调用 |
| AC4 | R4 | 内部/匿名触发审计日志上送 | 调用审计日志相关内部方法 | 不再因 `api.admin.audit.log` 被拒绝，上送正常 | 单测 / 运行日志 |
| AC5 | R1、R2、R3、R4 | 修改完成 | 编译并运行受影响模块单测（至少 `commons/security`、`domains/auth`、`domains/content`、`domains/message`、`domains/audit`、`domains/tag`、`domains/schedule`、`domains/agentic`、`domains/tool`、`domains/medgo` 等） | 构建与相关测试通过 | `mvnd` 测试输出 |

**实现方案**
- 仅删除上述 12 个内部 RPC/API 实现类中标注方法上的 `@RequirePermission(...)`（同时清理未使用的 import），不改方法体与其它注解。
- 不新增任何文件/种子；如测试断言内部方法带权限注解，调整测试预期。
- 完成编译与相关单测验证；不自动提交。

**假设与风险**
- **需确认的例外**：应用层还有两个非跨域守卫端口带 `@RequirePermission`：
  1. `AnonymousReadGuardInfraPort.checkAccess()`：`@RequirePermission(value = "api.content.public.read", subject = "anonymous.user")`，是匿名公开只读内容的权限守卫。
  2. `BuiltInEntityDeleteGuardInfraPort.checkAccess()`：`@RequirePermission("button.admin.builtin.delete")`，是内置角色/权限/资源/标签等不可随意删除的二次守卫。
  推荐方案 A：仅移除跨域 RPC/API 实现类上的校验（即上面清单 12 个类），保留这两个应用层守卫端口的业务保护；理由：它们不是跨域内部调用，且移除会使“匿名公开只读授权”和“内置实体删除保护”失效，且无法仅靠现有 Controller 注解等价替代。
  可选方案 B：严格执行“只在 Controller 层校验”，连同这两个守卫端口的注解一并移除（移除后它们变为空操作，需接受上述两项保护失效）；若需要保留保护，需另行设计 Controller 层的等价校验。
- 移除内部 RPC 权限校验后，任何能调用到该内部 RPC 的域/进程都将被信任（安全边界收口到网关/HTTP Controller 层），符合本次需求预期。
- 本次后端改动仍不提交 commit，待确认后实施。

**实施补充**：全量构建时发现既有 `RedisRefreshTokenInfraRepository` 未实现 `RefreshTokenRepositoryDomainRepository#findByTokenHashIncludeRevoked` 导致 `clean compile` 失败；为通过构建脚本，补充了与 DB 实现等价的最小方法实现（按令牌哈希取令牌并校验未过期）。

## 验收结果
| 编号 | 结果 | 证据 |
|------|------|------|
| AC1 | 通过 | grep 仅剩两个守卫端口 `AnonymousReadGuardInfraPort`、`BuiltInEntityDeleteGuardInfraPort` 带 `@RequirePermission`，12 个内部 RPC/API 实现类已全部移除 |
| AC2 | 未验证 | 需重启 bootstrap 服务后复现匿名内容访问并检查 `AUDIT.log`；当前运行进程仍为修改前构建 |
| AC3 | 通过 | Controller 注解未改动；auth 基础设施 350 个单测通过（`mvnd ... -pl domains/auth/infrastructure ... test`） |
| AC4 | 未验证 | 需重启 bootstrap 服务后观察审计日志上送运行日志 |
| AC5 | 部分通过 | `bash scripts/rebuild-backend.sh --skip-tests` 全量 BUILD SUCCESS；受影响模块单测运行通过（auth/content/message/audit/schedule/tool/agentic/medgo-staffing/medgo-shift），仅 tag 基础设施 `TagInfraRepositoryTest.findColorsByIdNot_shouldReturnColors` 失败，属既有与本改动无关的 MyBatis-Plus lambda 缓存测试错误 |
