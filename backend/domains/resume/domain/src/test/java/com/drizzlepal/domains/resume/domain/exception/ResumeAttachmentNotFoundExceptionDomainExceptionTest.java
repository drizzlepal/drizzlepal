package com.drizzlepal.domains.resume.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ResumeAttachmentNotFoundExceptionDomainExceptionTest extends ResumeAttachmentNotFoundExceptionDomainException {

    ResumeAttachmentNotFoundExceptionDomainExceptionTest() {
        super("att-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ResumeAttachmentNotFoundExceptionDomainException ex =
                new ResumeAttachmentNotFoundExceptionDomainException("att-1");
        TestIo.input("attachmentId", "att-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ResumeAttachmentNotFound", ex.getErrorCode());
        assertEquals("简历附件不存在: att-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
