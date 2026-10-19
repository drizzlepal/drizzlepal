package com.drizzlepal.domains.workflow.infrastructure.exception;

import com.drizzlepal.domains.common.infrastructure.exception.InfrastructureException;

/** 边条件表达式求值失败（语法错误或上下文缺失）。 */
public class WorkflowExpressionException extends InfrastructureException {

    public WorkflowExpressionException(String message) {
        super(message);
    }

    public WorkflowExpressionException(String message, Throwable cause) {
        super(message, cause);
    }

}