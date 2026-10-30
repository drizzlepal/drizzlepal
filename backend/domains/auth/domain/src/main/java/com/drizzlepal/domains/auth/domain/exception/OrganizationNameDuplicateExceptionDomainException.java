package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 组织名称重复异常。 */
public class OrganizationNameDuplicateExceptionDomainException extends DomainException {

    public OrganizationNameDuplicateExceptionDomainException(String name) {
        super("组织名称已存在: " + name);
    }

}
