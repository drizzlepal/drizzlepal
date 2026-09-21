package com.drizzlepal.domains.workflow.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/**
 * 工作流实例领域异常。
 */
public class WorkflowInstanceException extends DomainException {

    public WorkflowInstanceException(String message) {
        super(message);
    }

    public WorkflowInstanceException(String message, Throwable cause) {
        super(message, cause);
    }
}