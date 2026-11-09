package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

public class InvalidPasswordExceptionDomainException extends DomainException {

    /**
     * 构造密码非法异常。
     *
     * @param message 异常消息
     */
    public InvalidPasswordExceptionDomainException(String message) {
        super(message);
    }

}
