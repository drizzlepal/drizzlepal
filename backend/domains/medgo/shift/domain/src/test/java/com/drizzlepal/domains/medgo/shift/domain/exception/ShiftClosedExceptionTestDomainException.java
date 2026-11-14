package com.drizzlepal.domains.medgo.shift.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ShiftClosedExceptionTestDomainException extends ShiftClosedExceptionDomainException {

    ShiftClosedExceptionTestDomainException() {
        super("shift-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ShiftClosedExceptionDomainException ex = new ShiftClosedExceptionDomainException("shift-1");
        TestIo.input("shiftId", "shift-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ShiftClosed", ex.getErrorCode());
        assertEquals("排班已停诊，不可预约: shift-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
