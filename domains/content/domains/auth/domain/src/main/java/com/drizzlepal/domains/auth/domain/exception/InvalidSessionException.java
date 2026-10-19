package com.drizzlepal.domains.auth.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

public class InvalidSessionException extends DomainException {

    public InvalidSessionException(String message) {
        super(message);
    }

}
