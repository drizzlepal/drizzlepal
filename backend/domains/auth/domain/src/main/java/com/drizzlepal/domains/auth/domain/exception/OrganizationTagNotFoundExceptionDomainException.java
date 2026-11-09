package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 组织引用的标签不存在异常。 */
public class OrganizationTagNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造组织引用的标签不存在异常。
     *
     * @param tagId 标签 ID
     */
    public OrganizationTagNotFoundExceptionDomainException(String tagId) {
        super("组织引用的标签不存在: " + tagId);
    }

}
