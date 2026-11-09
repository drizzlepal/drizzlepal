package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 组织标签校验异常。 */
public class OrganizationTagValidationExceptionDomainException extends DomainException {

    /**
     * 构造组织标签校验异常。
     *
     * @param categoryId 标签类别 ID
     */
    public OrganizationTagValidationExceptionDomainException(String categoryId) {
        super("子组织标签类别 [" + categoryId + "] 不合法：必须是父组织标签类别的自身或后代");
    }

}
