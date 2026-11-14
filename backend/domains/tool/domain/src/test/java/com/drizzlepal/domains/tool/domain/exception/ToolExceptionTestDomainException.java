package com.drizzlepal.domains.tool.domain.exception;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.exception.DomainException;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ToolExceptionTestDomainException extends DomainException {

    ToolExceptionTestDomainException() {
        super("test");
    }

    @Test
    void shouldThrowExecutionExceptionWithMessage() {
        TestIo.input("message", "参数校验失败");
        ToolExecutionExceptionDomainException ex = new ToolExecutionExceptionDomainException("参数校验失败");
        TestIo.output("message", ex.getMessage());
        assertEquals("参数校验失败", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test
    void shouldThrowExecutionExceptionWithMessageAndCause() {
        IllegalStateException cause = new IllegalStateException("根因");
        TestIo.input("message", "执行失败");
        ToolExecutionExceptionDomainException ex = new ToolExecutionExceptionDomainException("执行失败", cause);
        TestIo.output("causeMessage", ex.getCause().getMessage());
        assertEquals("执行失败", ex.getMessage());
        assertSame(cause, ex.getCause());
    }

    @Test
    void shouldThrowNotFoundExceptionWithToolId() {
        TestIo.input("id", "tool-1");
        ToolNotFoundExceptionDomainException ex = new ToolNotFoundExceptionDomainException("tool-1");
        TestIo.output("message", ex.getMessage());
        assertEquals("工具不存在: tool-1", ex.getMessage());
    }

    @Test
    void shouldThrowTagNotFoundExceptionWithTagId() {
        TestIo.input("tagId", "tag-1");
        ToolTagNotFoundExceptionDomainException ex = new ToolTagNotFoundExceptionDomainException("tag-1");
        TestIo.output("message", ex.getMessage());
        assertEquals("工具标签不存在: tag-1", ex.getMessage());
    }

    @Test
    void shouldThrowCodeDuplicateExceptionWithCode() {
        TestIo.input("code", "base64.encode");
        ToolCodeDuplicateExceptionDomainException ex = new ToolCodeDuplicateExceptionDomainException("base64.encode");
        TestIo.output("message", ex.getMessage());
        assertEquals("工具编码已存在: base64.encode", ex.getMessage());
    }

    @Test
    void shouldThrowCodeNotFoundExceptionWithCode() {
        TestIo.input("code", "unknown.tool");
        ToolCodeNotFoundExceptionDomainException ex = new ToolCodeNotFoundExceptionDomainException("unknown.tool");
        TestIo.output("message", ex.getMessage());
        assertEquals("工具编码不存在或未实现: unknown.tool", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodesFromSimpleClassNames() {
        TestIo.input("exceptionClass", ToolExecutionExceptionDomainException.class.getSimpleName());
        TestIo.output("executionErrorCode", new ToolExecutionExceptionDomainException("x").getErrorCode());
        assertEquals("ToolExecution", new ToolExecutionExceptionDomainException("x").getErrorCode());
        assertEquals("ToolNotFound", new ToolNotFoundExceptionDomainException("tool-1").getErrorCode());
        assertEquals("ToolTagNotFound", new ToolTagNotFoundExceptionDomainException("tag-1").getErrorCode());
        assertEquals("ToolCodeDuplicate", new ToolCodeDuplicateExceptionDomainException("c").getErrorCode());
        assertEquals("ToolCodeNotFound", new ToolCodeNotFoundExceptionDomainException("c").getErrorCode());
    }

    @Test
    void shouldBeRuntimeExceptionSubclasses() {
        TestIo.input("exceptions", "tool-domain-exceptions");
        TestIo.output("isRuntimeException", new ToolExecutionExceptionDomainException("x") instanceof RuntimeException);
        assertInstanceOf(RuntimeException.class, new ToolExecutionExceptionDomainException("x"));
        assertInstanceOf(RuntimeException.class, new ToolNotFoundExceptionDomainException("tool-1"));
        assertInstanceOf(RuntimeException.class, new ToolTagNotFoundExceptionDomainException("tag-1"));
        assertInstanceOf(RuntimeException.class, new ToolCodeDuplicateExceptionDomainException("c"));
        assertInstanceOf(RuntimeException.class, new ToolCodeNotFoundExceptionDomainException("c"));
    }

}
