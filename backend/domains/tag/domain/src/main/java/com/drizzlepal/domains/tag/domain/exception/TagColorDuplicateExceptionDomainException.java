package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签颜色重复异常（颜色全局唯一）。 */
public class TagColorDuplicateExceptionDomainException extends DomainException {

    /** 构造标签颜色重复异常。 */
    public TagColorDuplicateExceptionDomainException(String color) {
        super("该颜色已被其他标签占用: " + color);
    }

}
