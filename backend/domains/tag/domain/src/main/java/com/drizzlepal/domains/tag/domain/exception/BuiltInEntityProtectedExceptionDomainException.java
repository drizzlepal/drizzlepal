package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/**
 * 系统内置实体保护异常：内置标签/类别禁止删除、主键不可变。
 */
public class BuiltInEntityProtectedExceptionDomainException extends DomainException {

    /** 构造系统内置实体保护异常。 */
    public BuiltInEntityProtectedExceptionDomainException(String entity, String id) {
        super("系统内置" + entity + " (" + id + ") 不允许删除，主键不可变");
    }

}
