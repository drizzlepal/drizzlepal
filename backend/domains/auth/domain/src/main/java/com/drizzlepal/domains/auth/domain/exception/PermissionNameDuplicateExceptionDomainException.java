package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 权限名称重复异常。 */
public class PermissionNameDuplicateExceptionDomainException extends DomainException {

    /**
     * 构造权限名称重复异常。
     *
     * @param name 权限名称
     */
    public PermissionNameDuplicateExceptionDomainException(String name) {
        super("权限名称已存在: " + name);
    }

}
