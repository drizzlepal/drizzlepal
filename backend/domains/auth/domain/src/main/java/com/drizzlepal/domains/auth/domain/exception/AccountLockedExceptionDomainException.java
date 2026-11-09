package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 账号因密码错误次数过多被锁定。 */
public class AccountLockedExceptionDomainException extends DomainException {

    /**
     * 构造账号锁定异常。
     *
     * @param message 异常消息
     */
    public AccountLockedExceptionDomainException(String message) {
        super(message);
    }

}