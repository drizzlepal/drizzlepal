package com.drizzlepal.domains.port.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/**
 * 端口执行异常：统一封装执行失败的错误码与详情。
 */
public class PortExecutionExceptionDomainException extends DomainException {

    /**
     * 错误码
     */
    private final String errorCode;

    /**
     * 详细信息
     */
    private final String details;

    /**
     * 构造端口执行异常。
     *
     * @param errorCode
     *        错误码
     * @param message
     *        错误消息
     */
    public PortExecutionExceptionDomainException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.details = null;
    }

    /**
     * 构造端口执行异常（带详情）。
     *
     * @param errorCode
     *        错误码
     * @param message
     *        错误消息
     * @param details
     *        详细信息
     */
    public PortExecutionExceptionDomainException(String errorCode, String message, String details) {
        super(message);
        this.errorCode = errorCode;
        this.details = details;
    }

    /**
     * 构造端口执行异常（带原因）。
     *
     * @param errorCode
     *        错误码
     * @param message
     *        错误消息
     * @param cause
     *        原因异常
     */
    public PortExecutionExceptionDomainException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.details = cause != null ? cause.getMessage() : null;
    }

    /** 获取异常详情。 */
    public String getDetails() {
        return details;
    }
}
