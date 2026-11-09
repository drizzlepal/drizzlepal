package com.drizzlepal.domains.common.domain.exception;

/**
 * 领域层异常基类。
 *
 * <p>
 * 领域规则校验失败等业务错误抛出该异常及其子类。{@link #getErrorCode()} 由具体子类简单类名派生， 例如
 * {@code AuthenticationFailedException} 派生为 {@code AuthenticationFailed}， 供 MVC
 * 全局异常处理统一映射为 HTTP 响应。
 * </p>
 */
public abstract class DomainException extends RuntimeException implements DomainExceptionContract {

    /**
     * 错误码，由子类简单类名派生（去除 "Exception" 后缀）。
     */
    private final String errorCode;

    protected DomainException(String message) {
        super(message);
        this.errorCode = resolveErrorCode();
    }

    protected DomainException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = resolveErrorCode();
    }

    private String resolveErrorCode() {
        // 类名如 XxxExceptionDomainException → 去掉 "ExceptionDomainException" 后缀，再去掉可能残留的 "Exception"
        return getClass().getSimpleName().replaceFirst("ExceptionDomainException$", "").replaceFirst("Exception$", "");
    }

    /**
     * 获取错误码。
     *
     * @return 错误码，由子类简单类名派生
     */
    public String getErrorCode() {
        return errorCode;
    }

}
