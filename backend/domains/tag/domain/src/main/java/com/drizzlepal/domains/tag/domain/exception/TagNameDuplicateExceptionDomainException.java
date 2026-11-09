package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签名称重复异常（名称全局唯一）。 */
public class TagNameDuplicateExceptionDomainException extends DomainException {

    /** 构造标签名称重复异常。 */
    public TagNameDuplicateExceptionDomainException(String name) {
        super("已存在同名标签: " + name);
    }

}
