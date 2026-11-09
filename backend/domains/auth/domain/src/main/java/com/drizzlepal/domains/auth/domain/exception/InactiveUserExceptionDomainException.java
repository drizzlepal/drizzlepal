package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

public class InactiveUserExceptionDomainException extends DomainException {

    /**
     * 构造用户未激活异常。
     *
     * @param message 异常消息
     */
    public InactiveUserExceptionDomainException(String message) {
        super(message);
    }

}
