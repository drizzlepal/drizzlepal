package com.drizzlepal.domains.medgo.registration.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationOrderNotFoundExceptionTestDomainException extends RegistrationOrderNotFoundExceptionDomainException {

    RegistrationOrderNotFoundExceptionTestDomainException() {
        super("order-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        RegistrationOrderNotFoundExceptionDomainException ex = new RegistrationOrderNotFoundExceptionDomainException(
                "order-1");
        TestIo.input("orderId", "order-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("RegistrationOrderNotFound", ex.getErrorCode());
        assertEquals("挂号单不存在: order-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
