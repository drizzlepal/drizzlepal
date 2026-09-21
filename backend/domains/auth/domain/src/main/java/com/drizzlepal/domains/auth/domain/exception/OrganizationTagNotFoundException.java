package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 组织引用的标签不存在异常。 */
public class OrganizationTagNotFoundException extends DomainException {

    public OrganizationTagNotFoundException(String tagId) {
        super("组织引用的标签不存在: " + tagId);
    }

}
