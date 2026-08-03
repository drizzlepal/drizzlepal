package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 权限名称重复异常。 */
public class PermissionNameDuplicateException extends DomainException {

    public PermissionNameDuplicateException(String name) {
        super("权限名称已存在: " + name);
    }

}
