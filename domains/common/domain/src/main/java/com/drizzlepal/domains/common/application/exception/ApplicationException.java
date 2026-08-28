package com.drizzlepal.domains.common.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationExceptionContract;

/**
 * 应用层异常基类。
 * <p>
 * 应用服务编排过程中的业务错误（如实体不存在、用例前置校验失败等）抛出该异常及其子类。 {@link #getErrorCode()}
 * 由具体子类简单类名派生，例如 {@code EntityNotFoundException} 派生为 {@code EntityNotFound}，供
 * MVC 全局异常处理统一映射为 HTTP 响应。
 * </p>
 */
public abstract class ApplicationException extends RuntimeException implements ApplicationExceptionContract {

    private final String errorCode;

    protected ApplicationException(String message) {
        super(message);
        this.errorCode = resolveErrorCode();
    }

    protected ApplicationException(String message, Throwable cause) {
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
