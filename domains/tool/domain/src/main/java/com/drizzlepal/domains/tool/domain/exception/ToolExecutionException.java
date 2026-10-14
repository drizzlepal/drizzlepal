package com.drizzlepal.domains.tool.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 工具执行参数/计算异常。 */
public class ToolExecutionException extends DomainException {

    public ToolExecutionException(String message) {
        super(message);
    }

    public ToolExecutionException(String message, Throwable cause) {
        super(message, cause);
    }

}
