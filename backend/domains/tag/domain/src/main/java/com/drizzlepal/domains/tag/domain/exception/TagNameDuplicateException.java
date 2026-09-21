package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 同类别下标签名称重复异常。 */
public class TagNameDuplicateException extends DomainException {

    public TagNameDuplicateException(String name) {
        super("该标签类别下已存在同名标签: " + name);
    }

}
