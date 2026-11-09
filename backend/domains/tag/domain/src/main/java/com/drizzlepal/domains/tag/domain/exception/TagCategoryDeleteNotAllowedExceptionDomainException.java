package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签类别不允许删除异常。 */
public class TagCategoryDeleteNotAllowedExceptionDomainException extends DomainException {

    /** 构造标签类别不允许删除异常。 */
    public TagCategoryDeleteNotAllowedExceptionDomainException(String message) {
        super(message);
    }

}
