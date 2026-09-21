package com.drizzlepal.domains.auth.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.exception.DomainException;

import static org.junit.jupiter.api.Assertions.*;

class DomainExceptionTest {

    @Test
    void shouldDeriveErrorCodeFromAuthenticationFailedException() {
        DomainException ex = new AuthenticationFailedException("auth failed");
        TestIo.input("message", "auth failed");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("AuthenticationFailed", ex.getErrorCode());
        assertEquals("auth failed", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromInactiveUserException() {
        DomainException ex = new InactiveUserException("user inactive");
        TestIo.input("message", "user inactive");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("InactiveUser", ex.getErrorCode());
    }

    @Test
    void shouldDeriveErrorCodeFromInvalidPasswordException() {
        DomainException ex = new InvalidPasswordException("bad password");
        TestIo.input("message", "bad password");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("InvalidPassword", ex.getErrorCode());
    }

    @Test
    void shouldDeriveErrorCodeFromInvalidRefreshTokenException() {
        DomainException ex = new InvalidRefreshTokenException("bad token");
        TestIo.input("message", "bad token");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("InvalidRefreshToken", ex.getErrorCode());
    }

    @Test
    void shouldDeriveErrorCodeFromInvalidSessionException() {
        DomainException ex = new InvalidSessionException("bad session");
        TestIo.input("message", "bad session");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("InvalidSession", ex.getErrorCode());
    }

    @Test
    void shouldBeRuntimeException() {
        DomainException ex = new AuthenticationFailedException("msg");
        TestIo.input("message", "msg");
        TestIo.output("isRuntimeException", ex instanceof RuntimeException);
        assertInstanceOf(RuntimeException.class, ex);
    }

}
