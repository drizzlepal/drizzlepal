package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签颜色缺失异常。 */
public class TagColorRequiredExceptionDomainException extends DomainException {

    /** 构造标签颜色缺失异常。 */
    public TagColorRequiredExceptionDomainException() {
        super("标签颜色不能为空");
    }

}
