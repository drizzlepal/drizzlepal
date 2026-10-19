package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签类别不存在异常。 */
public class TagCategoryNotFoundException extends DomainException {

    public TagCategoryNotFoundException(String categoryId) {
        super("标签类别不存在: " + categoryId);
    }

}
