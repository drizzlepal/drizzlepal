package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 数据权限策略配置非法异常。 */
public class InvalidDataScopeException extends DomainException {

    public InvalidDataScopeException(String message) {
        super(message);
    }

}
