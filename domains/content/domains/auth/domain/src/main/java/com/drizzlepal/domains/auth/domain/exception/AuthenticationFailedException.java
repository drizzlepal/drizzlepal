package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

public class AuthenticationFailedException extends DomainException {

    public AuthenticationFailedException(String message) {
        super(message);
    }

}
