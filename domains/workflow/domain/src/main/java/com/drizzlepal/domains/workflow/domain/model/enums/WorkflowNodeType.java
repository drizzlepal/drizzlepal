package com.drizzlepal.domains.workflow.domain.model.enums;

/** 流程节点类型。 */
public enum WorkflowNodeType {

    /** 智能体节点：调用大模型与 MCP 工具，交给 Python 引擎执行。 */
    AGENT,

    /** 人工节点：等待人工审批。 */
    MANUAL,

    /** 延时节点：等待指定时长后继续。 */
    DELAY,

    /** HTTP 节点：调用任意 HTTP 接口。 */
    HTTP
}