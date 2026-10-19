package com.drizzlepal.domains.auth.infrastructure.exception;

import com.drizzlepal.domains.common.infrastructure.exception.InfrastructureException;

/** Redis 访问异常。 */
public class RedisAccessException extends InfrastructureException {

    public RedisAccessException(String message, Throwable cause) {
        super(message, cause);
    }

}
