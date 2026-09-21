package com.drizzlepal.domains.workflow.application.result;

import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;
import java.io.Serializable;

/**
 * 触发工作流运行结果。
 */
public class RunWorkflowResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String instanceId;
    private final WorkflowInstanceStatus status;

    public RunWorkflowResult(String instanceId, WorkflowInstanceStatus status) {
        this.instanceId = instanceId;
        this.status = status;
    }

    public String getInstanceId() {
        return instanceId;
    }

    public WorkflowInstanceStatus getStatus() {
        return status;
    }
}