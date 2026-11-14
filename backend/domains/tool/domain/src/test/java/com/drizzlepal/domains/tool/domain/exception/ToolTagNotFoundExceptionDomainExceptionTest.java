package com.drizzlepal.domains.tool.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ToolTagNotFoundExceptionDomainExceptionTest extends ToolTagNotFoundExceptionDomainException {

    ToolTagNotFoundExceptionDomainExceptionTest() {
        super("tag-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        ToolTagNotFoundExceptionDomainException ex = new ToolTagNotFoundExceptionDomainException("tag-1");
        TestIo.input("tagId", "tag-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ToolTagNotFound", ex.getErrorCode());
        assertEquals("工具标签不存在: tag-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
