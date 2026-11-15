package com.drizzlepal.domains.auth.infrastructure.exception;

import com.drizzlepal.domains.common.domain.exception.InfrastructureException;

/** 头像对象存储访问异常。 */
public class AvatarStorageInfraException extends RuntimeException implements InfrastructureException {

    /** 构造头像对象存储访问异常。 */
    public AvatarStorageInfraException(String message, Throwable cause) {
        super(message, cause);
    }

}
