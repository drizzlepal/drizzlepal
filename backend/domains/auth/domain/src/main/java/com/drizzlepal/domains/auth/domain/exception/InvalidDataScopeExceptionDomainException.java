package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 数据权限策略配置非法异常。 */
public class InvalidDataScopeExceptionDomainException extends DomainException {

    /**
     * 构造数据权限策略配置非法异常。
     *
     * @param message 异常消息
     */
    public InvalidDataScopeExceptionDomainException(String message) {
        super(message);
    }

}
