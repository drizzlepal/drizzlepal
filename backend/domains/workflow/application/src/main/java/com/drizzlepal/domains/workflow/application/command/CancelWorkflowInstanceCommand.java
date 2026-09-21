package com.drizzlepal.domains.workflow.application.command;

/**
 * 取消工作流实例命令。
 */
public class CancelWorkflowInstanceCommand {

    private final String instanceId;
    private final String operatorId;

    public CancelWorkflowInstanceCommand(String instanceId, String operatorId) {
        this.instanceId = instanceId;
        this.operatorId = operatorId;
    }

    public String getInstanceId() {
        return instanceId;
    }

    public String getOperatorId() {
        return operatorId;
    }
}