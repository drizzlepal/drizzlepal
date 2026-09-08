package com.drizzlepal.domains.workflow.domain.model.enums;

/**
 * 工作流节点执行状态。
 */
public enum WorkflowNodeExecutionStatus {
    /** 等待执行 */
    PENDING,
    /** 正在执行 */
    RUNNING,
    /** 阻塞等待人工审批 */
    BLOCKED,
    /** 执行成功 */
    SUCCEEDED,
    /** 执行失败 */
    FAILED,
    /** 已取消 */
    CANCELLED;

    public boolean isTerminal() {
        return this == SUCCEEDED || this == FAILED || this == CANCELLED;
    }
}