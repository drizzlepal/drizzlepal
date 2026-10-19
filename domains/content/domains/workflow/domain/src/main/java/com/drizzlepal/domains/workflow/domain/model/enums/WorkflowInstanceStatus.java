package com.drizzlepal.domains.workflow.domain.model.enums;

/**
 * 工作流实例状态。
 */
public enum WorkflowInstanceStatus {
    /** 运行中 */
    RUNNING,
    /** 阻塞等待人工审批 */
    BLOCKED,
    /** 执行成功 */
    SUCCEEDED,
    /** 执行失败 */
    FAILED,
    /** 已取消 */
    CANCELLED;
}