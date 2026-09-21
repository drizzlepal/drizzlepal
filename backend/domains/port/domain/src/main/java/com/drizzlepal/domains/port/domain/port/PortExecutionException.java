package com.drizzlepal.domains.port.domain.port;

/**
 * 端口执行异常：统一封装执行失败的错误码与详情。
 */
public class PortExecutionException extends RuntimeException {

    private final String errorCode;

    private final String details;

    /**
     * 构造端口执行异常。
     *
     * @param errorCode
     *        错误码
     * @param message
     *        错误消息
     */
    public PortExecutionException(String errorCode, String message) {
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
    public PortExecutionException(String errorCode, String message, String details) {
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
    public PortExecutionException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.details = cause != null ? cause.getMessage() : null;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getDetails() {
        return details;
    }
}