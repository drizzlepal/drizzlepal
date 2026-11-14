package com.drizzlepal.domains.resume.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ResumeTemplateNotFoundExceptionTestDomainException extends ResumeTemplateNotFoundExceptionDomainException {

    ResumeTemplateNotFoundExceptionTestDomainException() {
        super("tpl-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ResumeTemplateNotFoundExceptionDomainException ex = new ResumeTemplateNotFoundExceptionDomainException("tpl-1");
        TestIo.input("templateId", "tpl-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ResumeTemplateNotFound", ex.getErrorCode());
        assertEquals("简历模板不存在: tpl-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
