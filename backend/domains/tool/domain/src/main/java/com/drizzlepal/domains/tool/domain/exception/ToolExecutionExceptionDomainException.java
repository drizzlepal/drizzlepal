package com.drizzlepal.domains.tool.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 工具执行参数/计算异常。 */
public class ToolExecutionExceptionDomainException extends DomainException {

    /**
     * 构造工具执行异常。
     *
     * @param message 异常消息
     */
    public ToolExecutionExceptionDomainException(String message) {
        super(message);
    }

    /**
     * 构造工具执行异常。
     *
     * @param message 异常消息
     * @param cause   根因异常
     */
    public ToolExecutionExceptionDomainException(String message, Throwable cause) {
        super(message, cause);
    }

}
