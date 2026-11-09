package com.drizzlepal.domains.tool.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 工具标签不存在异常。 */
public class ToolTagNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造工具标签不存在异常。
     *
     * @param tagId 标签 ID
     */
    public ToolTagNotFoundExceptionDomainException(String tagId) {
        super("工具标签不存在: " + tagId);
    }

}
