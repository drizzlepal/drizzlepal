package com.drizzlepal.domains.workflow.domain.model.enums;

/** 流程定义状态。 */
public enum WorkflowDefinitionStatus {

    /** 草稿：可编辑。 */
    DRAFT,

    /** 已发布：可被触发运行。 */
    ENABLED,

    /** 已停用：不可触发运行。 */
    DISABLED
}