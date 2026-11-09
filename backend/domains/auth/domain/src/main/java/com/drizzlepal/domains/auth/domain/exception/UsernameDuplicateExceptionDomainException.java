package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 用户名重复异常。 */
public class UsernameDuplicateExceptionDomainException extends DomainException {

    /**
     * 构造用户名重复异常。
     *
     * @param username 用户名
     */
    public UsernameDuplicateExceptionDomainException(String username) {
        super("用户名已存在: " + username);
    }

}
