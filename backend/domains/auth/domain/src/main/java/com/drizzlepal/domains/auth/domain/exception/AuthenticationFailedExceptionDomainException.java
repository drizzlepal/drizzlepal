package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

public class AuthenticationFailedExceptionDomainException extends DomainException {

    /**
     * 构造认证失败异常。
     *
     * @param message 异常消息
     */
    public AuthenticationFailedExceptionDomainException(String message) {
        super(message);
    }

}
