package com.drizzlepal.domains.schedule.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleTagNotFoundExceptionTestDomainException extends ScheduleTagNotFoundExceptionDomainException {

    ScheduleTagNotFoundExceptionTestDomainException() {
        super("tag-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ScheduleTagNotFoundExceptionDomainException ex = new ScheduleTagNotFoundExceptionDomainException("tag-1");
        TestIo.input("tagId", "tag-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ScheduleTagNotFound", ex.getErrorCode());
        assertEquals("日程引用的标签不存在: tag-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
