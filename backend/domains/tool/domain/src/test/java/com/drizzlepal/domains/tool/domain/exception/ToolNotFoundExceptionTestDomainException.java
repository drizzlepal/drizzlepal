package com.drizzlepal.domains.tool.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ToolNotFoundExceptionTestDomainException extends ToolNotFoundExceptionDomainException {

    ToolNotFoundExceptionTestDomainException() {
        super("tool-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ToolNotFoundExceptionDomainException ex = new ToolNotFoundExceptionDomainException("tool-1");
        TestIo.input("id", "tool-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ToolNotFound", ex.getErrorCode());
        assertEquals("工具不存在: tool-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
