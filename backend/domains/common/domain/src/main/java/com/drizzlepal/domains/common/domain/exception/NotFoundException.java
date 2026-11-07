package com.drizzlepal.domains.common.domain.exception;

/** 资源不存在异常，映射为 HTTP 404。 */
public class NotFoundException extends RuntimeException implements DomainExceptionContract {

    /**
     * 错误码，由子类简单类名派生（去除 "Exception" 后缀）。
     */
    private final String errorCode;

    public NotFoundException(String message) {
        super(message);
        this.errorCode = resolveErrorCode();
    }

    public NotFoundException(String message, Throwable cause) {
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
