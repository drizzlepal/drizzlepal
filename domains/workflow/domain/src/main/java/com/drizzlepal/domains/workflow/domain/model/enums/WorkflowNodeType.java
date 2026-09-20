package com.drizzlepal.domains.workflow.domain.model.enums;

/**
 * 流程节点类型。
 *
 * <p>
 * 分三大风险等级：
 * <ul>
 * <li><b>有界结构</b>：BOUNDED_FOREACH, BOUNDED_RETRY_LOOP ——
 * 规划期可展开为静态子图，数学上可证明终止</li>
 * <li><b>确定性节点</b>：STATIC_TASK, CONDITIONAL_BRANCH, DELAY, HTTP, MANUAL ——
 * 单次执行天然有限</li>
 * <li><b>非确定性孤岛</b>：AGENT_ISLAND —— 内部含 Agent 推理循环，需 constraints 三重上限兜底</li>
 * </ul>
 * 环不再是节点类型，而是图结构（SCC）自然产生的模式，由静态分析识别。
 * </p>
 */
public enum WorkflowNodeType {

    /** 有界 foreach：iterate_over 求值为有限列表，规划期展开为并行/串行静态任务，不在图上留环。 */
    BOUNDED_FOREACH,

    /** 有界重试循环：maxIterations 为构造期常量，规划期可展开，不在图上留环。 */
    BOUNDED_RETRY_LOOP,

    /** 静态原子任务：shell/sql/python/http/container 等确定性执行单元。 */
    STATIC_TASK,

    /** 条件分支：仅求值不指定目的地，实际路由由发出的 conditional 边承担。 */
    CONDITIONAL_BRANCH,

    /** 延时节点：等待指定时长后继续。 */
    DELAY,

    /** HTTP 节点：调用任意 HTTP 接口。 */
    HTTP,

    /** 人工节点：等待人工审批。 */
    MANUAL,

    /**
     * 无界孤岛（图灵完备逃生舱）：内部可有环、退出条件由模型自主判断。 必须声明 constraints (maxIterations,
     * timeoutSeconds, maxCostUsd)。
     */
    AGENT_ISLAND
}