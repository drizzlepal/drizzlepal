package com.drizzlepal.domains.resume.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 内置模板不允许修改/删除异常。 */
public class BuiltinTemplateOperationExceptionDomainException extends DomainException {

    /**
     * 构造内置模板不允许修改/删除异常。
     *
     * @param templateId 模板 ID
     */
    public BuiltinTemplateOperationExceptionDomainException(String templateId) {
        super("内置模板不可修改: " + templateId);
    }

}
