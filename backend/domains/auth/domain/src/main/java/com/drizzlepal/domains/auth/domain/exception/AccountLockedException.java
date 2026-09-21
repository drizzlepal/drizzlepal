package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 账号因密码错误次数过多被锁定。 */
public class AccountLockedException extends DomainException {

    public AccountLockedException(String message) {
        super(message);
    }

}