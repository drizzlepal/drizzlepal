package com.drizzlepal.domains.tool.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 工具执行参数/计算异常。 */
public class ToolExecutionExceptionDomainException extends DomainException {

    public ToolExecutionExceptionDomainException(String message) {
        super(message);
    }

    public ToolExecutionExceptionDomainException(String message, Throwable cause) {
        super(message, cause);
    }

}
