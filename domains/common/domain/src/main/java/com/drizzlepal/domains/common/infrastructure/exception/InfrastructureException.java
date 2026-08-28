package com.drizzlepal.domains.common.infrastructure.exception;

import com.drizzlepal.domains.common.infrastructure.exception.InfrastructureExceptionContract;

/**
 * 基础设施层异常基类。
 * <p>
 * 数据库、Redis、远程调用等技术性故障抛出该异常及其子类。{@link #getErrorCode()} 由具体子类 简单类名派生，例如
 * {@code RedisAccessException} 派生为 {@code RedisAccess}， 供 MVC 全局异常处理统一映射为 HTTP
 * 响应。
 * </p>
 */
public abstract class InfrastructureException extends RuntimeException implements InfrastructureExceptionContract {

    private final String errorCode;

    protected InfrastructureException(String message) {
        super(message);
        this.errorCode = resolveErrorCode();
    }

    protected InfrastructureException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = resolveErrorCode();
    }

    private String resolveErrorCode() {
        return getClass().getSimpleName().replaceFirst("Exception$", "");
    }

    public String getErrorCode() {
        return errorCode;
    }

}
