package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签别名重复异常（别名全局唯一，可解析到任一标签）。 */
public class TagAliasDuplicateExceptionDomainException extends DomainException {

    /** 构造标签别名重复异常。 */
    public TagAliasDuplicateExceptionDomainException(String alias) {
        super("该别名已被其他标签占用: " + alias);
    }

}
