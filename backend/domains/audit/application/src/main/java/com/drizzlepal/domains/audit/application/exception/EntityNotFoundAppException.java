package com.drizzlepal.domains.audit.application.exception;

import com.drizzlepal.domains.common.application.exception.ApplicationException;

/** 实体不存在异常。 */
public class EntityNotFoundAppException extends ApplicationException {

    /** 构造实体不存在异常。 */
    public EntityNotFoundAppException(String message) {
        super(message);
    }

}
