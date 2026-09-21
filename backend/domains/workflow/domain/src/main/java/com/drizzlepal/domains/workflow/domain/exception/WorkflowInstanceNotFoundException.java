package com.drizzlepal.domains.workflow.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 工作流实例不存在。 */
public class WorkflowInstanceNotFoundException extends DomainException {

    public WorkflowInstanceNotFoundException(String id) {
        super("工作流实例不存在: " + id);
    }

}