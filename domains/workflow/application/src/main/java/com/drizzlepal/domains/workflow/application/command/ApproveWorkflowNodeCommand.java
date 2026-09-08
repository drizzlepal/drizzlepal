package com.drizzlepal.domains.workflow.application.command;

import java.util.Map;

/**
 * 审批工作流节点命令。
 */
public class ApproveWorkflowNodeCommand {

    private final String instanceId;
    private final String nodeKey;
    private final boolean approve;
    private final String comment;
    private final Map<String, Object> output;
    private final String operatorId;

    public ApproveWorkflowNodeCommand(String instanceId, String nodeKey, boolean approve, String comment,
            Map<String, Object> output, String operatorId) {
        this.instanceId = instanceId;
        this.nodeKey = nodeKey;
        this.approve = approve;
        this.comment = comment;
        this.output = output;
        this.operatorId = operatorId;
    }

    public String getInstanceId() {
        return instanceId;
    }

    public String getNodeKey() {
        return nodeKey;
    }

    public boolean isApprove() {
        return approve;
    }

    public String getComment() {
        return comment;
    }

    public Map<String, Object> getOutput() {
        return output;
    }

    public String getOperatorId() {
        return operatorId;
    }
}