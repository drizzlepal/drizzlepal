package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签合并参数非法异常。 */
public class TagMergeInvalidExceptionDomainException extends DomainException {

    /** 构造标签合并参数非法异常。 */
    public TagMergeInvalidExceptionDomainException(String message) {
        super(message);
    }

}
