package com.drizzlepal.domains.common.domain.exception;

/**
 * 统一错误响应体：被 Web 异常处理器与网关限流共用，序列化到 HTTP 响应体。
 *
 * <p>
 * 状态码走 HTTP status，traceId 既回写到 {@code X-Trace-Id} 响应头，也带入响应体 供前端 toast
 * 直接展示（增强报障闭环）。
 * </p>
 */
public class ErrorResponse {

    /**
     * 错误代码，由异常处理器统一映射。
     */
    private final String code;

    /**
     * 错误类型，标识异常所属层级或业务品类。
     */
    private final String type;

    /**
     * 错误消息，面向最终用户的可读说明。
     */
    private final String message;

    /**
     * 链路追踪 ID，用于定位请求与问题排查。
     */
    private final String traceId;

    /**
     * 构造统一错误响应体。
     *
     * @param code    错误代码，由异常处理器统一映射
     * @param type    错误类型，标识异常所属层级或业务品类
     * @param message 错误消息，面向最终用户的可读说明
     * @param traceId 链路追踪 ID，用于定位请求与问题排查
     */
    public ErrorResponse(String code, String type, String message, String traceId) {
        this.code = code;
        this.type = type;
        this.message = message;
        this.traceId = traceId;
    }

    /**
     * 获取错误代码。
     *
     * @return 错误代码
     */
    public String code() {
        return code;
    }

    /**
     * 获取错误类型。
     *
     * @return 错误类型
     */
    public String type() {
        return type;
    }

    /**
     * 获取错误消息。
     *
     * @return 错误消息
     */
    public String message() {
        return message;
    }

    /**
     * 获取链路追踪 ID。
     *
     * @return 链路追踪 ID
     */
    public String traceId() {
        return traceId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ErrorResponse that = (ErrorResponse) o;
        return code.equals(that.code) && type.equals(that.type) && message.equals(that.message)
                && traceId.equals(that.traceId);
    }

    @Override
    public int hashCode() {
        int result = code.hashCode();
        result = 31 * result + type.hashCode();
        result = 31 * result + message.hashCode();
        result = 31 * result + traceId.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "ErrorResponse{code='" + code + "', type='" + type + "', message='" + message + "', traceId='"
                + traceId + "'}";
    }

}
