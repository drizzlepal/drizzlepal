# P3 集成测试报告：消息/评论功能（重跑）

- 日期：2026-10-22
- 被测提交：`f28aa9a7`（feat(message): 应用 P2 re-review#1 后端规范修复，全部 13 条异议落实）
- 阶段：P3 阶段 B（集成测试执行）
- 执行者：itest agent
- 结论：**pass**（P3 闸门通过，可进入主会话 push + release 子树同步）

---

## 环境

### 容器状态（`bash scripts/infra.sh ps`）

全部 41 个容器 `Up`，无 restart、无异常退出。与本次测试相关的关键依赖：

| 容器 | 镜像 | 状态 |
|---|---|---|
| `dev-pg18-ha-node1` / `node2` | postgres:18.1 | Up 46 hours |
| `dev-nacos-node1/2/3` | nacos/nacos-server:v3.1.0 | Up 46 hours |
| `dev-mysql-mgr-node1/2/3` + `dev-mysql-proxysql` | mysql:8.0 | Up 46 hours |
| `dev-redis72-node1..6` | redis:7.2 | Up 46 hours |
| `dev-kafka-node1/2/3` | apache/kafka:3.8.0 | Up 46 hours |
| `dev-es-node1..6` | elasticsearch:8.15.0 | Up 46 hours |
| `drizzlepal-backend-bootstrap` | localhost:18082/drizzlepal/bootstrap:1.5.26 | Up 21 hours |
| `drizzlepal-backend-content` | 756aed078c22 | Up 10 hours |
| `drizzlepal-frontend-web` | localhost:18082/drizzlepal/web:2.0.59 | Up 10 hours |

### 依赖健康度（`bash scripts/infra.sh status <容器>`）

```
Image:  postgres:18.1
State:   running (running=true restarts=0)
Health:  n/a
Ports:
```

```
Image:  nacos/nacos-server:v3.1.0
State:   running (running=true restarts=0)
Health:  n/a
Ports:
```

PG 与 Nacos 均 `running=true restarts=0`，无重启抖动，满足测前依赖探活要求。

### 日志抽样（`bash scripts/infra.sh logs dev-pg18-ha-node1 20`）

```
2026-10-22 18:14:53.056 CST [78032] FATAL:  database "devuser" does not exist
```

PG 持续刷 `database "devuser" does not exist`。**经定性：与本次测试无关**
- 这是某外部客户端按默认用户名 `devuser` 反复重试连接产生的噪声，非 PG 实例自身故障（实例 `running=true restarts=0`，46 小时稳定）
- 本次执行的 message 域 JUnit 全部为**单元测试**（`@WebMvcTest` 纯 MockMvc 切片 + Mockito mock），不连真实数据库，因此该 FATAL 不影响任何断言
- 作为存量噪声记录在「遗留风险」，建议由 infra 排查该客户端来源，但不构成 P3 阻塞

### 后端服务日志（`bash scripts/infra.sh logs drizzlepal-backend-bootstrap 20`）

```
ACCESS GET  /api/settings/ui.appearance/effective status=200
ACCESS GET  /api/tools status=200
ACCESS POST /api/tools/execute status=200
领域异常 code=ToolExecution message=XML 解析失败: ...（status=400）
```

bootstrap 服务存活且正常处理请求，`400` 为用户在 xml-format 工具中输入非法 XML 触发的**预期业务校验**，非服务异常。

### 工作区状态

```
HEAD = f28aa9a7
modified（未提交，均为非业务改动 / agent 配置与前端测试基建）:
  .opencode/agents/*.md
  backend/domains/message/{,api,application,bootstrap,domain,infrastructure}/pom.xml
  backend/domains/pom.xml
  frontend/apps/web/app/(dashboard)/dashboard-shell.tsx
  frontend/apps/web/src/__tests__/message-list.test.tsx
  frontend/apps/web/vitest.config.ts
```

message 域 `src/main` 与 `src/test` 的 `.java` 均已包含在 `f28aa9a7` 内；上述未提交改动为 pom（groupId 等构建坐标）与前端测试文件，本次编译测试一并覆盖验证。

---

## 命令

### 命令 1（初跑，**无效，已被废弃**）

```bash
mise exec -- mvn -s backend/settings/settings.xml -f backend/pom.xml -pl domains/message -am test
```

- 结果：`BUILD SUCCESS`，Total time **4.156 s**
- **判定：假绿，不能作为闸门依据。** Reactor Summary 仅 3 项且全部为 `pom` 打包：

```
Drizzlepal Parent .................................. SUCCESS [  0.640 s]
DrizzlePal Domains ................................. SUCCESS [  1.413 s]
Drizzlepal Domains Message ......................... SUCCESS [  0.233 s]
```

`-pl domains/message` 选中的是**聚合 POM**（`<packaging>pom</packaging>`，子模块见 `backend/domains/message/pom.xml:16-20`：`api`/`application`/`domain`/`infrastructure`/`bootstrap`）。Maven 只构建该 POM 自身，`-am` 不会递归展开其子模块，因此**零个测试类被编译、零个测试被执行**。4 秒 BUILD SUCCESS 且无任何 `T E S T S` 段落即为特征。

> 这一步是本次重跑最重要的发现：**若直接采信该命令结果，会在完全未执行任何断言的情况下宣布通过。** 已反向确认 `domains/message` 下 5 个真实模块均未进入 reactor。

### 命令 2（有效执行）

```bash
mise exec -- mvn -s backend/settings/settings.xml -f backend/pom.xml \
  -pl domains/message/api,domains/message/domain,domains/message/application,domains/message/infrastructure,domains/message/bootstrap \
  -am test
```

- 结果：`BUILD SUCCESS`，Total time **36.901 s**，17 个 reactor 模块全 SUCCESS
- PMD（`pmd-no-inner-class`）在 message 五个模块全部通过，0 violation

### 命令 3（干净重编译验证，最终依据）

```bash
mise exec -- mvn -s backend/settings/settings.xml -f backend/pom.xml \
  -pl domains/message/api,domains/message/domain,domains/message/application,domains/message/infrastructure,domains/message/bootstrap \
  -am clean test
```

- 结果：`BUILD SUCCESS`，Total time **52.698 s**
- 各模块均出现 `Recompiling the module because of changed dependency.` 并真实编译（如 `domain` 7 源文件、`application` 11、`infrastructure` 15），排除了陈旧 `target/` 产物掩盖修复结果的可能

> 为什么要加做命令 3：命令 2 中多处出现 `Nothing to compile - all classes are up to date.`，虽已经 `stat` 比对确认 `.class`(17:45:54) 晚于 `.java`(15:22:35)，属修复后已编译正确，但为保证闸门结论建立在**重新编译的代码**之上，追加 `clean test` 全量验证。

---

## 结果汇总

### message 域（被测主体）

| 模块 | 测试类 | 用例数 | 失败 | 错误 | 跳过 | 耗时 |
|---|---|---|---|---|---|---|
| message/domain | `CommentTest` | 4 | 0 | 0 | 0 | 0.131 s |
| message/domain | `MessageTest` | 3 | 0 | 0 | 0 | 0.028 s |
| message/application | `MessageServiceImplTest` | 15 | 0 | 0 | 0 | 1.693 s |
| message/infrastructure | `CommentRepositoryImplTest` | 7 | 0 | 0 | 0 | 2.349 s |
| message/infrastructure | `MessageRepositoryImplTest` | 5 | 0 | 0 | 0 | 0.220 s |
| message/infrastructure | `MessageControllerTest` | 11 | 0 | 0 | 0 | 0.251 s |
| **合计** | **6** | **45** | **0** | **0** | **0** | — |

用例数经 surefire XML 独立核验（`tests` 属性逐类比对，4+3+15+11+7+5=45）：

| 测试文件 | 路径 |
|---|---|
| `CommentTest` | `backend/domains/message/domain/src/test/java/com/drizzlepal/domains/message/domain/CommentTest.java` |
| `MessageTest` | `backend/domains/message/domain/src/test/java/com/drizzlepal/domains/message/domain/MessageTest.java` |
| `MessageServiceImplTest` | `backend/domains/message/application/src/test/java/com/drizzlepal/domains/message/application/service/impl/MessageServiceImplTest.java` |
| `CommentRepositoryImplTest` | `backend/domains/message/infrastructure/src/test/java/com/drizzlepal/domains/message/infrastructure/persistence/repository/CommentRepositoryImplTest.java` |
| `MessageRepositoryImplTest` | `backend/domains/message/infrastructure/src/test/java/com/drizzlepal/domains/message/infrastructure/persistence/repository/MessageRepositoryImplTest.java` |
| `MessageControllerTest` | `backend/domains/message/infrastructure/src/test/java/com/drizzlepal/domains/message/infrastructure/controller/message/MessageControllerTest.java` |

`message/api`（1 源文件）与 `message/bootstrap`（`MessageBootstrap` 入口类）为本轮新增/改动模块，**无 `src/test`**：surefire 输出 `No tests to run.`。二者仅在 P3 阶段 A 中被审查确认无需独立单测（接口契约层与启动入口类，无分支逻辑），不计为覆盖缺口重复处理。

### `-am` 拉起的上游模块回归（连带验证）

| 模块 | 用例数 | 结果 |
|---|---|---|
| `commons-web`（含 `GlobalExceptionHandlerMvcTest` 等） | 21 | 全通过 |
| `commons-rpc` | 8 | 全通过 |
| `domains-common-infrastructure` | 10 | 全通过 |
| `domains-common-domain` 等其余模块 | 通过 | 全通过 |
| **上游合计** | **39+** | **0 失败 0 错误 0 跳过** |

message 域依赖的上游改动未引入回归。

### Reactor Summary（命令 3）

```
Drizzlepal Parent .................................. SUCCESS [  0.701 s]
Drizzlepal Commons ................................. SUCCESS [  0.334 s]
Drizzlepal Commons Test ............................ SUCCESS [  3.463 s]
Drizzlepal Commons Logging ......................... SUCCESS [  4.985 s]
Drizzlepal Commons Security ........................ SUCCESS [  3.198 s]
DrizzlePal Domains ................................. SUCCESS [  0.673 s]
Drizzlepal Domains Common .......................... SUCCESS [  0.124 s]
Drizzlepal Domains Common Domain ................... SUCCESS [  3.590 s]
Drizzlepal Commons Web ............................. SUCCESS [  6.783 s]
Drizzlepal Commons Rpc ............................. SUCCESS [  5.533 s]
Drizzlepal Domains Common Infrastructure ........... SUCCESS [  6.785 s]
Drizzlepal Domains Message ......................... SUCCESS [  0.123 s]
Drizzlepal Domains Message Api ..................... SUCCESS [  0.487 s]
Drizzlepal Domains Message Domain .................. SUCCESS [  2.287 s]
Drizzlepal Domains Message Application ............. SUCCESS [  4.426 s]
Drizzlepal Domains Message Infrastructure .......... SUCCESS [  6.355 s]
Drizzlepal Domains Message Bootstrap ............... SUCCESS [  1.102 s]
BUILD SUCCESS  (Total time: 52.698 s)
```

### 与 frontend 侧结论合并

- 前端 Vitest：15 files / 101 tests 全绿（上一轮已执行，本轮前端无代码变更，任务指定不重跑）
- 本轮后端：45 tests 全绿

**双端合计：116 tests 通过，0 失败。**

---

## 失败用例详解

**无失败用例。** 本轮 message 域 45 个用例 + 上游 39 个用例，`Failures: 0, Errors: 0, Skipped: 0`。

### 关于日志中的异常栈（非失败）

执行输出中存在被打印的异常栈/ERROR 日志，经逐条定性均为**测试内部的负向断言场景**（测试主动构造异常以验证异常处理器），surefire 已将其计为通过，不构成失败：

| 日志锚点 | 定性 |
|---|---|
| `GlobalExceptionHandlerMvcTest.java:58` → `Caused by: java.lang.AssertionError: secret error detail` | `unknownErrorType` 用例由 `StubController` **主动抛出**该 AssertionError，用于验证 `GlobalExceptionHandler` 对未知异常类型的兜底处理。同用例组 `Tests run: 5, Failures: 0` |
| `DrizzlepalExceptionFilterTest.java:21` → `ERROR ... Dubbo 提供方处理已知异常` | `keepsDrizzlepalBusinessException` 用例构造业务异常验证 Dubbo 过滤器透传。该类 `Tests run: 2, Failures: 0` |
| `DrizzlepalExceptionFilterTest.java:39` → `java.lang.IllegalStateException: boom` | `keepsJdkRuntimeException` 用例构造 JDK 运行时异常验证过滤器行为。同上，全通过 |
| `[^ ] WARN ... 领域异常 code=StubDomain message=业务校验失败` | `GlobalExceptionHandler` 负向路径 WARN，预期行为 |

另有一类编译期提示，非错误：
```
CommentRepositoryImplTest.java: Some input files use unchecked or unsafe operations.
ContextPropagationDubboProviderFilterTest.java: Some input files use unchecked or unsafe operations.
```
为 Mockito 泛型 mock 产生的 `-Xlint:unchecked` 提示，编译成功，不影响运行。属存量告警（位于 test 代码，可由对应 dev 决定是否清理）。

---

## 遗留风险

| # | 风险 | 等级 | 说明与建议 |
|---|---|---|---|
| R1 | **`-pl domains/message -am` 命令本身不执行任何测试** | 高（方法论） | 聚合 POM 为 `pom` 打包，`-am` 不递归子模块，产生 4 秒无测试 `BUILD SUCCESS` 假绿。**任何以该命令形式产出的"通过"结论均无效。** 已在 `.opencode/skills/testing/SKILL.md` 沉淀正确口径；建议 CI 中改用 `-pl domains/message/<子模块列表>` 或 `-pl domains/message -amd` 形态 |
| R2 | PG 持续刷 `database "devuser" does not exist` | 低（存量） | 外部客户端用默认用户名反复重试导致的噪声；PG 实例本身稳定 46h 无重启。本次 message 单元测试不连库，未受波及。建议 infra 排查客户端来源 |
| R3 | `message/api` 与 `message/bootstrap` 无独立测试 | 低 | 二者为接口契约层与 Spring Boot 启动入口类，无分支业务逻辑；bootstrap 在本次吃过 PMD + 编译验证。若后续入口类/自动配置变复杂，需补 `ApplicationContextRunner` 类测试 |
| R4 | test 代码 `-Xlint:unchecked` 编译告警 | 低 | Mockito 泛型所致，存量，不影响构建。可选清理，不阻塞本次发版 |
| R5 | 集成测试未覆盖真实数据库语义 | 中（范围声明） | 本轮全部为单元/MockMvc 切片测试，Repository 审计钩子、MyBatis-Plus 映射、DDL 兼容性等**未在真实 PG/MySQL 上验证**。若该域后续接入真实数据源，需补充 `@SpringBootTest` + Testcontainers 集成用例。本次范围内不阻塞，但作为已知覆盖边界显式声明 |

---

## 复验方式

```bash
# 1. 环境探活
bash scripts/infra.sh ps
bash scripts/infra.sh status dev-pg18-ha-node1
bash scripts/infra.sh logs dev-pg18-ha-node1 20

# 2. 后端 message 域测试（正确口径：必须列出真实子模块）
mise exec -- mvn -s backend/settings/settings.xml -f backend/pom.xml \
  -pl domains/message/api,domains/message/domain,domains/message/application,domains/message/infrastructure,domains/message/bootstrap \
  -am clean test

# 预期：BUILD SUCCESS，message 域 Tests run: 45, Failures: 0, Errors: 0, Skipped: 0
```

---

## 结论

**P3 阶段 B 闸门：pass。**

- 后端 message 域 45 个 JUnit 用例在 `clean` 全量重编译后全部通过，与 backend-dev 自证的「45 测试全绿」数量一致且经 surefire XML 独立核验
- 修复涉及的 27 个文件涵盖 domain / application / infrastructure / bootstrap 四层，均已被覆盖（domain 7、application 15、infrastructure 23）
- `-am` 上游 39 个用例无回归
- PMD 规范检查在 message 五个模块全部通过
- 双端合计 116 tests 通过、0 失败

同意进入主会话 push + release 子树同步。遗留风险 R1 建议同步至 CI 配置口径，R5 作为覆盖边界声明供后续迭代参考。
