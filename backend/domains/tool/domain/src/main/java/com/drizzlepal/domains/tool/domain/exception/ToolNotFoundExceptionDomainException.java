package com.drizzlepal.domains.tool.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 工具不存在异常。 */
public class ToolNotFoundExceptionDomainException extends DomainException {

    public ToolNotFoundExceptionDomainException(String id) {
        super("工具不存在: " + id);
    }

}
