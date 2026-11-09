package com.drizzlepal.domains.tool.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 工具编码不存在异常（执行器路由未命中）。 */
public class ToolCodeNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造工具编码不存在异常。
     *
     * @param code 工具编码
     */
    public ToolCodeNotFoundExceptionDomainException(String code) {
        super("工具编码不存在或未实现: " + code);
    }

}
