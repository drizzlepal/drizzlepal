package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

public class InvalidRefreshTokenExceptionDomainException extends DomainException {

    /**
     * 构造刷新令牌非法异常。
     *
     * @param message 异常消息
     */
    public InvalidRefreshTokenExceptionDomainException(String message) {
        super(message);
    }

}
