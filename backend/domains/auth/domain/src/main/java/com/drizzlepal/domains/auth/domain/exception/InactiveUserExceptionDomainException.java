package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

public class InactiveUserExceptionDomainException extends DomainException {

    public InactiveUserExceptionDomainException(String message) {
        super(message);
    }

}
