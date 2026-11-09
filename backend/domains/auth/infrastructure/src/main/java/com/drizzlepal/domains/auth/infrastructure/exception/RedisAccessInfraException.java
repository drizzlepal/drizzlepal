package com.drizzlepal.domains.auth.infrastructure.exception;

import com.drizzlepal.domains.common.domain.exception.InfrastructureException;

/** Redis 访问异常。 */
public class RedisAccessInfraException extends RuntimeException implements InfrastructureException {

    /** 构造Redis 访问异常。 */
    public RedisAccessInfraException(String message, Throwable cause) {
        super(message, cause);
    }

}
