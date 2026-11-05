# 2026-10-22 消息/评论双端遗留改动 — P2 正式代码审查 + 规范审查

- **评审类型**：P2 正式评审（代码审查 + 代码规范审查）
- **评审日期**：2026-10-22
- **评审人**：reviewer（代码评审工程师）
- **评审范围**：`backend/**` 11 个文件 + `frontend/**` 8 改 2 新增 + `.opencode/skills/frontend/SKILL.md`
- **前置状态**：消息/评论域已由 communicate/comments 两条链走到 P3 pass（commit `f28aa9a7` 入库、未 push）；本轮为「文档简化闸提交（`33999f35`）时发现 `git status` 仍有业务代码未入库」后的补审
- **仓库根**：`/home/songyu/data/organization/drizzlepal`

---

## 1. 评审范围（diff 锚点）

### 1.1 实际 `git status --short` 快照（评审起始态）

```
 M backend/domains/message/api/pom.xml
 M backend/domains/message/application/pom.xml
 M backend/domains/message/bootstrap/pom.xml
 M .../message/bootstrap/MessageBootstrap.java
 M backend/domains/message/domain/pom.xml
 M backend/domains/message/infrastructure/pom.xml
 M .../controller/message/MessageController.java
 M .../controller/message/dto/CommentCreateRequest.java
 M .../persistence/repository/MessageRepositoryImpl.java
 M backend/domains/message/pom.xml
 M backend/domains/pom.xml
 M frontend/apps/web/app/(dashboard)/dashboard-shell.tsx
 M frontend/apps/web/components/comment-list.tsx
 M frontend/apps/web/lib/message-api.ts
 M frontend/apps/web/src/__tests__/comment-list.test.tsx
 M frontend/apps/web/src/__tests__/comment-thread.test.tsx
 M frontend/apps/web/src/__tests__/message-list.test.tsx
 M frontend/apps/web/vitest.config.ts
 M frontend/packages/ui/src/components/comment-thread.tsx
?? .opencode/skills/frontend/SKILL.md
?? frontend/apps/web/app/(dashboard)/messages/page.tsx
```

**口径更正（与派单 brief 的差异，已实测确认）**：

| brief 描述                                                       | 实际路径                                                | 依据                                                                                                                                               |
| ---------------------------------------------------------------- | ------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------- |
| `frontend/apps/web/components/dashboard-shell.tsx`（或实际路径） | `frontend/apps/web/app/(dashboard)/dashboard-shell.tsx` | `git status` 实测；`components/` 下无此文件，见 `grep -rn "PERSONAL_NAV_ITEMS" frontend/apps/web/` 仅命中 `app/(dashboard)/dashboard-shell.tsx:52` |

其余 20 项与 brief 一致。

### 1.2 后端 diff 逐项（11 文件，+19/−14）

**pom 组（7 项）**：6 个 message pom 的 `parent.groupId` 由 `com.drizzlepal.domains.message` 修正为 `com.drizzlepal.domains`；`backend/domains/pom.xml` 新增 `<module>message</module>`。

**java 组（4 项）**：

- `MessageRepositoryImpl.java:98` — 抽出 `notOwner` 局部变量（原行 122 字符 > 120）
- `CommentCreateRequest.java:20` — 全参构造器补 Javadoc
- `MessageController.java:31` — 移除未使用导入 `jakarta.validation.Valid`
- `MessageBootstrap.java:3,4` — 移除 slf4j import/logger/启动日志

### 1.3 前端 diff 逐项（8 改 2 新增，+71/−21）

见 `git diff --stat`：`dashboard-shell.tsx +14/−2`、`comment-list.tsx +8/−9`、`message-api.ts +4/−1`、`comment-list.test.tsx +35`、`comment-thread.test.tsx +9/−2`、`message-list.test.tsx +2/−2`、`vitest.config.ts +2`、`comment-thread.tsx +4/−2`，加 2 个未跟踪新增。

---

## 2. 机器验证（实证锚点）

**前置说明**：本轮 `mise exec -- pnpm/mvn` 质量检查通道**可用**，未再被权限层拦截（对照：此前 `d6c00b4c` 轮次曾因权限被拦而改为人工审查）。以下均为本次实跑输出。

### 2.1 后端

| 检查项                     | 命令                                                                                                                                   | 结果                                                                           |
| -------------------------- | -------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------ |
| 质量门禁（含 Checkstyle）  | `mvn -s settings/settings.xml -f pom.xml -Pchecks -pl domains/message/{api,application,domain,infrastructure,bootstrap} clean compile` | **BUILD SUCCESS**，5/5 模块 SUCCESS，每模块 `You have 0 Checkstyle violations` |
| 单元测试（显式子模块口径） | `-pl domains/message/domain,domains/message/application clean test`                                                                    | **45 绿**：domain 7 + application 15 + infrastructure 23                       |
| 全量根 reactor             | `-Pchecks -Dmaven.test.skip=true clean compile`                                                                                        | **BUILD SUCCESS**（后台跑完）                                                  |

**测试口径核实（P 门闸重点）**：dev 声称「用显式列子模块口径，非聚合假绿」。实测 `-pl` 显式列出 5 个模块，且 `domain`/`application`/`infrastructure` 各自 `clean test` 均真实执行 surefire 并输出 `Tests run` 计数（7 / 15 / 23），**未依赖聚合 reactor 的空跑假绿**。可信。

**环境口径偏差（非本次引入）**：单模块直跑 `-f domains/message/domain/pom.xml clean test` 会失败于
`Could not find resource 'settings/pmd-ruleset.xml'`。根因是 `backend/domains/pom.xml:52` 与 `backend/domains/.flattened-pom.xml:57` 把 `<ruleset>settings/pmd-ruleset.xml</ruleset>` 写作**相对路径**，仅在 backend 根目录执行时才能解析。对 `domains/audit/domain` 直跑复现同样失败 → **既有环境/配置问题，不是本次改动引入**，不计入本轮异议。

### 2.2 前端

| 检查项                   | 命令                                    | 结果                                                                                                                               |
| ------------------------ | --------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| typecheck（web）         | `pnpm --filter web typecheck`           | **0 errors**（原 7）                                                                                                               |
| typecheck（ui）          | `pnpm --filter @workspace/ui typecheck` | **0 errors**                                                                                                                       |
| lint（web）              | `pnpm --filter web lint`                | **0 errors / 103 warnings**（与 dev 声称基线一致）                                                                                 |
| test                     | `pnpm --filter web test --run`          | **15 files / 103 tests passed**（原 101 + 新增 2）                                                                                 |
| build                    | `pnpm --filter web build`               | `✓ Compiled successfully in 1009ms` + `Finished TypeScript in 23.7s` + `✓ Generating static pages (31/31)`，路由表含 `ƒ /messages` |
| **lint（ui，严格口径）** | `pnpm --filter @workspace/ui lint`      | **FAILED** — 3 warnings 触发 `--max-warnings 0` → exit 1                                                                           |

---

## 3. 后端审查：7 节规范 + 10 条红线逐条核对

### 3.1 目录结构（第 1 节）

`backend/domains/message/` 下 `api`/`application`/`domain`/`infrastructure`/`bootstrap` 五子目录齐备，各带独立 `pom.xml`；源码根包 `com.drizzlepal.domains.message.<层>` 统一。**合规**。
`main` 源码 34 个 java 文件分布在五层，包结构与 auth 域同构。

### 3.2 类职责（第 2 节）

- **api**：`MessageApiService`（唯一接口，无实现、无 `@Service`、无 SQL）→ **合规**
- **application**：`MessageServiceImpl` 做事务编排 + DO↔DTO；`MessageAssembler`/`CommentAssembler` 转换 → **合规**
- **domain**：`Message`/`Comment` 聚合根 + 3 个领域异常 + `port` 仓储端口 → **合规，无 Spring/MyBatis/Dubbo 注解**
- **infrastructure**：`MessageController`（DTO↔Command 转换 + 调应用服务）、`*RepositoryImpl`、`*DOAssembler`、`MessageApiServiceImpl`（`@Component` + `@DubboService`）、`MybatisPlusConfig`/`MessageApplicationConfig` → **合规**
- **bootstrap**：仅 `MessageBootstrap` 一个 `main`，无业务组件 → **合规**

### 3.3 类继承（第 3 节）

| 类                        | 父类                                                  | 结论         |
| ------------------------- | ----------------------------------------------------- | ------------ |
| `Message` / `Comment`     | `AbstractAuditableAggregate`                          | ✅（红线 3） |
| `MessageDO` / `CommentDO` | `BaseAuditDO`                                         | ✅           |
| `MessageRepositoryImpl`   | `BaseMybatisPlusRepository<MessageMapper, MessageDO>` | ✅（红线 4） |
| `CommentRepositoryImpl`   | `BaseMybatisPlusRepository<CommentMapper, CommentDO>` | ✅           |
| `MessageController`       | `AbstractInfrastructureController`                    | ✅（红线 5） |
| `MessageApiServiceImpl`   | `AbstractApiService`                                  | ✅（红线 8） |
| `MessageServiceImpl`      | `AbstractApplicationService`                          | ✅           |

### 3.4 接口继承（第 4 节）

- 领域仓储端口 `*Repository` → ✅
- `MessageApiService` 继承 `ApiService`（标记接口）→ ✅
- Mapper 继承 `InfrastructureMapper<DO>` → ✅
- **Assembler**：`MessageDOAssembler` 实测为 `final` 类 + 私有构造器 + 静态 `toDataObject`/`toDomain`，实现 `InfrastructureAssembler` 标记接口（第 9 条红线）→ ✅

### 3.5 命名（第 5 节）

`*ApiService` / `*ApiServiceImpl` / `MessageServiceImpl` / `*RepositoryImpl` / `*Assembler` / `*Controller` / `*Request` / `*Config` / `*Exception` / `MessageBootstrap` 全部符合模式；包名 `com.drizzlepal.domains.message.<层>[.子包]` 统一。**合规**。

### 3.6 注释 / Javadoc（第 6 节）

中文 Javadoc 齐备，含 `@param`/`@return`/`@throws`；`CommentCreateRequest` 全参构造器本轮补齐 Javadoc（本轮 4 项 java 修复之一）→ **合规**。

### 3.7 红线 10 条

| #   | 红线                                                                                            | 结论 | 依据                                                                                                                                                                                                                                                                                                |
| --- | ----------------------------------------------------------------------------------------------- | ---- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 1   | 写操作走仓储钩子，禁 mapper.xml 绕审计                                                          | ✅   | 全域无 `mapper.xml`（`infrastructure/src/main/resources` 仅 `application.yml` + `db`；`grep -rn "mapper" application.yml` 无命中）。写操作全部经 `saveOrUpdate`/`softDeleteById`/`mapper.updateById` + `beforeCreate`/`beforeUpdate`                                                                |
| 2   | DO 审计字段齐全，操作人取 `tokenContextProvider.getUserId().orElseGet(()->null)`                | ✅   | `MessageRepositoryImpl:113/134/166/178/186`、`:134/:149`（`markAllReadByReceiverId`）均 `tokenContextProvider.getUserId().orElseGet(()->null)`；`beforeCreate` 写 createdBy+updatedBy，`beforeUpdate` 保留 existed 的 createdBy/deletedBy/deletedAt 并写 updatedBy，`deleteById` 前置 `markDeleted` |
| 3   | 聚合根继承 `AbstractAuditableAggregate`                                                         | ✅   | `Message.java:7`、`Comment.java`                                                                                                                                                                                                                                                                    |
| 4   | Repository 继承 `BaseMybatisPlusRepository`，构造 `super(mapper)`                               | ✅   | `MessageRepositoryImpl:21/40`                                                                                                                                                                                                                                                                       |
| 5   | Controller 继承 `AbstractInfrastructureController`，无业务逻辑                                  | ✅   | `MessageController:36`，仅 `currentUserId()` + DTO→Command 转换                                                                                                                                                                                                                                     |
| 6   | 异常按层继承正确基类                                                                            | ✅   | 3 个领域异常（domain/exception/）继承 `DomainException`；**application/infrastructure 层无任何自定义异常子类**（`grep` 无命中）→ 不存在跨层误继承                                                                                                                                                   |
| 7   | 分页用 `PageResult`                                                                             | ✅   | `MessageService.java:27,58` 返回 `PageResult<MessageDTO>` / `PageResult<CommentDTO>`；Controller 返回 `ResponseEntity<PageResult<...>>`                                                                                                                                                             |
| 8   | Dubbo 命令/结果 `Serializable`；实现类 `@Component` + `@DubboService` 继承 `AbstractApiService` | ✅   | `MessageApiServiceImpl.java` 实测 `@Component` `@DubboService` ` implements MessageApiService`                                                                                                                                                                                                      |
| 9   | Assembler `final` + 私有构造 + 静态方法 + 标记接口                                              | ✅   | `MessageDOAssembler.java:11-15`                                                                                                                                                                                                                                                                     |
| 10  | 配置类继承 `AbstractInfrastructureConfig`；`@MapperScan` 仅在本域 MybatisPlusConfig             | ✅   | `MybatisPlusConfig.java:9-11`、`MessageApplicationConfig.java:11-12` 两个 `@Configuration` 均 `implements InfrastructureConfig`；`@MapperScan` 仅出现在 `MybatisPlusConfig`                                                                                                                         |

**后端规范结论：7 节 + 10 条红线全部合规，无 blocker / major。**

### 3.8 本轮 4 项 java 修复复审

1. **`MessageRepositoryImpl:98`** — `boolean notOwner = existed != null && !receiverId.equals(existed.getReceiverId());` 逻辑与原表达式 `!receiverId.equals(existed.getReceiverId())` **严格等价**（原表达式位于 `existed == null || ...` 短路之后，`existed` 必非空；此处显式加 `!= null` 更保守，不改变结果）。行 98 现长 **89 字符 < 120** → Checkstyle 实测 0 violations。**通过**。
2. **`CommentCreateRequest:20-31`** — 补中文 Javadoc，无代码语义变更。**通过**。
3. **`MessageController:31`** — 移除 `jakarta.validation.Valid`。核实：该 Controller **全部 5 个端点均无 `@Valid` 注解**（`listMessages`/`markRead`/`markAllRead`/`listComments`/`createComment` 均只用 `@RequestParam`/`@PathVariable`/`@RequestBody`），校验实际由 `request.validate()`（`CommentCreateRequest:178` 调用）与手写 `if` 承担 → 删除未使用导入**不改变任何运行时校验行为**。**通过**。
4. **`MessageBootstrap:3,4`** — 移除 slf4j。核实 `backend/settings/import-control.xml`：根级**未** `allow org.slf4j`，仅 `domains.audit.infrastructure`、`commons.web`、`commons.logging`、`commons.ai`、`commons.agent` 放行了 `slf4j`/`lombok`。`domains.message.bootstrap` 不在放行名单 → 原先确实违规。现文件与 `DrizzlepalDomainsAuditBootstrap` 形态一致（仅 `@EnableDubbo` + `@SpringBootApplication` + 空 `main`）。**通过**。

> 附注：auth/agentic/combined 域 bootstrap 用 `lombok.extern.slf4j.Slf4j`，因 `lombok` 在 import-control 根级被 allow（`line 20`），属另一条合法路径；message 域选择「移除日志」与 audit 域对齐，同样合规且更简。

### 3.9 pom 交叉巡检（专项）

| 检查点               | 结果                                                                                                                                          |
| -------------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| parent 三要素完整    | ✅ 6 个 message pom 与 `domains/pom.xml` 均含 `groupId`/`artifactId`/`version`                                                                |
| 版本走 `${revision}` | ✅ 全部 `<version>${revision}</version>`，**无硬编码版本**（符合 AGENTS.md「never hardcode versions in module POMs」）                        |
| 与兄弟域对齐         | ✅ `domains/message/pom.xml` parent = `com.drizzlepal:drizzlepal-domains`，`groupId` = `com.drizzlepal.domains`，与 `audit`/`resume` 完全一致 |
| 子模块组             | ✅ `api`/`bootstrap` 等子 pom 的 `groupId` = `com.drizzlepal.domains.message`，与 `audit/api`（`com.drizzlepal.domains.audit`）同构           |
| 末尾换行             | ✅ `git diff -- backend/` 中 `No newline at end of file` 计数为 **0**，7 个 pom 均已补换行                                                    |
| 尾随空白             | ⚠️ `git diff --check` 报 `backend/domains/pom.xml:30: trailing whitespace`                                                                    |

**尾随空白判定：误报，不计异议。** 依据：`git diff -- backend/domains/pom.xml \| cat -A` 显示新增行为 `+        <module>message</module>^M$`，行尾 `^M` 为 **CRLF 行结束符**；`grep -c $'\r' backend/domains/pom.xml` 得 **71/72 行**含 CR，即该文件全文件统一 CRLF，新增行与既有行一致。git 在 LF 视角下把 CR 误判为尾随空白。**保持原文件行结束风格正确，无需修改。**

---

## 4. 前端审查

### 4.1 规范（eslint / prettier）

- `pnpm --filter web lint` → **0 errors / 103 warnings**，与 dev 声称基线逐项一致（抽检 `chat-panel.tsx:39` exhaustive-deps、`port-client.tsx:7` unused-vars 等均为既有告警，非本次引入）
- `pnpm --filter @workspace/ui typecheck` → 0 errors
- **但** `pnpm --filter @workspace/ui lint` → **FAILED**（见 4.4 / 意见 F-01）

### 4.2 行为等价裁定复核（主会话裁定项 — 重点）

主会话裁定：采纳 `comment-list.tsx` 改动，依赖 `CommentThread` 自身 try/catch 兜底。要求确认**可观测表现等价**（文案、时机、toast 次数），而非仅类型通过。

**改动前后对照**（`git show d6c00b4c -- frontend/apps/web/components/comment-list.tsx` 为改动前原文）：

| 维度                    | 改动前（旧 `handleCreate`）            | 改动后（新 `handleCreate` + `CommentThread.handleCreate`）  | 等价性          |
| ----------------------- | -------------------------------------- | ----------------------------------------------------------- | --------------- |
| 成功文案                | `toast("发表成功")`（comment-list 内） | `toast("发表成功")`（`comment-thread.tsx:237`）             | ✅ **一字不差** |
| 失败文案                | `toast("发表失败，请稍后再试")`        | `toast("发表失败，请稍后再试")`（`comment-thread.tsx:240`） | ✅ **一字不差** |
| 成功 toast 次数         | 1                                      | 1（`created` 非空才 toast，见 `:235` 守卫）                 | ✅              |
| 失败 toast 次数         | 1                                      | 1（catch 分支）                                             | ✅              |
| 双弹风险                | 无                                     | 无（comment-list 已移除自身 toast，`:68-70` 注释明示）      | ✅              |
| `loadComments` 刷新时机 | `await createComment` 后刷新第 1 页    | 同样在 `await createComment` 后、返回前刷新第 1 页（`:75`） | ✅ **完全一致** |
| 清空输入框              | CommentThread `setContent("")`         | 同（`:234`）                                                | ✅              |

**路径核实**：`CommentList` 把 `handleCreate` 作为 `onCreateComment` 传入 `CommentThread`（`comment-list.tsx:110`）；`CommentThread` 顶层表单 `onSubmit={handleCreate}`（`:323`），内部 `await onCreateComment?.({...})`（`:229`），拿到非空 `created` 后 `setContent("")` → `onCommentChange?.(created)` → `toast("发表成功")`（`:234-238`）。**闭环成立**。

**刷新次序的一个细微差异（非阻断）**：旧代码是「toast 成功 → 再刷新列表」，新代码是「先刷新列表 → 再 toast 成功」（因刷新发生在 `comment-list` 的 `handleCreate` 内、toast 在其返回后的 `CommentThread` 内）。两者都在同一 `await createComment` 之后、同一微任务链上，**列表数据刷新时机与完成点一致，toast 仅在毫秒级先后上互换**，用户不可观测。**判定：可观测表现等价，符合主会话裁定。**

**回复路径未被波及**：`CommentThread.handleReplySubmit`（`:252-278`）同样调用 `onCreateComment?.({...parentId})`，因此回复也会走到 `comment-list.handleCreate`；成功后 toast 文案为 `toast("回复成功")`（`:269`），失败为 `toast("回复失败，请稍后再试")`（`:272`）。与改动前旧逻辑一致（旧逻辑同样是 `onCreateComment` 抛错才进 catch）。**等价**。

### 4.3 `/messages` 页面 completeness

`frontend/apps/web/app/(dashboard)/messages/page.tsx`（34 行，未跟踪新增）：

- ✅ **异步 RSC**：`export default async function MessagesPage`，`searchParams: Promise<MessagesSearchParams>` 并 `await searchParams` —— 符合 AGENTS.md「Pages 是 async RSC，`searchParams` 是 `Promise`」
- ✅ **`export const dynamic = "force-dynamic"`**：消息为按用户实时数据，避免静态化，正确
- ✅ **分页解析**：`parsePositiveInt(params.page) ?? 1`、`?? 20`，复用 `@workspace/commons/utils/parse`（核实该函数正确：`!value → null`，`parseInt` 后 `> 0` 才返回）
- ✅ **数据流**：`fetchMessages`（`lib/message-api.ts`，含 `"use server"` 组合根）→ `result.records/total/page/size` → 以 `initial*` props 传给客户端组件 `MessageList`
- ✅ **路由可达**：`next build` 路由表实测含 `ƒ /messages`；`DashboardShell` 的 `PERSONAL_NAV_ITEMS` 提供 `/messages` 入口
- ✅ **无 BFF 违规**：未新增 `app/api/message/**` 路由处理器，走 `lib/<domain>-api.ts` server action 正轨

**与兄弟页的差异（minor，见 F-03）**：兄弟页（tags/port）把客户端组件放在 `./components/<domain>-client.tsx`，本页直接用 `@/components/message-list`（应用级共享组件）。因 `MessageList`/`CommentList` 定位为可复用业务组件（多处嵌入），此为合理选择，仅作一致性提示。

### 4.4 Bell 导航语义

```ts
const PERSONAL_NAV_ITEMS: NavItem[] = [
  { key: "messages", label: "消息中心", icon: Bell, href: "/messages" },
];
const visibleNavItems = [...AUTH_NAV_ITEMS.filter(权限), ...PERSONAL_NAV_ITEMS];
```

- ✅ **类型合规**：`NavItem` 实测要求 `{ key, label, icon: React.ComponentType<{size?: number}>, href? }`，`Bell` 为 lucide 图标且接受 `size`，满足
- ✅ **语义正确**：Bell 为消息中心通用惯例图标，label「消息中心」与路由 `/messages` 一致
- ✅ **定位合理**：消息属「个人级」功能，不依赖 admin 权限，故置于 `AUTH_NAV_ITEMS`（走 `hasResourceAccess` RBAC 过滤）**之外**无条件追加 —— 语义划分正确
- ✅ **选中态可用**：`selectedKey` 逻辑 `find(item.href === pathname)?.key ?? [0].key`，访问 `/messages` 时 `href === pathname` 命中 → 高亮正常
- ⚠️ **登录门禁（minor，见 F-02）**：`DashboardShell` 要求 `hydrated && canAccessAuth`（`hasAuthCenterAccess` = 有 permissionIds 或 roleIds）才渲染，且 `useEffect` 未登录时 `router.replace("/")`。因此 `/messages` 仅对「具备认证中心权限的登录用户」可见，普通登录用户会被踢回 `/`。这与「消息中心是个人功能」的语义定位存在张力。

---

## 5. 意见清单

### F-01 · major · `@workspace/ui` lint 门禁失败（3 个未使用变量）

**文件:行**

- `frontend/packages/ui/src/components/comment-thread.tsx:219` — `'isOwnComment' is assigned a value but never used`
- `frontend/packages/ui/src/components/comment-thread.tsx:302` — `'handlePageChange' is assigned a value but never used`
- `frontend/packages/ui/src/components/comment-thread.tsx:307` — `'hasMore' is assigned a value but never used`

**依据（实测输出）**

```
$ mise exec -- pnpm --filter @workspace/ui lint
/home/songyu/data/organization/drizzlepal/frontend/packages/ui/src/components/comment-thread.tsx
  219:9  warning  'isOwnComment' is assigned a value but never used
  302:9  warning  'handlePageChange' is assigned a value but never used
  307:9  warning  'hasMore' is assigned a value but never used
✖ 3 problems (0 errors, 3 warnings)
ESLint found too many warnings (maximum: 0).
```

```
$ mise exec -- pnpm lint     # 根 turbo lint
 Tasks:    14 successful, 15 total
Failed:    @workspace/ui#lint
 ERROR  run failed: command  exited (1)
```

- `frontend/packages/ui/package.json:8` → `"lint": "eslint . --max-warnings 0"`
- `frontend/package.json:8` → `"lint": "turbo lint"`（故根 lint 会级联执行上述严格口径）
- `frontend/Jenkinsfile.ci:26-29` → CI `Lint` 阶段 `sh "pnpm --filter ${env.APP} lint"`；`apps`（15 个）含 `@workspace/ui`

**是否本次引入：否（既有）。** 对照 `git show HEAD:frontend/packages/ui/src/components/comment-thread.tsx | grep -n` 得三处变量在 HEAD 版本即已存在（行 217/300/305），本轮 diff 仅改动 `:95-99` 与 `:174-179` 的 children 收窄，未触碰这三个变量。

**定位**：这是**入库前就存在、被此前轮次遗漏**的门禁红线（`@workspace/ui` 的 `--max-warnings 0` 严格口径此前未被执行/未被 CI 覆盖到 web 之外的 app）。派单 brief 中「前端 lint 0 errors/103 warnings 基线」仅统计了 `--filter web`，未覆盖 `@workspace/ui`。

**判定：major（不阻断本轮提交）**，理由：

1. 非本次改动引入，属历史遗留，不应阻塞本轮 21 个文件的入库；
2. 但它使 `frontend-ci-*` 的 `@workspace/ui` job 变红，是真实门禁风险。

**建议修法（派回 frontend-dev，可作为独立修复单）**：

- `isOwnComment`（`:219-220`）：确认是死代码则删除；若原本意图是给「非本人评论不显示删除按钮」做二次兜底，则应实际使用（当前删除按钮已由 `CommentItem` 内 `isOwn` 判断，故该变量冗余 → 删）。
- `handlePageChange`（`:302-305`）：未被 `onPageChange` 调用路径使用 → 删除，或接入分页按钮（当前分页走 `loadMore`，`onPageChange` 传入但 `CommentList` 的 `handlePageChange` 只调 `loadComments`，`CommentThread` 内部 `handlePageChange` 未被引用）。
- `hasMore`（`:307`）：计算了 `comments.length < total` 却未用于「查看更多」按钮的 `disabled`（`:422` 用的是 `page * size >= total`）→ 删除，或改用 `hasMore` 作为 disabled 条件（语义更直接）。

---

### F-02 · minor · `/messages` 的登录门禁与「个人功能」语义存在张力

**文件:行** — `frontend/apps/web/app/(dashboard)/dashboard-shell.tsx:63-71`

**依据**：

```ts
React.useEffect(() => {
  if (hydrated && !canAccessAuth && !isContentDetail) router.replace("/");
}, [canAccessAuth, hydrated, isContentDetail, router]);
if (!hydrated || (!canAccessAuth && !isContentDetail)) return null;
```

`canAccessAuth = hasAuthCenterAccess(user)`（`auth-context.tsx:34-37`，要求 `permissionIds.length > 0 || roleIds.length > 0`）。

**影响**：仅有有效会话但未被授予任何 admin 权限的普通登录用户访问 `/messages` 会被重定向到 `/`，消息中心实际只对「认证中心管理员」开放 —— 与 `PERSONAL_NAV_ITEMS`（个人级、免 RBAC）的命名与定位不一致。

**建议修法**：两条路径择一（建议由主会话/产品裁定，不在本轮强改）：

- (a) 若消息中心确为全员功能：把 `/messages` 纳入免门禁白名单（仿 `isContentDetail` 的正则判定模式），使其仅需 `hydrated && user`；
- (b) 若仅管理员可用：把 `PERSONAL_NAV_ITEMS` 改名为 `ADMIN_EXTRA_NAV_ITEMS` 之类，消除命名误导。

**不阻断**：当前行为与改动前一致（门禁逻辑本轮未改），仅为一致性提示。

---

### F-03 · minor · 页面客户端组件放置位置与兄弟域略有差异

**文件:行** — `frontend/apps/web/app/(dashboard)/messages/page.tsx:3`

**依据**：AGENTS.md 约定「passes `initial*` props to a page-local client component (`.../components/<domain>-client.tsx`)」；本页用的是应用级共享组件 `@/components/message-list`，而兄弟页 `tags/page.tsx:4`、`port/page.tsx:4` 用 `./components/<domain>-client.tsx`。

**判定**：**可接受**。`MessageList`/`CommentList` 需在多处复用（如内容详情页嵌入评论），放 `apps/web/components/` 更合理。仅登记为一致性观察项，不建议改动。

---

### F-04 · minor · `MessageBootstrap` 移除启动日志后与兄弟域观感不一致

**文件:行** — `backend/domains/message/bootstrap/src/main/java/com/drizzlepal/domains/message/bootstrap/MessageBootstrap.java`

**依据**：改动后与 `DrizzlepalDomainsAuditBootstrap` 完全同构（✅ 合规，且修复了 ImportControl 违规）。但 auth/agentic/combined 域保留了 `@Slf4j` 启动日志（走 `lombok` 放行路径）。

**判定**：**可接受**——两种写法均合规，message 域与 audit 域对齐是合理解。仅登记观察项。

---

### F-05 · info · 后端单模块直跑 pmd-ruleset 相对路径问题（既有，非本轮引入）

**依据**：`mvn -f domains/message/domain/pom.xml clean test` → `Could not find resource 'settings/pmd-ruleset.xml'`；对 `domains/audit/domain` 直跑同样失败。根因 `backend/domains/pom.xml:52` 用相对路径 `settings/pmd-ruleset.xml`。

**建议**：后续可统一为 `${maven.multiModuleProjectDirectory}/settings/pmd-ruleset.xml` 或 `${session.executionRootDirectory}/...`，提升单模块可调试性。**不计入本轮异议，不阻断。**

---

## 6. 测试放水核查（P 门闸重点）

逐项核对「是否把测试改松」：

| #   | 改动                                                                                                                         | 判定                                                                                                                                                            |
| --- | ---------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 14  | `message-list.test.tsx` 未读 `getByText("未读")` → `getAllByText("未读")).toHaveLength(2)`；已读 2 → 3                       | ✅ **收紧**。原 `getByText` 在多匹配时会抛错，属脆断言；改为计数断言后锁定了精确渲染数量（1 条消息 → 1 个行内 Badge + 1 个 Tab Badge = 2）。实测 103 tests 全绿 |
| 19  | `comment-list.test.tsx` 新增 2 个测试（「成功恰好 toast 一次」含 `toHaveBeenCalledTimes(1)`、「失败由 CommentThread 提示」） | ✅ **新增且有效**。`toHaveBeenCalledTimes(1)` 直接锁定「无双弹」，是对主会话裁定的有效回归保护                                                                  |
| 19  | `submitButtonOf` 返回类型 `\| null` → `\| undefined`，泛型显式化                                                             | ✅ 纯类型收窄，断言强度不变                                                                                                                                     |
| 20  | `comment-thread.test.tsx` 类型收窄 + `expect(replyButton).toBeDefined()` 前置断言                                            | ✅ **加强**。前置断言让「按钮缺失」在断言处即失败，而非退化为 `undefined` 静默跳过                                                                              |
| —   | 后端测试改动                                                                                                                 | ✅ **本轮后端 diff 无任何测试文件改动**（`git diff --stat -- backend/` 仅 pom + 4 个 main java）                                                                |

**结论：未发现任何测试放水；两处计数变更与两处类型收窄均为收紧或加强。**

---

## 7. 总结论

# ✅ pass（可提交）

**判定依据**：

1. **后端**：7 节规范 + 10 条红线逐条核对**全部合规**；`-Pchecks` 5 模块全 SUCCESS、每模块 0 Checkstyle violations；45 个单测（显式子模块口径）全绿；全量根 reactor BUILD SUCCESS；pom 交叉巡检（三要素完整 / `${revision}` / 末尾换行）全部通过；`git diff --check` 的尾随空白告警经 `cat -A` 实证为 CRLF 误报。
2. **前端**：typecheck 7→0 errors；`--filter web` lint 0 errors/103 warnings 与基线一致；103 tests passed（含 2 个新增有效测试）；`next build` 全绿且路由表含 `ƒ /messages`；**主会话裁定的行为等价性已逐维度复核通过**（文案一字不差、toast 次数 1、刷新时机一致、无双弹）。
3. **测试放水核查**：无放水，4 处测试相关变更均为收紧/加强。
4. **遗留**：1 条 major（F-01 `@workspace/ui` lint `--max-warnings 0` 失败）经 `git show HEAD:` 实证为**既有问题、非本轮引入**，按「不因历史遗留阻塞本轮入库」原则降级处理，单列修复建议派回 frontend-dev；4 条 minor/info 均为一致性提示，不阻断。

**commit 后仍需跟进（交 orchestrator 派单）**：

- **F-01（major）**：`@workspace/ui` 3 个未使用变量导致 `frontend-ci-@workspace/ui`（或含 ui 的级联 job）变红 → 派 **frontend-dev** 独立修复单。
- 建议在 CI 的 app 列表中确认 `@workspace/ui` 是否有独立 job；若无，根部 `pnpm lint` 仍会因 turbo 级联而失败，需一并确认。
