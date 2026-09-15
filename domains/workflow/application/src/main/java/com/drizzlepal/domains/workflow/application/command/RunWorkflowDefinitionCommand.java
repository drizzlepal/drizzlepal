package com.drizzlepal.domains.workflow.application.command;

import java.util.Map;

import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowTriggerSource;

/**
 * 触发工作流运行命令。
 */
public class RunWorkflowDefinitionCommand {

    private final String workflowDefinitionId;
    private final WorkflowTriggerSource triggerSource;
    private final String operatorId;
    private final Map<String, Object> input;

    /**
     * 构造触发工作流运行命令。
     *
     * @param workflowDefinitionId
     *        流程定义ID
     * @param triggerSource
     *        触发来源
     * @param operatorId
     *        操作人ID
     * @param input
     *        实例入参，可为 null
     */
    public RunWorkflowDefinitionCommand(String workflowDefinitionId, WorkflowTriggerSource triggerSource,
            String operatorId, Map<String, Object> input) {
        this.workflowDefinitionId = workflowDefinitionId;
        this.triggerSource = triggerSource == null ? WorkflowTriggerSource.MANUAL : triggerSource;
        this.operatorId = operatorId;
        this.input = input == null ? Map.of() : Map.copyOf(input);
    }

    public RunWorkflowDefinitionCommand(String workflowDefinitionId, WorkflowTriggerSource triggerSource,
            String operatorId) {
        this(workflowDefinitionId, triggerSource, operatorId, Map.of());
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

    public Map<String, Object> getInput() {
        return input;
    }
}