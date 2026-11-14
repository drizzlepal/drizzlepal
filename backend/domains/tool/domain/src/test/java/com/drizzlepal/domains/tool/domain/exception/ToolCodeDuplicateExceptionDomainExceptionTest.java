package com.drizzlepal.domains.tool.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ToolCodeDuplicateExceptionDomainExceptionTest extends ToolCodeDuplicateExceptionDomainException {

    ToolCodeDuplicateExceptionDomainExceptionTest() {
        super("crypto.aes");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ToolCodeDuplicateExceptionDomainException ex = new ToolCodeDuplicateExceptionDomainException("crypto.aes");
        TestIo.input("code", "crypto.aes");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ToolCodeDuplicate", ex.getErrorCode());
        assertEquals("工具编码已存在: crypto.aes", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
