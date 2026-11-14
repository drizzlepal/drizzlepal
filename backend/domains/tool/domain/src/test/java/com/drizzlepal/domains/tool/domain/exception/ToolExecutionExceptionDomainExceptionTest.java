package com.drizzlepal.domains.tool.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ToolExecutionExceptionDomainExceptionTest extends ToolExecutionExceptionDomainException {

    ToolExecutionExceptionDomainExceptionTest() {
        super("计算失败", new IllegalStateException("root"));
    }

    @Test
    void shouldSupportBothConstructors() {
        ToolExecutionExceptionDomainException ex1 = new ToolExecutionExceptionDomainException("计算失败");
        TestIo.input("message", "计算失败");
        TestIo.output("errorCode", ex1.getErrorCode());
        TestIo.output("message", ex1.getMessage());
        assertEquals("ToolExecution", ex1.getErrorCode());
        assertEquals("计算失败", ex1.getMessage());
        assertNull(ex1.getCause());

        ToolExecutionExceptionDomainException ex2 = new ToolExecutionExceptionDomainException("计算失败",
                new IllegalStateException("root"));
        TestIo.input("causeMessage", "root");
        TestIo.output("causeMessage2", ex2.getCause().getMessage());
        assertEquals("ToolExecution", ex2.getErrorCode());
        assertEquals("计算失败", ex2.getMessage());
        assertEquals("root", ex2.getCause().getMessage());
        assertInstanceOf(RuntimeException.class, ex2);
    }

}
