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

    private final String code;

    private final String type;

    private final String message;

    private final String traceId;

    public ErrorResponse(String code, String type, String message, String traceId) {
        this.code = code;
        this.type = type;
        this.message = message;
        this.traceId = traceId;
    }

    public String code() {
        return code;
    }

    public String type() {
        return type;
    }

    public String message() {
        return message;
    }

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
