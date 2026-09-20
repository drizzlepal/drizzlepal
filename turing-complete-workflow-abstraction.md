# 图灵完备工作流模式抽象设计

> 一份可移植的工作流中间表示（IR），支持"静态骨架 + 有界结构化控制流 + 受控环 + 动态图灵完备孤岛"混合架构，可被 DolphinScheduler、Airflow、Temporal、Pi、LangGraph 等不同执行引擎解释执行。

---

## 一、设计目标与原则

### 1.1 目标

1. **表达力覆盖两端**：既能表达传统 DAG 编排的确定性流程，也能表达 Agent 驱动的无界推理循环。
2. **可分析性最大化**：让工作流中"可以被静态证明一定终止"的部分尽可能多，只把不可判定的风险收敛到最小、最明确的边界内。
3. **引擎无关**：结构（拓扑、依赖、控制流、约束）与执行细节（具体用 Pi 还是 LangGraph、具体 LLM 调用方式）解耦。
4. **契约优先**：不同引擎实现同一节点类型时，只保证输入输出契约一致，不假设执行路径一致。

### 1.2 核心原则（贯穿全文）

> **工作流本身就是一张普通有向图，节点和边都允许构成环——环不需要被包装进任何特殊的"容器节点"里。判断风险等级的标准是两个正交的问题：(1) 这个环的迭代次数是否有界（有没有一条带硬上限的回边）；(2) 环内是否含有非确定性推理（是否含 `agent_island`）。**

这是对早前设计的一次简化：曾经考虑过用一个专门的 `condition_loop` 容器节点去装"次数未知但确定性可复现"的循环，但这其实是把图论里一个自然存在的结构（**环**）人为包了一层没必要的壳。真正需要表达的东西只有两件事：

- **一个环，需要有一条能走出去的边**（否则是死循环）。
- **一个环，需要有一条带迭代/时长上限的回边**（否则无法给出工程终止保证）。

这两件事都可以直接标注在**普通的节点和边**上，不需要引入新的节点类型。`condition_loop` 不再是一种要手写的 schema，而是**静态分析阶段自动识别出来的一种图案（pattern）**：一个强连通分量（SCC），只要它满足"有出口边 + 有带上限的回边"，就被识别、分类、纳入风险报告——这跟"识别出一段代码是尾递归"是同一种思路，不需要程序员专门写一个 `TailRecursionBlock` 语法结构。

所有节点/图案分三类：

| 类别 | 迭代次数是否有界 | 环内是否含非确定性推理 | 终止性 |
|---|---|---|---|
| **有界结构（Bounded）**：`bounded_foreach` / `bounded_retry_loop`，或不构成环的普通拓扑 | 是（构造期/首次求值即确定） | 不适用 | 可静态证明终止 |
| **确定性环（Deterministic Loop）**：图中被检测出的一个 SCC，内部不含 `agent_island` | 否，但有回边硬上限兜底 | 否 | 工程兜底终止，循环体可复现、风险较低 |
| **非确定性环 / 孤岛（Nondeterministic Loop / Island）**：SCC 内含 `agent_island`，或独立的 `agent_island` 节点 | 否 | 是 | 工程兜底终止，行为不可复现，风险最高 |

一个常见的误判是"退出条件要运行时才知道 = 必须用 AI 处理"——这是错的。轮询外部系统状态、等待一个信号量、检查一个 API 是否返回就绪，这些场景的循环体完全是确定性操作，不需要任何推理能力，只是**迭代次数不可提前枚举**而已，用一个普通的环（配一条有上限的回边）就能表达，完全不需要 AI 参与。

---

## 二、抽象数据模型

### 2.1 顶层结构

```json
{
  "workflow_id": "string",
  "version": "1.0",
  "metadata": {
    "name": "string",
    "owner": "string",
    "description": "string"
  },
  "parameters": [
    {"name": "string", "type": "string|int|float|bool|json", "default": "any", "required": "bool"}
  ],
  "node_templates": { "template_id": { /* 完整节点定义，见下 */ } },
  "nodes": [ /* Node[] 见第三节 */ ],
  "edges": [ /* Edge[] 见下文 */ ],
  "policies": { /* 全局策略，见第五节 */ }
}
```

工作流本质上是一个**有向属性图（Directed Property Graph）**：`nodes` 是顶点集合，`edges` 是有向关系集合。**图本身允许出现环**，环不需要任何特殊包装——这是本版设计与早前"容器方案"最大的区别。

**递归结构**：`agent_island` 内部如果本身又是一个复合流程，也可以拥有自己的 `nodes`/`edges` 字段，语法跟顶层完全一样，允许嵌套。**任何"检测某个范围内是否含有 `agent_island`"的校验逻辑，都必须是深度优先递归遍历的**，不能只查一层——孤岛完全可能被埋在多层嵌套里；如果递归过程中找到多个 `agent_island`，成本/时长上限的复合计算要对所有找到的孤岛求和，而不是假设只有一个。

**模板节点的定义位置**：`bounded_foreach.body.template_node` 和 `bounded_retry_loop.body` 都是"按 ID 引用一个可复用节点定义"的写法，这些模板统一存放在顶层的 `node_templates` 字段里：

```json
"node_templates": {
  "clean_one_partition": {
    "type": "static_task",
    "executor": "python",
    "config": {"command": "clean_partition.py --partition=${item}"},
    "timeout_seconds": 120
  }
}
```

`bounded_foreach.iterate_over` 产出的每个元素在展开时，通过 `${item}` 注入到模板里；`template_node` 字段的值就是这份注册表里的 key。规划期校验必须检查每一个引用的模板 ID 都能在 `node_templates` 里找到，否则视为悬空引用直接拒绝。

### 2.2 边（Edge）

```json
{
  "from": "node_id",
  "to": "node_id",
  "condition": "expression | null",
  "type": "success | failure | always | conditional",
  "loop_control": {
    "max_iterations": "int",
    "max_wall_clock_seconds": "int",
    "poll_interval_seconds": "int",
    "on_exhausted": "node_id"
  }
}
```

- `type=success`：上游成功才走这条边（默认）
- `type=failure`：上游失败才走（用于错误处理分支）
- `type=conditional`：需要求值 `condition` 表达式；`condition` 可以是一个布尔表达式（引擎按字面 `"true"`/`"false"` 匹配），也可以是引用上游枚举型输出的取值匹配（比如 `condition: "completed"` 匹配上游产出的字符串值）——统一为"值匹配"语义，不区分"二元分支"和"多路分支"两套机制
- `always`：无论成功失败都走（常用于清理/通知节点）
- **`loop_control`（可选，仅在这条边闭合了一个环时才需要）**：这条边如果是某个环的"回边"（指向图上更早已经执行过的一个节点，从而在拓扑上形成环），必须携带这个字段——`max_iterations` 限制这条回边最多能被走多少次，`max_wall_clock_seconds` 限制整个环最多能占用多久，`poll_interval_seconds` 是可选的走这条边之前的等待间隔（用于轮询场景，避免空转打爆下游），`on_exhausted` 指定任一上限触发时强制跳转到哪个节点（通常是一个转人工/告警节点）。**没有 `loop_control` 的回边，规划期直接拒绝提交**——这是保证"环一定有工程终止保证"的唯一强制点。

**约束**：同一个源节点发出的多条 `type=conditional` 边，其 `condition` 集合应当互斥且穷尽（覆盖所有可能取值），否则运行时可能出现"求值结果找不到任何一条匹配边可走"的死角。

---

## 三、节点类型全集

节点是这套抽象的核心。每个节点必须声明 `type`，不同类型对应不同的终止性保证等级。**环不是一种节点类型，是节点和边组合出的图案，第六节详述如何识别。**

### 3.1 `static_task` —— 静态原子任务

最基础的节点，等价于传统 DAG 里的一个任务。

```json
{
  "id": "extract_data",
  "type": "static_task",
  "executor": "shell | sql | python | http | container",
  "config": {
    "command": "extract.sh",
    "env": {"KEY": "value"}
  },
  "timeout_seconds": 300,
  "retry": {"max_attempts": 3, "backoff": "exponential", "base_delay_seconds": 10},
  "resources": {"cpu": "1", "memory": "2Gi"}
}
```

**终止性**：完全静态可证明——执行一次，成功或失败或超时，三选一，天然有限步。

### 3.2 `sequence` / `parallel` —— 结构化控制流

不单独作为节点类型，而是通过 `edges` 的拓扑天然表达：没有入边共同前驱的节点自动并行，`fan-in` 节点等待所有前驱完成。为显式表达，也可以用分组节点：

```json
{
  "id": "parallel_group_1",
  "type": "parallel",
  "children": ["task_a", "task_b", "task_c"],
  "join_policy": "all | any | n_of_m",
  "join_n": 2
}
```

**终止性**：子节点均为有界节点时，整组可证明终止（时间上限 = 子节点超时上限的最大值，而非总和）。

### 3.3 `bounded_foreach` —— 有界循环

这是让"次数已知的循环需求"落地为**可分析**结构的核心机制，跟第六节讨论的"环"是两回事——`bounded_foreach` 从不构成图上的环，它在规划期就会被展开成一组普通节点。前提：迭代次数在**首次求值**时就已经坍缩为一个固定的有限集合。

```json
{
  "id": "process_partitions",
  "type": "bounded_foreach",
  "iterate_over": "${upstream_node.output.partition_list}",
  "body": {
    "template_node": "process_one_partition",
    "max_parallel": 8
  },
  "on_item_failure": "fail_fast | skip | collect_errors",
  "hard_cap": 10000
}
```

- `iterate_over` 求值后必须是一个**有限、物化的列表**（不能是"直到某条件满足前不断产生新元素"的生成器）。
- `hard_cap` 是防御性上限——即便 `iterate_over` 因上游异常返回了超大集合，也不会无限展开。
- 引擎实现时，`bounded_foreach` 在**规划期就可以完全展开成一组普通节点**（每个元素一个 `static_task` 实例），所以它本质上是"图的语法糖"，不引入任何不可判定性，也不会在图上留下环。

**终止性**：可证明。等价于把循环展开为 `len(list)` 个并行/顺序的静态任务。

### 3.4 `bounded_retry_loop` —— 有界重试循环

```json
{
  "id": "retry_flaky_call",
  "type": "bounded_retry_loop",
  "body": "call_external_api",
  "condition": "result.status != 'success'",
  "max_iterations": 5,
  "backoff": "exponential"
}
```

跟 `static_task.retry` 语义上重合，单独列出是因为有些场景需要**在重试之间执行复杂的调整逻辑**（不只是简单退避），例如根据上一次失败原因动态调整下一次的参数。只要 `max_iterations` 是构造期常量，终止性依然可证明（最坏情况执行 N 次）；跟 `bounded_foreach` 一样，这也是规划期可展开的语法糖，不在图上留下环。

### 3.5 `conditional_branch` —— 条件分支

```json
{
  "id": "quality_check",
  "type": "conditional_branch",
  "condition": "${upstream.output.error_rate} > 0.05"
}
```

节点本身**只负责求值，不负责指定目的地**——它没有 `on_true`/`on_false` 这类内嵌字段。实际路由完全由从它发出的 `type=conditional` 边承担：

```json
{"from": "quality_check", "to": "trigger_manual_review", "type": "conditional", "condition": "true"},
{"from": "quality_check", "to": "proceed_to_load", "type": "conditional", "condition": "false"}
```

这样做是为了避免"节点内嵌字段"和"边"两套并行的路由机制同时存在、可能互相矛盾。**`conditional_branch` 正是构成环的关键角色**——当它发出的某条边指回图上更早已经执行过的节点时，这条边就是一条"回边"，环由此产生（见第六节）。

**终止性**：分支节点本身不产生重复，天然有限；它所在的环是否终止，取决于闭合该环的回边是否携带 `loop_control`。

### 3.6 `agent_island` —— 无界孤岛（图灵完备逃生舱）

被允许"内部可以有环、退出条件由模型自主判断决定"的节点类型，同时也是唯一一种不需要满足"环必须有 `loop_control` 硬上限"这条通用规则、而要用专属的三重上限（`constraints`）来兜底的节点——因为它的循环体本身不确定性，普通回边的 `loop_control` 语义（"最多走 N 次这条边"）不足以约束一个"内部想怎么循环就怎么循环"的推理过程，需要专门的迭代/时间/成本三重上限。

```json
{
  "id": "auto_repair_data_quality",
  "type": "agent_island",
  "runtime": "pi",
  "goal": "分析这批数据质量异常，判断根因并尝试自动修复，修复不了则标记需要人工介入",
  "input_schema": {
    "anomaly_report": "json",
    "affected_tables": "array<string>"
  },
  "output_schema": {
    "status": "enum[fixed, partially_fixed, needs_human, failed]",
    "fixed_rows": "int",
    "summary": "string"
  },
  "tools_allowed": ["read_file", "run_sql", "web_search"],
  "tools_denied": ["delete_table", "drop_database"],
  "constraints": {
    "max_iterations": 30,
    "timeout_seconds": 900,
    "max_cost_usd": 5.0,
    "max_subagent_depth": 2
  },
  "idempotency_key": "${workflow_run_id}-${node_id}",
  "on_constraint_violation": "fail | best_effort_return",
  "fallback_node": "escalate_to_human"
}
```

字段说明：

| 字段 | 作用 |
|---|---|
| `runtime` | 具体执行引擎，如 `pi` / `langgraph` / `openhands`，实现"同一抽象、不同实现"的关键字段 |
| `goal` | 自然语言目标，替代传统节点的"确定性命令"，交给底层 Agent Loop 自主分解执行 |
| `tools_allowed` / `tools_denied` | 权限边界，限制 Agent 能触碰的操作面，降低不可判定带来的破坏半径 |
| `constraints` | **必填**。把"不可判定"转化为"工程可控"的核心手段：迭代数、时间、金钱三重硬上限 |
| `idempotency_key` | 因为执行路径不确定，失败重跑必须保证幂等，这是外层调度敢于对它做失败重试的前提 |
| `fallback_node` | 触达任一约束上限时的降级路径，保证流程不会真的"卡死"，而是转入确定性的人工介入分支 |

**终止性**：**不可静态证明**，但通过 `constraints` 保证"最坏情况下也会在有限时间/资源内被强制终止并给出结果（哪怕是失败结果）"。

---

## 四、环的构成规则（核心新增章节）

这一节是本次设计简化后新增的核心内容——**"循环"不是一种要单独声明的节点类型，而是图结构自然产生、由静态分析识别出来的一种模式**。

### 4.1 什么构成一个环

工作流是一张有向图。只要存在一条边 `A → B`，而 `B` 又存在一条路径能走回 `A`，`{A, ..., B}` 这些节点就构成了一个**强连通分量（SCC，Strongly Connected Component）**——图论里的标准概念：分量内任意两个节点互相可达。**环，就是一个非平凡的 SCC（节点数 > 1，或存在自环）**。

一个环最自然的产生方式，是 `conditional_branch` 节点的某条边指回了它自己的某个上游：

```json
{"from": "check_status", "to": "decide", "type": "success"},
{"from": "decide", "to": "check_status", "type": "conditional", "condition": "not_ready",
 "loop_control": {"max_iterations": 40, "max_wall_clock_seconds": 600,
                   "poll_interval_seconds": 15, "on_exhausted": "escalate_to_human"}},
{"from": "decide", "to": "proceed", "type": "conditional", "condition": "ready"}
```

这里 `{check_status, decide}` 就是一个环，`decide → check_status` 是回边（带 `loop_control`），`decide → proceed` 是出口边。

### 4.2 环必须满足的三条硬性约束

**1. 必须存在至少一条出口边**（SCC 内某节点发出一条指向 SCC 外部的边）。这是"环不是死循环"的基本前提，规划期静态拒绝没有出口的环。

**2. 图论保证的可达性**：只要满足约束 1，**SCC 定义本身就保证分量内所有节点都能到达那条出口边**（SCC 内任意两点互相可达，出口边的起点也在 SCC 内，所以任何节点都能先走到出口边起点，再走出去）——这条性质不需要额外校验，是 SCC 的数学定义自带的，比早前"容器方案"里逐节点检查可达性要省事得多。

**3. 必须存在至少一条带 `loop_control` 的回边**，用来提供工程终止保证——`max_iterations`/`max_wall_clock_seconds` 任一触发就强制走 `on_exhausted`。

**4. 环必须是"可归约"的（reducible）**：所有从环外部进入这个 SCC 的边，必须全部指向 SCC 内的**同一个节点**（这个节点称为"环头"，loop header）。这是编译器理论里对自然循环（natural loop）的标准要求——如果一个环有多个外部入口，`loop_control` 的"最多走 N 次"就没有唯一的计数基准（该以哪个入口的进入次数为准？）。规划期发现多入口的不可归约环，直接拒绝。

### 4.3 环内含 `agent_island` 时的处理

跟节点/容器讨论时的结论一致——**不禁止，但必须重新计价**：

1. SCC 内部（含递归嵌套）检测到的每一个 `agent_island`，自身该有的 `constraints` 一条不少，环的存在不豁免任何校验。
2. 只要 SCC 内含至少一个 `agent_island`，这个环的风险分类自动从"确定性环"上调为"非确定性环"，纳入最高风险等级。
3. 成本/时长按复合方式计算：`回边.loop_control.max_iterations × Σ(环内每个孤岛.constraints.max_cost_usd)`，必须过一遍 `policies.max_total_agent_island_cost_usd` 全局预算校验，超出直接拒绝提交。

---

## 五、状态与数据传递模型

### 5.1 上下文作用域

```
WorkflowContext（全局，贯穿整个 run）
  └── NodeContext（每个节点私有，执行完毕后把 output 写回 WorkflowContext）
        └── IslandContext（agent_island 内部私有，外部不可见，仅暴露 output_schema 约定的字段）
```

静态节点之间通过 `${node_id.output.field}` 引用上游输出。在一个环内，节点可能被多次执行（每一轮回边），此时 `${node_id.output.field}` 默认取**最近一次**执行的结果；如果需要访问历史轮次的结果（比如"这是第几次进入循环"），通过 `${node_id.output.field, iteration=-1}` 这类带迭代偏移的引用语法访问。

`agent_island` 内部的推理过程、工具调用轨迹、中间对话历史**完全不透传给外层**，只有 `output_schema` 定义的字段会被写回 `WorkflowContext`。

### 5.2 数据契约校验

每个 `agent_island` 节点执行完毕后，引擎必须对返回值做 schema 校验：不符合 `output_schema` 视为执行失败，触发重试/`fallback_node`。

---

## 六、全局策略（Policies）

```json
"policies": {
  "default_timeout_seconds": 600,
  "default_retry": {"max_attempts": 2},
  "max_workflow_wall_clock_seconds": 7200,
  "max_total_agent_island_cost_usd": 50,
  "on_agent_island_timeout": "fallback_node",
  "audit_log": {
    "log_island_io": true,
    "log_island_internal_trace": false
  }
}
```

- `max_workflow_wall_clock_seconds`：整个工作流实例级别的"终极兜底"——即便每个环、每个孤岛节点都各自守规矩，多个风险点级联也可能导致总耗时失控，需要一个顶层熔断。
- `log_island_internal_trace`：默认关闭孤岛内部推理轨迹的落盘，只记录 I/O 契约层面的进出。

---

## 七、静态分析规则（终止性分类算法）

引擎在**规划期**（工作流提交时）应执行以下检查，产出一份"终止性报告"。核心是用标准的 **Tarjan 强连通分量算法**识别环，取代早前"检测容器边界"的做法：

```python
def classify_workflow(workflow):
    graph = build_graph(workflow.nodes, workflow.edges)

    # 语法糖节点在这一步之前就应该已经展开为普通节点，不参与 SCC 分析
    validate_bounded_foreach_and_retry(workflow)  # 见 3.3/3.4 的独立校验

    sccs = tarjan_scc(graph)  # 标准算法，O(V+E)
    loops = []

    for scc in sccs:
        if len(scc.nodes) == 1 and not graph.has_self_loop(scc.nodes[0]):
            continue  # 单节点且无自环，不是环，跳过

        # 约束 4：可归约性——外部指向该 SCC 的边必须全部落在同一个节点（环头）上
        external_entries = {e.to for e in graph.edges_into(scc) if e.frm not in scc.nodes}
        if len(external_entries) > 1:
            raise ValidationError(f"环 {scc.nodes} 存在多个外部入口 {external_entries}，属于不可归约控制流，不支持")
        header = external_entries.pop() if external_entries else scc.entry_candidate()

        # 约束 1：必须有出口边（约束 2 的可达性由 SCC 定义自动满足，不需要单独校验）
        exit_edges = [e for e in graph.edges_from(scc) if e.to not in scc.nodes]
        if not exit_edges:
            raise ValidationError(f"环 {scc.nodes} 没有任何一条指向外部的边，是无法退出的死循环")

        # 约束 3：必须有带 loop_control 的回边
        back_edges = [e for e in graph.internal_edges(scc) if e.to == header and e.loop_control is not None]
        if not back_edges:
            raise ValidationError(f"环 {scc.nodes} 缺少带 loop_control 的回边兜底")

        # 递归检测 SCC 内（含嵌套 bounded_foreach/agent_island 内部）是否含 agent_island
        nested_islands = find_agent_island_in(scc.nodes)  # 深度优先递归，见 2.1 节
        if nested_islands:
            for isl in nested_islands:
                if isl.constraints is None or isl.constraints.max_iterations is None:
                    raise ValidationError(f"环 {scc.nodes} 内的 agent_island {isl.id} 必须声明 max_iterations")
            compound_cost = back_edges[0].loop_control.max_iterations * sum(isl.constraints.max_cost_usd for isl in nested_islands)
            if compound_cost > workflow.policies.max_total_agent_island_cost_usd:
                raise ValidationError(f"环 {scc.nodes} 复合成本上限 {compound_cost} 超出全局预算")

        loops.append({
            "header": header,
            "nodes": [n.id for n in scc.nodes],
            "exit_edges": [e.id for e in exit_edges],
            "loop_control": back_edges[0].loop_control,
            "nested_islands": [isl.id for isl in nested_islands],
        })

    deterministic_loops = [l for l in loops if len(l["nested_islands"]) == 0]
    nondeterministic_loops = [l for l in loops if len(l["nested_islands"]) > 0]
    standalone_islands = find_standalone_agent_islands(workflow.nodes)  # 不在任何环里的独立孤岛节点

    if not loops and not standalone_islands:
        verdict = "provably_terminating"
    elif not nondeterministic_loops and not standalone_islands:
        verdict = "engineering_bounded_deterministic"
    else:
        verdict = "engineering_bounded_nondeterministic"

    return {
        "detected_loops": loops,
        "deterministic_loop_count": len(deterministic_loops),
        "nondeterministic_loop_count": len(nondeterministic_loops),
        "standalone_islands": [n.id for n in standalone_islands],
        "worst_case_wall_clock": (
            sum_bounded_timeouts([n for n in workflow.nodes if not in_any_loop(n, loops) and not is_island(n)])
            + sum(l["loop_control"].max_wall_clock_seconds for l in deterministic_loops)
            + sum(l["loop_control"].max_iterations * (sum_island_timeouts(l["nested_islands"]) + (l["loop_control"].poll_interval_seconds or 0)) for l in nondeterministic_loops)
            + sum(n.constraints.timeout_seconds for n in standalone_islands)
        ),
        "verdict": verdict,
    }
```

产出三种判定结果，风险等级递增：

- **`provably_terminating`**：图中不存在任何环，也没有独立的 `agent_island` 节点，数学上保证终止（等价于 DolphinScheduler 的保证等级）。
- **`engineering_bounded_deterministic`**：图中存在环，但每个环内都**不含** `agent_island`，图结构上保证"只要满足条件就一定能走到出口"（SCC 可达性自动满足），配合每条回边的 `loop_control` 硬上限，给出确定性的最坏情况耗时上界。
- **`engineering_bounded_nondeterministic`**：存在含 `agent_island` 的环，或存在独立的 `agent_island` 节点，是风险等级最高的一类，需要最严格的审查，报告里会分别列出 `nondeterministic_loop_count` 和 `standalone_islands`，让审查者清楚风险来自"环里藏了推理"还是"独立的孤岛节点"。

---

## 八、执行引擎适配层（Runtime Adapter）

这一节是摊平设计后**代价最真实的部分**：早前的"容器方案"因为把整个环打包成一个盒子（对外只有一个入口 + 若干出口），天然适合被翻译成 DolphinScheduler 这类**假设"一个任务实例每次工作流运行只跑一次"的传统 DAG 引擎**——只需要把整个容器编译成一段自己内部跑 `while` 循环的 Shell 脚本，DAG 引擎完全不需要知道"这里面有个环"。**摊平之后，这层掩护消失了**：如果图里真的有裸露的环，执行引擎必须原生支持"同一个节点在一次工作流运行里被重复调度多次"。不同引擎的能力差异，决定了适配器要分两条路走。

### 8.1 适配器接口

```
interface WorkflowRuntimeAdapter:
    def execute_static_task(node: StaticTaskNode, context: NodeContext) -> TaskResult
    def execute_bounded_foreach(node: BoundedForeachNode, context: NodeContext) -> TaskResult
    def execute_bounded_retry_loop(node: BoundedRetryLoopNode, context: NodeContext) -> TaskResult
    def execute_agent_island(node: AgentIslandNode, context: NodeContext) -> IslandResult
    def supports_native_cycles() -> bool   # 关键能力探测，决定要不要走 8.3 的预编译
```

`conditional_branch` 和 `parallel` 是纯控制流，不调用外部执行器，由编排引擎自身走图逻辑处理，不需要单独的 `execute_*` 方法。

### 8.2 原生支持环的引擎（Temporal / LangGraph）

`supports_native_cycles()` 返回 `true` 的引擎，可以把摊平后的图**原样喂给引擎**，不需要任何预处理——Temporal 的 Workflow 代码、LangGraph 的 `StateGraph` 本来就支持"节点被反复进入"：

```python
# LangGraph：环直接对应 StateGraph 里的一条 add_edge 回边
graph.add_conditional_edges(
    "decide",
    lambda state: "check_status" if state["status"] == "not_ready" else "proceed",
    {"check_status": "check_status", "proceed": "proceed"}
)
graph.add_node("check_status", check_status_fn)
# loop_control.max_iterations 直接映射为 recursion_limit
app = graph.compile()
result = app.invoke(initial_state, config={"recursion_limit": loop_control.max_iterations})
```

### 8.3 DAG 原生引擎的预编译（DolphinScheduler / Airflow）

`supports_native_cycles()` 返回 `false` 的引擎，适配器必须先跑一遍第七节的 SCC 检测，把每个检测到的环**编译回一个不透明的执行单元**——这本质上是把"容器"这个概念，从"IR 的一部分"下放成"这一类适配器的内部实现细节"，IR 本身不需要知道这件事：

```python
class DolphinSchedulerAdapter(WorkflowRuntimeAdapter):
    def supports_native_cycles(self):
        return False

    def compile(self, workflow):
        analysis = classify_workflow(workflow)
        compiled_graph = workflow.copy()
        for loop in analysis["detected_loops"]:
            # 把整个环（含其中的 conditional_branch/static_task/agent_island）
            # 渲染成一段自带 while 循环的 Shell 脚本，作为单个不透明任务节点
            script = compile_scc_to_shell(loop, workflow)
            opaque_task = {
                "id": f"compiled_loop_{loop['header']}",
                "type": "static_task", "executor": "shell",
                "config": {"command": script},
                "timeout_seconds": loop["loop_control"].max_wall_clock_seconds,
            }
            compiled_graph.replace_scc_with_node(loop["nodes"], opaque_task)
        return compiled_graph  # 替换后的图不再含环，可以直接提交给 DS

    def execute_static_task(self, node, context):
        return submit_ds_task(type=node.config.executor, ...)

    def execute_bounded_foreach(self, node, context):
        items = resolve(node.iterate_over, context)
        return submit_ds_subworkflow(expand(node.body, items))

    def execute_bounded_retry_loop(self, node, context):
        return submit_ds_shell_task(compile_retry_loop_to_shell(node),
                                     timeout=node.max_iterations * (node.body.timeout_seconds or 60))

    def execute_agent_island(self, node, context):
        cmd = build_island_invocation_command(node)  # 见 8.4
        return submit_ds_shell_task(cmd, timeout=node.constraints.timeout_seconds)
```

`compile_scc_to_shell` 如果发现环内含 `agent_island`（`loop["nested_islands"]` 非空），编译出的脚本会在对应内部步骤上调用 8.4 节的孤岛调用命令——复合上限在第七节的规划期校验里已经通过，这里不需要重复检查。

### 8.4 孤岛层适配器（示例：Pi vs LangGraph）

**Pi 实现**：

```bash
pi -p "$(render_prompt node.goal node.input)" \
   --mode json \
   --max-iterations ${node.constraints.max_iterations} \
   --allowed-tools "${node.tools_allowed | join(',')}" \
   --output-schema-file schema.json
```

**LangGraph 实现**（作为独立微服务被调用）：

```python
def run_island(node: AgentIslandNode, input_data: dict) -> dict:
    graph = build_react_graph(
        tools=filter_tools(node.tools_allowed, node.tools_denied),
        recursion_limit=node.constraints.max_iterations,
    )
    result = graph.invoke(
        {"messages": [("user", render_prompt(node.goal, input_data))]},
        config={"recursion_limit": node.constraints.max_iterations,
                "configurable": {"timeout": node.constraints.timeout_seconds}}
    )
    return validate_and_extract(result, node.output_schema)
```

两者**接口层完全等价**（都吃 `goal + input_schema + constraints`，都吐 `output_schema` 校验过的结果），但内部推理路径必然不同——这是"契约可移植，行为不可移植"在代码层面的体现。

---

## 九、错误处理与恢复语义

| 场景 | 静态节点/确定性环行为 | 孤岛节点/非确定性环行为 |
|---|---|---|
| 执行失败 | 按 `retry` 配置重试，超限后走 `failure` 边 | 因非幂等风险，重试前必须校验 `idempotency_key` 未被使用过，否则跳过重复执行直接返回缓存结果 |
| 超时 | 直接判定失败 | 触发 `on_constraint_violation`：`fail` 直接失败，或 `best_effort_return` 强制中断并尝试让 Agent 返回当前最佳结果 |
| 环内 `loop_control` 耗尽 | 强制走 `on_exhausted` 指向的节点 | 同左，但耗尽原因可能是"环内孤岛一直没给出满足条件的结果"，需要在 `on_exhausted` 节点里区分是外部世界没就绪还是模型判断有问题 |
| 输出不符合 schema | N/A（静态节点输出格式由代码保证） | 视为执行失败，走 `fallback_node`（通常是转人工） |
| 工作流整体重跑 | 从失败节点断点续跑；环内失败则从该环的 `header` 重新进入 | **不保证**语义等价的断点续跑，只能保证"重新触发一次孤岛节点的完整执行"，依赖 `idempotency_key` 避免副作用重复 |

---

## 十、完整示例：数据质量自愈流水线

```json
{
  "workflow_id": "data_quality_self_heal_v1",
  "version": "1.0",
  "metadata": {"name": "数据质量自愈流水线", "owner": "drizzlepal"},
  "node_templates": {
    "clean_one_partition": {
      "type": "static_task",
      "executor": "python",
      "config": {"command": "clean_partition.py --partition=${item}"},
      "timeout_seconds": 120
    }
  },
  "nodes": [
    {
      "id": "check_source_lag",
      "type": "static_task",
      "executor": "sql",
      "config": {"command": "check_replication_lag.sql"},
      "timeout_seconds": 10
    },
    {
      "id": "lag_decision",
      "type": "conditional_branch",
      "condition": "${check_source_lag.output.lag_seconds} < 5"
    },
    {
      "id": "extract",
      "type": "static_task",
      "executor": "shell",
      "config": {"command": "extract_from_tidb.sh"},
      "timeout_seconds": 300,
      "retry": {"max_attempts": 3}
    },
    {
      "id": "detect_partitions",
      "type": "static_task",
      "executor": "python",
      "config": {"command": "list_dirty_partitions.py"},
      "timeout_seconds": 60
    },
    {
      "id": "process_partitions",
      "type": "bounded_foreach",
      "iterate_over": "${detect_partitions.output.partition_list}",
      "body": {"template_node": "clean_one_partition", "max_parallel": 8},
      "hard_cap": 500
    },
    {
      "id": "quality_check",
      "type": "conditional_branch",
      "condition": "${process_partitions.output.error_rate} > 0.05"
    },
    {
      "id": "auto_repair",
      "type": "agent_island",
      "runtime": "pi",
      "goal": "分析清洗后仍存在异常的数据分区，定位根因（脏数据源/字段映射错误/编码问题等），能自动修复的直接修复，不能的标记原因",
      "input_schema": {"partition_report": "json"},
      "output_schema": {
        "status": "enum[fixed, needs_human, failed]",
        "fixed_partitions": "array<string>",
        "root_cause": "string"
      },
      "tools_allowed": ["read_file", "run_sql", "web_search"],
      "tools_denied": ["drop_table", "truncate_table"],
      "constraints": {"max_iterations": 25, "timeout_seconds": 600, "max_cost_usd": 3},
      "idempotency_key": "${workflow_run_id}-auto_repair",
      "fallback_node": "escalate_to_human"
    },
    {
      "id": "escalate_to_human",
      "type": "static_task",
      "executor": "http",
      "config": {"command": "notify_oncall_webhook"}
    },
    {
      "id": "load_to_warehouse",
      "type": "static_task",
      "executor": "sql",
      "config": {"command": "load_final.sql"},
      "timeout_seconds": 300
    }
  ],
  "edges": [
    {"from": "check_source_lag", "to": "lag_decision", "type": "success"},
    {"from": "lag_decision", "to": "check_source_lag", "type": "conditional", "condition": "false",
     "loop_control": {"max_iterations": 40, "max_wall_clock_seconds": 600,
                       "poll_interval_seconds": 15, "on_exhausted": "escalate_to_human"}},
    {"from": "lag_decision", "to": "extract", "type": "conditional", "condition": "true"},
    {"from": "extract", "to": "detect_partitions", "type": "success"},
    {"from": "detect_partitions", "to": "process_partitions", "type": "success"},
    {"from": "process_partitions", "to": "quality_check", "type": "success"},
    {"from": "quality_check", "to": "auto_repair", "type": "conditional", "condition": "true"},
    {"from": "quality_check", "to": "load_to_warehouse", "type": "conditional", "condition": "false"},
    {"from": "auto_repair", "to": "load_to_warehouse", "type": "success"},
    {"from": "auto_repair", "to": "escalate_to_human", "type": "failure"}
  ],
  "policies": {
    "max_workflow_wall_clock_seconds": 3600,
    "max_total_agent_island_cost_usd": 10,
    "audit_log": {"log_island_io": true, "log_island_internal_trace": false}
  }
}
```

`{check_source_lag, lag_decision}` 这两个节点，因为 `lag_decision → check_source_lag` 这条边闭合了一个环（且带 `loop_control`），会被第七节的 Tarjan SCC 分析自动识别为一个环，不需要任何额外的容器语法。

对这份实例跑第七节的静态分析：
- 检测到 **1 个环**：`{check_source_lag, lag_decision}`，环头是 `check_source_lag`，出口边是 `lag_decision → extract`，回边 `lag_decision → check_source_lag` 带 `loop_control`；环内不含 `agent_island`，归入 `deterministic_loop_count`。
- **1 个独立孤岛**：`auto_repair`，不在任何环里，单独列入 `standalone_islands`。
- 因为存在 `auto_repair`，整体 `verdict = engineering_bounded_nondeterministic`——即便那个环本身是确定性的，只要工作流里任意一处存在非确定性推理，就按最高风险等级审查；报告里 `nondeterministic_loop_count = 0`、`standalone_islands = ["auto_repair"]`，能清楚看出风险来自一个独立节点，而不是"环里藏了推理"。
- `worst_case_wall_clock` ≈ 环的 `max_wall_clock_seconds`(600) + 不在环内、不是孤岛的静态节点超时总和（300+60+300=660，`process_partitions` 按并行计不叠加进串行总和）+ `auto_repair.constraints.timeout_seconds`(600) ≈ 1860 秒，小于 `policies.max_workflow_wall_clock_seconds`(3600 秒) 的全局熔断线，规划期校验通过。

---

## 十一、设计取舍总结

| 维度 | 本抽象的选择 | 理由 |
|---|---|---|
| 环是否需要专门的节点类型 | **不需要**。图本身允许成环，环是静态分析识别出的图案（SCC），不是要手写的 schema | 环是图论里自然存在的结构，专门包一层容器语法是不必要的复杂化 |
| 环的合法性怎么保证 | 四条硬性约束：有出口边、（SCC 自动保证）可达、有带 `loop_control` 的回边、可归约（单一入口） | 前三条给出工程终止保证，第四条保证 `loop_control` 的计数基准唯一、不产生歧义 |
| 次数已知的循环怎么办 | `bounded_foreach` / `bounded_retry_loop`，规划期展开为静态子图，从不在图上留下环 | 覆盖"看起来像循环，实际是有界的"业务场景，可数学证明终止 |
| 次数未知但循环体确定性的怎么办 | 一个普通的环（`conditional_branch` + 带 `loop_control` 的回边），不需要 AI 参与 | 轮询、等待这类场景本质上就是图论里的环，直接用环表达，不必发明新概念 |
| 环内出现 `agent_island` 怎么办 | 不禁止，但风险分类自动上调为非确定性环，成本/时长按"回边上限 × 环内孤岛上限之和"复合计算 | "允许但必须诚实计价"——真正要防的是风险被悄悄低估 |
| 真正的开放式推理决策怎么办 | 收敛到单一节点类型 `agent_island` | 把"不可复现的推理型不确定性"从"到处都可能出现"降低为"只在明确标注的地方出现" |
| 摊平之后对执行引擎的要求变化 | 原生支持环的引擎（Temporal/LangGraph）直接执行；DAG 原生引擎（DolphinScheduler/Airflow）的适配器要先做 SCC 检测再编译回不透明单元 | 把"容器"这个概念从 IR 下放成特定适配器的实现细节，IR 本身保持最简 |
| 谁来做终止性分类 | 规划期静态分析器（Tarjan SCC + 规则校验），产出三级风险报告 | 让"这段工作流有多大风险、风险在哪个环/哪个孤岛"变成可审查的显式指标 |

这套抽象最终的样子，跟你最初提出的直觉是一致的：**工作流的节点和边本身就该允许构成环，`condition_loop` 从来都不是一种需要单独存在的东西，它就是"一个带条件结束节点的环"**——图论和编译器理论里现成的工具（SCC、可归约性）已经把这件事讲得很清楚，不需要在这之上再发明一层特殊语法。唯一需要额外正视的，是这个简化把"怎么把环喂给不支持环的传统 DAG 引擎"这个问题，从"IR 设计问题"变成了"适配器实现问题"——这是应该的：契约应该保持最简，复杂度留给真正需要处理它的那一层。
