package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签类别树非法异常。 */
public class InvalidTagCategoryTreeException extends DomainException {

    public InvalidTagCategoryTreeException(String message) {
        super(message);
    }

}
