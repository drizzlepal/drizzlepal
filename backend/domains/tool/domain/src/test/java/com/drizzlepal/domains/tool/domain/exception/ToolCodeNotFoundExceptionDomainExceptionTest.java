package com.drizzlepal.domains.tool.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ToolCodeNotFoundExceptionDomainExceptionTest extends ToolCodeNotFoundExceptionDomainException {

    ToolCodeNotFoundExceptionDomainExceptionTest() {
        super("crypto.aes");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ToolCodeNotFoundExceptionDomainException ex = new ToolCodeNotFoundExceptionDomainException("crypto.aes");
        TestIo.input("code", "crypto.aes");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ToolCodeNotFound", ex.getErrorCode());
        assertEquals("工具编码不存在或未实现: crypto.aes", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
