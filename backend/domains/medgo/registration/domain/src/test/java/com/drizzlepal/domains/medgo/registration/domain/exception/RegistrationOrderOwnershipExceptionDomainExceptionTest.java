package com.drizzlepal.domains.medgo.registration.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationOrderOwnershipExceptionDomainExceptionTest extends RegistrationOrderOwnershipExceptionDomainException {

    RegistrationOrderOwnershipExceptionDomainExceptionTest() {
        super("order-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        RegistrationOrderOwnershipExceptionDomainException ex = new RegistrationOrderOwnershipExceptionDomainException(
                "order-1");
        TestIo.input("orderId", "order-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("RegistrationOrderOwnership", ex.getErrorCode());
        assertEquals("无权访问该挂号单: order-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
