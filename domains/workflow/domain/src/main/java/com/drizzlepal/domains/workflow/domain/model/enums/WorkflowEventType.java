package com.drizzlepal.domains.workflow.domain.model.enums;

/**
 * 工作流执行事件类型。
 *
 * <p>
 * 事件是 A 改造引入的「执行事件历史（Event History）」的载体：执行器在每个关键时点
 * （实例启动/节点启动/节点完成/变量变更/节点失败/重试/节点阻塞/人工审批/实例结束）落一条事件， 供审计、追踪、断点复盘与前端时间线渲染消费。
 * </p>
 */
public enum WorkflowEventType {

    /** 实例被创建并开始执行。 */
    INSTANCE_STARTED,

    /** 节点开始执行。 */
    NODE_STARTED,

    /** 节点执行成功。 */
    NODE_SUCCEEDED,

    /** 节点执行失败。 */
    NODE_FAILED,

    /** 节点重试。 */
    NODE_RETRIED,

    /** 节点阻塞（等待人工审批）。 */
    NODE_BLOCKED,

    /** 节点人工审批通过。 */
    NODE_APPROVED,

    /** 节点人工审批驳回。 */
    NODE_REJECTED,

    /** 上下文变量被写入/更新。 */
    VARIABLE_CHANGED,

    /** 上下文步骤输出被写入/更新。 */
    STEP_OUTPUT_CHANGED,

    /** 实例执行完成（终态）。 */
    INSTANCE_FINISHED
}
