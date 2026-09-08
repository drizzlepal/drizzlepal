package com.drizzlepal.domains.workflow.application.command;

import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowTriggerSource;

/**
 * 触发工作流运行命令。
 */
public class RunWorkflowDefinitionCommand {

    private final String workflowDefinitionId;
    private final WorkflowTriggerSource triggerSource;
    private final String operatorId;

    public RunWorkflowDefinitionCommand(String workflowDefinitionId, WorkflowTriggerSource triggerSource,
            String operatorId) {
        this.workflowDefinitionId = workflowDefinitionId;
        this.triggerSource = triggerSource == null ? WorkflowTriggerSource.MANUAL : triggerSource;
        this.operatorId = operatorId;
    }

    public String getWorkflowDefinitionId() {
        return workflowDefinitionId;
    }

    public WorkflowTriggerSource getTriggerSource() {
        return triggerSource;
    }

    public String getOperatorId() {
        return operatorId;
    }
}