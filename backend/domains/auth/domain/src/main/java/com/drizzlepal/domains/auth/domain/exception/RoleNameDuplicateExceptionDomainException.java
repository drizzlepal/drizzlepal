package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 角色名称重复异常。 */
public class RoleNameDuplicateExceptionDomainException extends DomainException {

    /**
     * 构造角色名称重复异常。
     *
     * @param name 角色名称
     */
    public RoleNameDuplicateExceptionDomainException(String name) {
        super("角色名称已存在: " + name);
    }

}
