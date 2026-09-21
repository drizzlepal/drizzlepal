package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 用户名重复异常。 */
public class UsernameDuplicateException extends DomainException {

    public UsernameDuplicateException(String username) {
        super("用户名已存在: " + username);
    }

}
