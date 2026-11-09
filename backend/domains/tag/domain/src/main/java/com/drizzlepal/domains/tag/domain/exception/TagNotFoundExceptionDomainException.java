package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签不存在异常。 */
public class TagNotFoundExceptionDomainException extends DomainException {

    /** 构造标签不存在异常。 */
    public TagNotFoundExceptionDomainException(String tagId) {
        super("标签不存在: " + tagId);
    }

}
