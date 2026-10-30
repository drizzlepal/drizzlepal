package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

public class AuthenticationFailedExceptionDomainException extends DomainException {

    public AuthenticationFailedExceptionDomainException(String message) {
        super(message);
    }

}
