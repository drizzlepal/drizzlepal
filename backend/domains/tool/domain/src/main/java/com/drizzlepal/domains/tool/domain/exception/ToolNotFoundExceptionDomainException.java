package com.drizzlepal.domains.tool.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 工具不存在异常。 */
public class ToolNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造工具不存在异常。
     *
     * @param id 工具 ID
     */
    public ToolNotFoundExceptionDomainException(String id) {
        super("工具不存在: " + id);
    }

}
