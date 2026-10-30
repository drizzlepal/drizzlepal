package com.drizzlepal.domains.tool.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 工具编码重复异常。 */
public class ToolCodeDuplicateExceptionDomainException extends DomainException {

    public ToolCodeDuplicateExceptionDomainException(String code) {
        super("工具编码已存在: " + code);
    }

}
