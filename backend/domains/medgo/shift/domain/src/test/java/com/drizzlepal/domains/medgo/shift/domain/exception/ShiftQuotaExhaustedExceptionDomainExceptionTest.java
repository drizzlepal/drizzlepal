package com.drizzlepal.domains.medgo.shift.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ShiftQuotaExhaustedExceptionDomainExceptionTest extends ShiftQuotaExhaustedExceptionDomainException {

    ShiftQuotaExhaustedExceptionDomainExceptionTest() {
        super("shift-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ShiftQuotaExhaustedExceptionDomainException ex = new ShiftQuotaExhaustedExceptionDomainException("shift-1");
        TestIo.input("shiftId", "shift-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ShiftQuotaExhausted", ex.getErrorCode());
        assertEquals("号源已约满: shift-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
