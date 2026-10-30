package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

public class InvalidRefreshTokenExceptionDomainException extends DomainException {

    public InvalidRefreshTokenExceptionDomainException(String message) {
        super(message);
    }

}
