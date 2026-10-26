package com.drizzlepal.domains.common.application.exception;

/** 访问被拒绝异常。 */
public class AccessDeniedException extends ApplicationException {

    public AccessDeniedException(String message) {
        super(message);
    }

}
