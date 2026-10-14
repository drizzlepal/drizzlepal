package com.drizzlepal.domains.tool.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 工具标签不存在异常。 */
public class ToolTagNotFoundException extends DomainException {

    public ToolTagNotFoundException(String tagId) {
        super("工具标签不存在: " + tagId);
    }

}
