package com.drizzlepal.domains.resume.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ResumeNotFoundExceptionDomainExceptionTest extends ResumeNotFoundExceptionDomainException {

    ResumeNotFoundExceptionDomainExceptionTest() {
        super("resume-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ResumeNotFoundExceptionDomainException ex = new ResumeNotFoundExceptionDomainException("resume-1");
        TestIo.input("resumeId", "resume-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ResumeNotFound", ex.getErrorCode());
        assertEquals("简历不存在: resume-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
