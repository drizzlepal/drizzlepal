package com.drizzlepal.domains.workflow.domain.model.enums;

/**
 * 工作流触发来源。
 */
public enum WorkflowTriggerSource {
    /** 手动触发 */
    MANUAL,
    /** 定时触发 */
    SCHEDULED,
    /** API 触发 */
    API,
    /** 系统触发 */
    SYSTEM;
}