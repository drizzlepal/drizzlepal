package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签合并参数非法异常。 */
public class TagMergeInvalidException extends DomainException {

    public TagMergeInvalidException(String message) {
        super(message);
    }

}
