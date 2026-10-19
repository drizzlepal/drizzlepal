# 工作流 LOOP 容器节点 —— 技术方案（修订版 v2）

> **v1 → v2 变更**：按最终决策（循环体内支持 MANUAL / 支持并发迭代 / 不限嵌套层数），
> 方案从「外层零改动的复合节点」升级为「**作用域化执行状态模型 + 递归调度器重构**」。
> 规模由 ~6 人天上升至 ~16~18 人天，详见 §9。

---

## 1. 现状与约束

调度器为 **AND-join**：`canExecuteNode` 要求「节点 PENDING 且所有入边来源 SUCCEEDED」。

直接放开环的后果（已验证）：
- `a→b→c→a` 三节点互相等待 → **无一可执行**
- `evaluateStatus()` 在「无 failed / 非全成功 / 无 blocked / 无 running」时**不改状态** → **实例永久 RUNNING（静默挂死）**
- 全环图无入口（`entryKeys()` = 入度 0）

其他既有限制：
- `nodeExecutions: Map<key, 单状态>` —— **无法表达第 N 次迭代**
- `attempts` 是**失败重试**计数，非迭代计数
- `WorkflowInstance` 类注释明确「**线程不安全**，外部需自行同步或使用乐观锁」
- `WorkflowExecutor` 用 `Executors.newFixedThreadPool(8)` + `waitForCompletion()` **轮询等待**

> 故仍采用 **LOOP 容器节点**方案（迭代语义收敛在节点内），但实现路径必须重构。

---

## 2. 核心设计决策（v2）

| # | 决策 | 说明 |
|---|------|------|
| D1 | 迭代语义封装在 **LOOP 节点**内，外层图仍是 DAG | 用户不需要在图上画环；防环校验保留 |
| D2 | `body` 作为 `WorkflowNodeSpec` 一等字段（`WorkflowGraph` 自引用） | 校验/序列化递归复用 |
| D3 | 循环体执行状态**持久化进 `WorkflowInstance`**，采用**作用域路径 key** | MANUAL 跨请求恢复的前提 |
| D4 | 路径编码：`loop1#3.agentA`，可嵌套 `loop1#3.loop2#0.agentB` | 单层扁平 Map，**保持现有数据结构形状** |
| D5 | 调度改为 **ForkJoinPool 递归任务模型**（work-stealing） | 嵌套+并发下避免线程池死锁（§5.4） |
| D6 | 完成后可**回收轮次状态**（`retainIterationState`，**默认 true**）| 逐轮可追溯、可节点级恢复 |
| D7 | 引入**全局执行预算**（实例级总节点执行次数/总时长） | 不限层数下的组合爆炸兜底 |
| D8 | body（含嵌套传递闭包）含 MANUAL 时**自动降级为串行** | 避免同循环多轮同时阻塞等待人工审批 |
| D9 | 轮次状态保留设**上限** `retainedIterationsLimit`，超出仅留摘要 | 控制 `nodes_json` 体积与写放大（§3.6）|

---

## 3. 数据模型

### 3.1 节点类型

```java
public enum WorkflowNodeType { AGENT, MANUAL, DELAY, HTTP, LOOP }
```

### 3.2 `WorkflowNodeSpec` 新增字段

```java
/** 循环体子图；仅 LOOP 节点可非空。 */
private final WorkflowGraph body;
```

### 3.3 LOOP 节点 config

```jsonc
{
  "loopType": "FOR_EACH",                       // FOR_EACH | FIXED_COUNT | WHILE
  "items": "#{input.orderIds}",                 // FOR_EACH：求值为 List
  "count": 3,                                   // FIXED_COUNT
  "whileCondition": "#{variables.more == true}",// WHILE：每轮前求值
  "maxIterations": 100,                         // 必填，1..10000
  "concurrency": 1,                             // 1..32，迭代并发度
  "itemVariable": "item",
  "indexVariable": "index",
  "onIterationFailure": "ABORT",                // ABORT(默认) | SKIP | CONTINUE
  "retainIterationState": true,                 // 默认 true：逐轮逐节点状态落库
  "retainedIterationsLimit": 200,               // 超出后更早轮次仅保留摘要（控存储）
  "collectFrom": ["lastNodeKey"],               // 汇总哪些 body 节点输出（默认出度0节点）
  "timeoutSeconds": 600
}
```

### 3.4 执行状态路径（关键）

`WorkflowInstance.nodeExecutions` 的 key 从「裸 nodeKey」升级为**作用域路径**：

```
根作用域   : "agentA"
1 层循环   : "loop1#3.agentA"
2 层嵌套   : "loop1#3.loop2#0.agentB"
```

- 路径 = `(循环key#迭代序号.)* 节点key`
- **复用现有 `Map<String, WorkflowNodeExecution>`，无需 DDL**
- `WorkflowNodeExecution` 增加 `iteration` 与 `scopePath` 字段（便于 UI/审计展示）

### 3.5 状态保留与回收

| 阶段 | `nodeExecutions` 中该轮条目 | LOOP 节点 output |
|------|---------------------------|------------------|
| 迭代进行中 | 保留（含 BLOCKED/RUNNING） | 累积 `completedCount` |
| 迭代完成 | `retainIterationState=true` 保留；否则**移除** | 写入该轮 `steps` 快照摘要 |
| 循环完成 | 同上策略 | `{ count, iterations:[...], results:[...] }` |

> 回收后仍需支持 UI 展示逐轮结果 → 因此**摘要始终进 output**，
> `retainIterationState=false` 只是不再保留可逐节点细看的完整状态。

---

## 4. 图校验（`WorkflowGraph.validate` 递归化）

```java
private void validate(int depth) {
    validateLevel();                       // 原有：key 唯一、边端点存在、无环
    for (WorkflowNodeSpec node : nodes) {
        if (node.getType() == LOOP) {
            require(nonEmpty(node.getBody()), "LOOP 节点必须包含循环体");
            require(nonEmpty(node.getConfig().get("maxIterations")), "LOOP 必须设置 maxIterations");
            validateIterationBudget(node);          // maxIterations ≤ 10000
            node.getBody().validate(depth + 1);     // 递归（不限层数）
        } else {
            require(node.getBody() == null, "非 LOOP 节点不允许包含循环体");
        }
    }
    if (depth > WARN_NESTING_DEPTH) {
        LogUtils.warn("工作流嵌套层级较深 depth={}，请确认执行预算", depth);
    }
}
```

- **不限层数**，但超过 `WARN_NESTING_DEPTH=5` 记警告
- **发布时做展开量估算**：`∏ maxIterations × body 节点数`，超过阈值（如 100000）拒绝发布并提示

---

## 5. 执行模型（重构核心）

### 5.1 作用域树

```
RootScope(实例)
 ├─ agentA              (普通节点)
 └─ loop1               (LOOP 节点)
     ├─ IterationScope #0 ─ body: a → b → MANUAL.c
     ├─ IterationScope #1 ─ body: a → b → MANUAL.c
     └─ IterationScope #2 ─ ...
```

每个作用域 = 一个"待推进的子图 + 状态查询上下文"。
`canExecuteNode(scope, key)` 的判定在作用域内进行（入边来源取同作用域）。

### 5.2 推进算法（替代原 `execute` 主循环）

```
advance(scope):
  repeat:
    ready = scope 中所有 canExecuteNode == true 且 PENDING 的节点
    for n in ready:
        if n.type == LOOP:
            spawnIterationScopes(n)          # 按 concurrency 分批
        else:
            submit(n)
    waitUntilProgress()                      # 见 §5.4
  until 无 ready 且 无 in-flight 且 无 blocked
```

- **BLOCKED**（MANUAL）不再等于"结束"：作用域保持活跃，实例 `evaluateStatus` → BLOCKED
- 审批 `approve(path, ...)` 把该路径节点置 SUCCEEDED，随后**重新 `advance` 该作用域**，
  必要时向上冒泡到父作用域（迭代结束 → 检查是否继续下一轮 / 循环结束）

### 5.3 上下文隔离与合并（并发安全）

每轮构造独立 `WorkflowContext`：

```java
WorkflowContext bodyCtx = new WorkflowContext(
    instance.getInput(),                              // input：只读共享
    new LinkedHashMap<>(outerVariables)                // variables：深拷贝
        .with(itemVariable, item).with(indexVariable, i),
    new LinkedHashMap<>(),                            // steps：仅本轮 body 输出
    instance.systemContext() + { loopKey, iteration }  // system
);
```

并发合并规则：
- 各轮结果写入 `ConcurrentHashMap<Integer, IterationResult>`（key = 迭代序号）
- **聚合按 index 升序**，保证结果确定性（与并发完成顺序无关）
- 聚合发生在**全部轮次结束后**（或 `retainIterationState` 下逐轮增量写 output）
- `variables` **不跨轮共享**；仅循环结束后由 LOOP 的 Output Mapping 显式写回

### 5.4 调度器重构（必须，否则死锁）

**问题**：现有 `newFixedThreadPool(8)` + `waitForCompletion()` 轮询。
嵌套并发下，父循环任务**阻塞占用** 1 个线程等待子迭代，子迭代又需要线程 →
8 个嵌套循环即可**耗尽线程池 → 死锁**。（Java 17 无法用虚拟线程。）

**方案**：改用 **ForkJoinPool + `RecursiveTask`**：

```java
class LoopTask extends RecursiveTask<LoopResult> {
    protected LoopResult compute() {
        // 分批 fork 子迭代任务（work-stealing，不阻塞占线程）
        List<IterationTask> tasks = chunk(...).stream()
            .map(IterationTask::new).toList();
        tasks.forEach(ForkJoinTask::fork);
        return gatherByIndex(tasks);   // join 不阻塞工作线程（steal 其他任务）
    }
}
```

- 全局共用一个 `ForkJoinPool`（大小 = `max(8, 2×CPU)`），通过 `ForkJoinPool.managedBlock` 处理必须阻塞的场景（如 DELAY）
- 嵌套并发下 work-stealing 天然避免线程饥饿
- `nodeExecutor` 固定池**移除**，统一到 ForkJoinPool

### 5.5 MANUAL in loop（作用域暂停/恢复）

| 环节 | 处理 |
|------|------|
| 暂停 | 该路径节点置 BLOCKED，持久化到 `instance.nodeExecutions`（含 `#i.` 路径）；实例 → BLOCKED |
| 审批 API | `approve(instanceId, path, approve, comment, output)` —— **path 即作用域路径**；为兼容旧调用，若传入裸 key 则自动匹配唯一 BLOCKED 节点 |
| 恢复 | 置 SUCCEEDED → `advance(该作用域)` → 作用域结束了则冒泡父作用域 |
| 多轮同时 BLOCKED | **并发迭代下可能同时出现多个待审批**：实例详情需列出全部待审批项（含 `loop1#2.MANUAL.c` 路径） |
| 并发降级 | body **或其嵌套子图的传递闭包**内含 MANUAL 时，**强制 `effectiveConcurrency=1`**（自动降级串行）；API 返回 `effectiveConcurrency` 供 UI 提示「并发 2 → 实际 1（含人工节点）」 |

### 5.6 终态判定（`evaluateStatus` 扩展）

```
任一失败(且策略为 ABORT) → FAILED
存在 BLOCKED 作用域        → BLOCKED
仍有 RUNNING/in-flight     → RUNNING
所有根作用域节点 SUCCEEDED  → SUCCEEDED
```

> 现有实现的"无任何命中则不改状态"需修正为**显式判定**，避免静默挂死（这也是放开环时暴露的缺陷）。

### 5.7 崩溃恢复

- `resetInterruptedNodes` 需按**作用域路径**复位（`RUNNING → PENDING`）
- LOOP 节点按 `completedCount` 跳过已完成轮次（轮粒度）；
  `retainIterationState=true` 时，未完成轮内的 SUCCEEDED 节点也可跳过 → **节点粒度恢复**
- 副作用重放语义与现有 AGENT/HTTP 重试一致，需在产品上明示

---

## 6. 表达式与引用

- 外层引用循环结果：`#{steps.loop1.output.results}`、`#{steps.loop1.output.count}`
- 轮内引用 body 节点：作用域内直接 `#{steps.a.output.x}`（无需带路径）
- **跨轮引用禁止**（保证隔离性；如需汇总请在循环后用 `results` 数组）
- 待定：是否暴露 `#{system.loopKey}` / `#{system.iteration}`（建议提供，便于条件分支）

---

## 7. 前端设计

| 项 | 内容 |
|----|------|
| 节点类型 | `NODE_TYPE_META` + `LOOP`（图标 `Repeat`），卡片显示「循环 · FOR_EACH · 并发2 · body 3 节点」 |
| 配置面板 | 迭代方式 / 集合表达式 / 次数 / WHILE 条件 / **maxIterations** / **concurrency** / item+index 变量名 / 失败策略 / retainIterationState / collectFrom |
| 循环体编辑 | 「编辑循环体」→ **子对话框递归复用 `FlowgramEditor`**（支持任意层嵌套，面包屑导航 `loop1#3 > loop2`） |
| 类型 | `WorkflowNodeSpec.body?: WorkflowGraph`；`emptyConfig("LOOP")` 默认值 |
| 序列化 | `graphToWorkflowJSON`/`workflowJSONToGraph` 透传 `body`（递归） |
| 实例详情 | LOOP 节点展开显示逐轮结果表（轮次、状态、item、耗时、output），**分页+搜索**；点开单轮可看该轮 steps |
| 待审批 | 多轮 BLOCKED 时列出全部待审批项，标注 `loop1#2.MANUAL.c` 作用域路径 |
| 循环体画布 | body 也是 DAG → 现有 `canAddLine` 防环逻辑**照常生效** |

---

## 8. 资源保护（不限层数必需）

| 保护 | 默认 | 说明 |
|------|------|------|
| `maxIterations` / 循环 | 必填，≤10000 | 单循环硬上限 |
| `concurrency` / 循环 | 1，≤32 | 单循环并发度 |
| **实例总节点执行次数** | 10000 | 全实例累计，超限 FAILED |
| **实例总时长** | 3600000 ms | 超时 FAILED |
| 发布前展开量估算 | ≤100000 | `∏maxIterations × body 节点数`，超限拒绝发布 |
| ForkJoinPool 大小 | `max(8, 2×CPU)` | 全局共享 |

---

## 9. 影响面 & 工作量（v2）

| # | 阶段 | 内容 | 人天 |
|---|------|------|------|
| 1 | 域模型 | LOOP 类型、`body` 字段、递归校验、资源上限校验、发布前展开量估算 | 1 |
| 2 | **执行状态重构** | 作用域路径 key、作用域栈、作用域感知 `canExecuteNode`/`getPrevNodeKeys`、终态判定修正 | 3 |
| 3 | **调度器重构** | ForkJoinPool + RecursiveTask 替换固定池+轮询；DELAY 的 managedBlock | 2 |
| 4 | 循环语义 | FOR_EACH/FIXED_COUNT/WHILE、并发分批、按 index 确定性聚合、失败策略 | 2 |
| 5 | 上下文 | 轮次隔离、并发安全合并、作用域内表达式求值 | 1.5 |
| 6 | MANUAL in loop | 作用域 BLOCKED 持久化、approve/resume 支持路径、多审批语义 | 2 |
| 7 | 崩溃恢复 | 按路径复位、轮粒度/节点粒度续跑 | 1.5 |
| 8 | 前端 | LOOP 节点、配置面板、**递归子编辑器**、逐轮结果 UI、多审批列表 | 3.5 |
| 9 | 测试 | 域单测、执行器（三种 loopType/并发/嵌套）、MANUAL 暂停恢复、崩溃恢复、E2E | 2.5 |
| 10 | 加固 | 资源预算、日志/指标、文档 | 1 |
| | **合计** | | **≈20 人天** |

> v1（不变量：无 MANUAL、串行、≤3 层）约 6 人天。**当前选择使规模扩大约 3 倍**，
> 主要增量在 #2 状态重构、#3 调度器重构、#6 MANUAL 作用域化。

**数据库**：路径 key 仍在既有 JSON 列中 → **无 DDL**（除非要把作用域状态独立成列，不必要）。

---

## 10. 开发顺序（**合并开发**，不单独交付重构切片）

按内部依赖顺序推进，每步完成后跑回归，但不作为独立交付：

| 切片 | 内容 | 可验证成果 |
|------|------|-----------|
| S1 | 域模型 + 校验（§3、§4） | 可保存/加载含循环体的定义（不可执行） |
| S2 | 作用域路径模型 + 调度器 ForkJoinPool 重构（§3.4、§5.1、§5.2、§5.4） | 现有 DAG 工作流回归全绿（**不引入 LOOP**，纯重构） |
| S3 | FOR_EACH + FIXED_COUNT 串行执行（§5.3、§4） | E2E 跑通、逐轮结果正确 |
| S4 | 并发迭代（§5.3 合并、§8 预算） | 并发结果与串行一致（确定性） |
| S5 | MANUAL in loop + 暂停恢复（§5.5、§5.6、§5.7） | 多轮 BLOCKED、审批后继续、崩溃恢复 |
| S6 | WHILE + 不限层嵌套 + 发布前估算 | 嵌套循环 E2E |
| S7 | 前端全套（§7） | UI 可用 |

> 合并开发下，**作用域路径模型 + 调度器重构（步骤 2/3）仍是最大风险点**。
> 这两步完成时（LOOP 尚未接入）建议先跑一次完整回归（现有 21 单测 + 5 集成测试）再叠加循环语义，
> 以便区分「重构回归」与「新功能缺陷」。

---

## 11. 决策记录与遗留点

### 已确认

| 项 | 决策 |
|----|------|
| 循环体内 MANUAL | **一期支持**（需作用域状态持久化） |
| 迭代并发 | **支持**（`concurrency` 1..32） |
| 嵌套层数 | **不限**（超 5 层记警告，靠执行预算兜底） |
| 并发 + MANUAL | **自动降级为串行**（含嵌套传递闭包检测） |
| `retainIterationState` | **默认 true**（逐轮逐节点状态落库） |
| 交付方式 | **合并开发**，不单独交付纯重构切片 |

### 剩余待定（不阻塞开工，可用默认值）

1. `retainedIterationsLimit` 默认 200 是否合适？（影响 `nodes_json` 体积）
2. 实例总执行预算：默认 10000 次 / 3600s 是否合适？
3. `concurrency` 上限 32 是否够？是否与实例总预算联动？
4. WHILE 模式是否也需要 `items`（即 `forEach + while` 组合，过滤迭代）？
5. 是否需要在表达式里暴露 `#{system.loopKey}` / `#{system.iteration}`？

---

## 附：存储影响提醒

`workflow_instance.nodes_json` 为 PostgreSQL `text`（容量充足），但：

- **实例每次更新都整列重写**（MyBatis-Plus update）→ 大循环存在**写放大**
- `retain=true` 时 100 轮 × 5 body 节点 = 500 条节点记录（含 output）→ 可达数百 KB
- 因此需要 `retainedIterationsLimit` 做**轮次级压缩**：超出上限的更早轮次只保留摘要（index/status/item/耗时），
  不保留逐节点明细；摘要始终进 LOOP 节点 output，UI 仍可展示逐轮概况
- 若后续观测到压力，可将轮次明细拆分到独立子表（`workflow_instance_iteration`）—— 当前阶段不必要
