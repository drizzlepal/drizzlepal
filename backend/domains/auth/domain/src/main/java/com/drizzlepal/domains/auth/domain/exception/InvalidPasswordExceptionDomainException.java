package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

public class InvalidPasswordExceptionDomainException extends DomainException {

    public InvalidPasswordExceptionDomainException(String message) {
        super(message);
    }

}
