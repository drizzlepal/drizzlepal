package com.drizzlepal.domains.port.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class PortExecutionExceptionDomainExceptionTest extends PortExecutionExceptionDomainException {

    PortExecutionExceptionDomainExceptionTest() {
        super("PORT-ERR", "执行失败");
    }

    @Test
    void shouldSupportAllConstructors() {
        PortExecutionExceptionDomainException ex1 = new PortExecutionExceptionDomainException("PORT-ERR", "执行失败");
        TestIo.input("errorCode", "PORT-ERR");
        TestIo.output("message", ex1.getMessage());
        TestIo.output("details", ex1.getDetails());
        assertEquals("PortExecution", ex1.getErrorCode());
        assertEquals("执行失败", ex1.getMessage());
        assertNull(ex1.getDetails());

        PortExecutionExceptionDomainException ex2 = new PortExecutionExceptionDomainException("PORT-ERR", "执行失败",
                "堆栈详情");
        TestIo.input("details", "堆栈详情");
        TestIo.output("details2", ex2.getDetails());
        assertEquals("PortExecution", ex2.getErrorCode());
        assertEquals("堆栈详情", ex2.getDetails());

        PortExecutionExceptionDomainException ex3 = new PortExecutionExceptionDomainException("PORT-ERR", "执行失败",
                new IllegalStateException("cause"));
        TestIo.input("causeMessage", "cause");
        TestIo.output("details3", ex3.getDetails());
        assertEquals("PortExecution", ex3.getErrorCode());
        assertEquals("执行失败", ex3.getMessage());
        assertEquals("cause", ex3.getDetails());
        assertEquals("cause", ex3.getCause().getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromBaseClass() {
        DomainException base = new DomainException("base message") {
        };
        TestIo.input("message", "base message");
        TestIo.output("errorCode", base.getErrorCode());
        assertEquals("base message", base.getMessage());
        assertNotNull(base.getErrorCode());
        assertInstanceOf(RuntimeException.class, base);
    }

}
