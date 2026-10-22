# review — 代码评审技能沉淀

评审工程师（reviewer）执行 P1 契约评审 / P2 代码审查 + 规范审查时复用的判据、意见类目清单与典型案例。
内容均为**已发生的真实案例**，不写规划。

---

## 一、意见类目清单

按出现频次与风险排序，每条评审意见应归入其中一类：

| 类目 | 典型触发 | 常见级别 |
|---|---|---|
| A. 分层架构违规 | 依赖方向倒置、domain 层出现 Spring/MyBatis/Dubbo 注解 | blocker |
| B. 审计钩子绕过 | mapper.xml 直接写 SQL 绕过 `beforeCreate`/`beforeUpdate` | blocker |
| C. 异常跨层误继承 | 领域异常继承了 `ApplicationException` 等 | major |
| D. 规范门禁违规 | Checkstyle 行宽 / ImportControl / 缺 Javadoc / 未使用导入 | major |
| E. 行为不等价 | 重构/类型修复改变了可观测表现（文案、次数、时机） | blocker / major |
| F. 门禁覆盖盲区 | CI/自证只跑了子集，某 package 的严格口径从未执行 | major |
| G. 类型契约不一致 | ID 类型 string/number 混用、可选字段未收窄 | major / minor |
| H. 命名与一致性 | 与兄弟域/模块命名、结构不一致，但功能正确 | minor |
| I. 工具误报 | `git diff --check` 等工具在 CRLF 文件上的假阳性 | info（不计异议） |

---

## 二、典型案例（如实记录）

### F-01 · 门禁覆盖盲区（major，最易漏）

**现象**：`pnpm --filter @workspace/ui lint` 失败于 3 个未使用变量（该文件 `comment-thread.tsx:219/302/307`），
因该 package 的 lint 脚本为 `eslint . --max-warnings 0`（严格口径）。

**为何此前未被发现**：
- CI（`frontend/Jenkinsfile.ci`）的 `apps` 列表为 `['web', 'ui-docs', 'med-go']`，**不含 `@workspace/ui`**
- dev 自证只跑了 `pnpm lint` 中 `--filter web` 的统计（0 errors/103 warnings），**未覆盖 ui 的严格口径**
- 结论：**「全仓 lint 基线」的说法必须核实到每个 package 的 lint 脚本实际口径**，不能只看聚合数

**判定原则**：此类问题若为**既有、非本轮引入**，按「不因历史遗留阻塞本轮入库」降级为 major 并单列修复单派回 dev；
若为本轮改动引入则为 blocker。

**归属判定方法**：`git show HEAD:<file> | grep -n <符号>`，能命中即证明既有。

---

### F-02 · 工具误报：git diff --check 与 CRLF

**现象**：`git diff --check` 报 `backend/domains/pom.xml:30: trailing whitespace`。

**实证方法**：`git diff -- <file> | cat -A` 观察行尾：若为 `^M$` 则是 CRLF 行结束符被误判；
再用 `grep -c $'\r' <file>` 统计 CR 行数占比，若近乎全文件则证实该文件统一 CRLF，新增行风格正确。

**结论**：保持原文件行结束风格，**不计异议**。同类：`git` 在 LF 视角对 CRLF 文件的其他空白告警。

---

### F-03 · 行为等价复核方法（主会话裁定类改动的必查项）

对「类型修复/重构」类改动，不能只验证类型通过，须逐维度列表对照：

| 维度 | 检查点 |
|---|---|
| 文案 | 成功/失败 toast **字面逐字比对**（含标点、空格） |
| 次数 | 用 `toHaveBeenCalledTimes(n)` 锁定，防双弹/漏弹 |
| 时机 | 异步操作的 `await` 次序（如「先刷新列表还是先 toast」） |
| 波及面 | 是否还有其他调用路径走同一回调（如回复路径也调 `onCreateComment`） |

**可接受的微小差异**：同一微任务链上、毫秒级先后互换（如刷新与 toast 次序对调），
只要数据完成点一致且用户不可观测，可判等价。

---

### F-04 · 测试放水识别（P 门闸重点）

「收紧」与「放水」的实证判据，逐条核对变更：

| 变更形态 | 判定 |
|---|---|
| `getByText(x)` → `getAllByText(x)).toHaveLength(n)` | **收紧**（原断言多匹配时抛错，新断言锁定精确数量） |
| 新增 `expect(x).toBeDefined()` 后再 `x!` | **加强**（缺失时在断言处失败，而非静默 undefined） |
| 新增 `toHaveBeenCalledTimes(1)` | **加强**（锁定无重复调用） |
| 返回类型 `\| null` → `\| undefined` + 泛型显式化 | **中性**（纯类型收窄，断言强度不变） |
| 放宽 props/函数签名以消除类型错误 | **放水**（应优先改调用方，见下） |

**「不放宽公共签名」原则**：遇到类型冲突时，优先调整**调用方**使其满足既有约定
（如布尔 query 在调用处 `String(v)`），而非放宽公共工具/组件的签名。
本轮 `toQueryString` 的 `Record<string, string | number | undefined | null>` 签名即因此保持不变。

**口径核实**：dev 声称「显式列子模块口径，非聚合假绿」时，
须确认命令确实 `-pl` 显式列出且每个子模块均真实执行 surefire 输出 `Tests run` 计数。

---

### F-05 · pom 交叉巡检要点

- **parent 坐标**：三要素齐全；子 pom 的 `parent.groupId` 必须与父 pom 的**自身 `groupId`** 一致
  （曾误写为父的 `artifactId` 前缀致 reactor 无法编译）
- **版本**：一律 `${revision}`，**禁止硬编码**
- **末尾换行**：用 `git diff -- backend/ | grep -c "No newline at end of file"` 批量核实为 0
- **对齐**：与兄弟域 pom 逐字段比对（groupId/artifactId/modules/name）

---

### F-06 · 环境口径偏差 vs 真实违规

单模块直跑 `mvn -f domains/message/domain/pom.xml clean test` 报
`Could not find resource 'settings/pmd-ruleset.xml'`。

**定性方法**：对**未改动的兄弟模块**（如 `domains/audit/domain`）执行同样命令，
若同样失败 → 证明是**环境/配置既有问题**（此处根因：`backend/domains/pom.xml:52` 用相对路径
`settings/pmd-ruleset.xml`，仅在 backend 根目录执行时可解析），**不计入本轮异议**。

**通用纪律**：凡怀疑是环境问题的失败，必须用一个「确信未被本轮改动影响」的对象做对照复现。

---

## 三、评审纪律

1. **零内容编辑**：被审文件绝对不动；修复建议只经 orchestrator 派回 dev。
2. **一切结论带锚点**：`文件:行` 或工具输出原文，不出「大致没问题」。
3. **提交权**：仅 P2 pass 后行使；`git add <显式路径>`，禁 `-A`/`.`；禁 push/amend/rebase。
4. **越界即停**：超出只读 + `docs/reviews/**` + 质量检查通道的请求，立即停止并报告委派对象。
5. **沉淀触发**：出现新型意见类目（如本轮 F-01「门禁覆盖盲区」）、规范口径更新、模板变化 → 更新本文件。
