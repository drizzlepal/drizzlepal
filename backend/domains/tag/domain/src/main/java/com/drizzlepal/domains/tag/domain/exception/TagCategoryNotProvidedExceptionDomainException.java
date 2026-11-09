package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签未提供任何类别异常：标签至少要属于一个类别。 */
public class TagCategoryNotProvidedExceptionDomainException extends DomainException {

    /** 构造标签未提供任何类别异常。 */
    public TagCategoryNotProvidedExceptionDomainException() {
        super("标签必须至少属于一个类别");
    }

}
