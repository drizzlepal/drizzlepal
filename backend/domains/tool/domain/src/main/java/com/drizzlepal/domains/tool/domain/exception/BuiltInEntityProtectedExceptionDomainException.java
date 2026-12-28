package com.drizzlepal.domains.tool.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/**
 * 系统内置实体保护异常：内置工具禁止删除、主键不可变。
 */
public class BuiltInEntityProtectedExceptionDomainException extends DomainException {

    /**
     * 构造系统内置实体保护异常。
     *
     * @param entity 实体名称
     * @param id     实体 ID
     */
    public BuiltInEntityProtectedExceptionDomainException(String entity, String id) {
        super("系统内置" + entity + " (" + id + ") 不允许删除，主键不可变");
    }

}
