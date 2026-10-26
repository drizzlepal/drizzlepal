package com.drizzlepal.domains.workflow.application.command;

import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;
import com.drizzlepal.domains.common.domain.repository.Pageable;

/**
 * 工作流实例分页查询命令。
 */
public class WorkflowInstancePageQuery extends Pageable {

    private String code;
    private String operatorId;
    private WorkflowInstanceStatus status;

    public WorkflowInstancePageQuery() {
        super(1, 20);
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(String operatorId) {
        this.operatorId = operatorId;
    }

    public WorkflowInstanceStatus getStatus() {
        return status;
    }

    public void setStatus(WorkflowInstanceStatus status) {
        this.status = status;
    }
}