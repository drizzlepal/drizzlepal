package com.drizzlepal.domains.resume.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ResumeNotBelongToUserExceptionTestDomainException extends ResumeNotBelongToUserExceptionDomainException {

    ResumeNotBelongToUserExceptionTestDomainException() {
        super("resume-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ResumeNotBelongToUserExceptionDomainException ex = new ResumeNotBelongToUserExceptionDomainException(
                "resume-1");
        TestIo.input("resumeId", "resume-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ResumeNotBelongToUser", ex.getErrorCode());
        assertEquals("简历不属于当前用户: resume-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
