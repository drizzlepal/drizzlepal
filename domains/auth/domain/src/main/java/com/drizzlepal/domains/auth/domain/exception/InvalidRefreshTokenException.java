package com.drizzlepal.domains.auth.domain.exception;

public class InvalidRefreshTokenException extends DomainException {

    public InvalidRefreshTokenException(String message) {
        super(message);
    }

}
