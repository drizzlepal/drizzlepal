package com.drizzlepal.domains.schedule.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class InvalidScheduleTimeRangeExceptionTestDomainException
        extends InvalidScheduleTimeRangeExceptionDomainException {

    InvalidScheduleTimeRangeExceptionTestDomainException() {
        super();
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        InvalidScheduleTimeRangeExceptionDomainException ex = new InvalidScheduleTimeRangeExceptionDomainException();
        TestIo.input("exception", "InvalidScheduleTimeRangeExceptionDomainException");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("InvalidScheduleTimeRange", ex.getErrorCode());
        assertEquals("日程结束时间不能早于开始时间", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
