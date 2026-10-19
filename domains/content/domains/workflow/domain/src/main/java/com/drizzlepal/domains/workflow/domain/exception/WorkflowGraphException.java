package com.drizzlepal.domains.workflow.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 流程图形编排信息非法。 */
public class WorkflowGraphException extends DomainException {

    public WorkflowGraphException(String message) {
        super(message);
    }

}