package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签类别树非法异常。 */
public class InvalidTagCategoryTreeExceptionDomainException extends DomainException {

    /** 构造标签类别树非法异常。 */
    public InvalidTagCategoryTreeExceptionDomainException(String message) {
        super(message);
    }

}
