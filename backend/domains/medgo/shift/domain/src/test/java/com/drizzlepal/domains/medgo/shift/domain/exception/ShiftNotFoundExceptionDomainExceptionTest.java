package com.drizzlepal.domains.medgo.shift.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ShiftNotFoundExceptionDomainExceptionTest extends ShiftNotFoundExceptionDomainException {

    ShiftNotFoundExceptionDomainExceptionTest() {
        super("shift-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ShiftNotFoundExceptionDomainException ex = new ShiftNotFoundExceptionDomainException("shift-1");
        TestIo.input("shiftId", "shift-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ShiftNotFound", ex.getErrorCode());
        assertEquals("号源排班不存在: shift-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
