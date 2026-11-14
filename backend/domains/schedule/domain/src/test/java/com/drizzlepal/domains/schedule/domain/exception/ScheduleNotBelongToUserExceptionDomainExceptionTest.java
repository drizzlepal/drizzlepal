package com.drizzlepal.domains.schedule.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleNotBelongToUserExceptionDomainExceptionTest extends ScheduleNotBelongToUserExceptionDomainException {

    ScheduleNotBelongToUserExceptionDomainExceptionTest() {
        super("s-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ScheduleNotBelongToUserExceptionDomainException ex = new ScheduleNotBelongToUserExceptionDomainException("s-1");
        TestIo.input("scheduleId", "s-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ScheduleNotBelongToUser", ex.getErrorCode());
        assertEquals("日程不属于当前用户: s-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
