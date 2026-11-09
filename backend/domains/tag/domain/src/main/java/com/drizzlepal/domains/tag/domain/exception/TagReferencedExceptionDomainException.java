package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签被引用、不允许删除异常。 */
public class TagReferencedExceptionDomainException extends DomainException {

    /** 构造标签被引用、不允许删除异常。 */
    public TagReferencedExceptionDomainException(String tagId, long references) {
        super("标签 " + tagId + " 仍被引用 " + references + " 处，无法删除；请先解除引用或改用合并");
    }

}
