package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

public class InactiveUserException extends DomainException {

    public InactiveUserException(String message) {
        super(message);
    }

}
