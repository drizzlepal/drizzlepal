package com.drizzlepal.domains.resume.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class BuiltinTemplateOperationExceptionDomainExceptionTest extends BuiltinTemplateOperationExceptionDomainException {

    BuiltinTemplateOperationExceptionDomainExceptionTest() {
        super("tpl-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        BuiltinTemplateOperationExceptionDomainException ex = new BuiltinTemplateOperationExceptionDomainException(
                "tpl-1");
        TestIo.input("templateId", "tpl-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("BuiltinTemplateOperation", ex.getErrorCode());
        assertEquals("内置模板不可修改: tpl-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
