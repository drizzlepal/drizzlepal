package com.drizzlepal.domains.auth.domain.exception;

public abstract class DomainException extends RuntimeException {

    private final String errorCode;

    public DomainException(String message) {
        super(message);
        this.errorCode = this.getClass().getSimpleName().replaceFirst("Exception", "");
    }

    public String getErrorCode() {
        return errorCode;
    }

}