package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签类别名称重复异常。 */
public class TagCategoryNameDuplicateExceptionDomainException extends DomainException {

    public TagCategoryNameDuplicateExceptionDomainException(String name) {
        super("标签类别名称已存在: " + name);
    }

}
