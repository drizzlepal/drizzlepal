package com.drizzlepal.domains.workflow.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 流程定义未发布，不可触发运行。 */
public class WorkflowDefinitionNotEnabledException extends DomainException {

    public WorkflowDefinitionNotEnabledException(String id) {
        super("流程定义未发布，不可触发运行: " + id);
    }

}