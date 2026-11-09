package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

public class InvalidSessionExceptionDomainException extends DomainException {

    /**
     * 构造会话非法异常。
     *
     * @param message 异常消息
     */
    public InvalidSessionExceptionDomainException(String message) {
        super(message);
    }

}
