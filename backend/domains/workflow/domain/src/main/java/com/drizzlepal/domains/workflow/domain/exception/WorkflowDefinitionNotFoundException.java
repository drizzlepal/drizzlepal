package com.drizzlepal.domains.workflow.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 流程定义不存在。 */
public class WorkflowDefinitionNotFoundException extends DomainException {

    public WorkflowDefinitionNotFoundException(String id) {
        super("流程定义不存在: " + id);
    }

}