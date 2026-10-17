package com.drizzlepal.domains.audit.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 实体不存在异常。 */
public class EntityNotFoundException extends ApplicationException {

    public EntityNotFoundException(String message) {
        super(message);
    }

}
