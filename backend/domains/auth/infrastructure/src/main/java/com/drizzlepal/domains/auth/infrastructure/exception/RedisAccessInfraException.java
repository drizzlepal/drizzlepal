package com.drizzlepal.domains.auth.infrastructure.exception;

import com.drizzlepal.domains.common.domain.exception.InfrastructureException;

/** Redis 访问异常。 */
public class RedisAccessInfraException extends RuntimeException implements InfrastructureException {

    public RedisAccessInfraException (String message, Throwable cause) {
        super(message, cause);
    }

}
