package com.drizzlepal.domains.medgo.registration.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationOrderStateExceptionDomainExceptionTest extends RegistrationOrderStateExceptionDomainException {

    RegistrationOrderStateExceptionDomainExceptionTest() {
        super("order-1", "PENDING", "PAID");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        RegistrationOrderStateExceptionDomainException ex = new RegistrationOrderStateExceptionDomainException(
                "order-1", "PENDING", "PAID");
        TestIo.input("orderId", "order-1");
        TestIo.input("expected", "PENDING");
        TestIo.input("actual", "PAID");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("RegistrationOrderState", ex.getErrorCode());
        assertEquals("挂号单状态不允许该操作，期望 PENDING，当前 PAID：order-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
