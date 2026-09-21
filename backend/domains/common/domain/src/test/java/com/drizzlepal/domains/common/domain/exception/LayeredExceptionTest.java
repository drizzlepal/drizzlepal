package com.drizzlepal.domains.common.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.application.exception.ApplicationException;
import com.drizzlepal.domains.common.infrastructure.exception.InfrastructureException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

class LayeredExceptionTest {

    private static final class TestDomainException extends DomainException {

        private TestDomainException(String message) {
            super(message);
        }

        private TestDomainException(String message, Throwable cause) {
            super(message, cause);
        }

    }

    private static final class TestApplicationException extends ApplicationException {

        private TestApplicationException(String message) {
            super(message);
        }

    }

    private static final class TestInfrastructureException extends InfrastructureException {

        private TestInfrastructureException(String message) {
            super(message);
        }

    }

    @Test
    void derivesErrorCodeFromDomainExceptionSubclass() {
        DomainException ex = new TestDomainException("领域规则校验失败");
        TestIo.input("message", "领域规则校验失败");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TestDomain", ex.getErrorCode());
        assertEquals("领域规则校验失败", ex.getMessage());
    }

    @Test
    void derivesErrorCodeFromApplicationExceptionSubclass() {
        ApplicationException ex = new TestApplicationException("实体不存在");
        TestIo.input("message", "实体不存在");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("TestApplication", ex.getErrorCode());
    }

    @Test
    void derivesErrorCodeFromInfrastructureExceptionSubclass() {
        InfrastructureException ex = new TestInfrastructureException("Redis 访问失败");
        TestIo.input("message", "Redis 访问失败");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("TestInfrastructure", ex.getErrorCode());
    }

    @Test
    void carriesMessageAndCause() {
        Throwable cause = new IllegalStateException("connection refused");
        DomainException ex = new TestDomainException("读取失败", cause);
        TestIo.input("cause", cause.getMessage());
        TestIo.output("cause", ex.getCause());
        TestIo.output("message", ex.getMessage());
        assertSame(cause, ex.getCause());
        assertEquals("读取失败", ex.getMessage());
    }

    @Test
    void subclassesAreRuntimeExceptions() {
        DomainException domainEx = new TestDomainException("msg");
        ApplicationException appEx = new TestApplicationException("msg");
        InfrastructureException infraEx = new TestInfrastructureException("msg");
        TestIo.input("exceptions", "domain/application/infrastructure");
        TestIo.output("domainIsRuntime", domainEx instanceof RuntimeException);
        TestIo.output("applicationIsRuntime", appEx instanceof RuntimeException);
        TestIo.output("infrastructureIsRuntime", infraEx instanceof RuntimeException);
        assertInstanceOf(RuntimeException.class, domainEx);
        assertInstanceOf(RuntimeException.class, appEx);
        assertInstanceOf(RuntimeException.class, infraEx);
    }

}
