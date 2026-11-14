package com.drizzlepal.domains.schedule.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleNotFoundExceptionDomainExceptionTest extends ScheduleNotFoundExceptionDomainException {

    ScheduleNotFoundExceptionDomainExceptionTest() {
        super("s-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ScheduleNotFoundExceptionDomainException ex = new ScheduleNotFoundExceptionDomainException("s-1");
        TestIo.input("scheduleId", "s-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ScheduleNotFound", ex.getErrorCode());
        assertEquals("日程不存在: s-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
