package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

public class InvalidSessionExceptionDomainException extends DomainException {

    public InvalidSessionExceptionDomainException(String message) {
        super(message);
    }

}
