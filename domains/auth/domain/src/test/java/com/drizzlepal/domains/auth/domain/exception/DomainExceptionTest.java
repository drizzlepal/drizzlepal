package com.drizzlepal.domains.auth.domain.exception;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DomainExceptionTest {

    @Test
    void shouldDeriveErrorCodeFromAuthenticationFailedException() {
        DomainException ex = new AuthenticationFailedException("auth failed");
        assertEquals("AuthenticationFailed", ex.getErrorCode());
        assertEquals("auth failed", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromInactiveUserException() {
        DomainException ex = new InactiveUserException("user inactive");
        assertEquals("InactiveUser", ex.getErrorCode());
    }

    @Test
    void shouldDeriveErrorCodeFromInvalidPasswordException() {
        DomainException ex = new InvalidPasswordException("bad password");
        assertEquals("InvalidPassword", ex.getErrorCode());
    }

    @Test
    void shouldDeriveErrorCodeFromInvalidRefreshTokenException() {
        DomainException ex = new InvalidRefreshTokenException("bad token");
        assertEquals("InvalidRefreshToken", ex.getErrorCode());
    }

    @Test
    void shouldDeriveErrorCodeFromInvalidSessionException() {
        DomainException ex = new InvalidSessionException("bad session");
        assertEquals("InvalidSession", ex.getErrorCode());
    }

    @Test
    void shouldBeRuntimeException() {
        DomainException ex = new AuthenticationFailedException("msg");
        assertInstanceOf(RuntimeException.class, ex);
    }

}
