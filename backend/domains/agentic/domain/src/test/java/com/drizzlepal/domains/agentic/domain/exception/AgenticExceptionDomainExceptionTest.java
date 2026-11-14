package com.drizzlepal.domains.agentic.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.common.domain.exception.DomainException;

import static org.junit.jupiter.api.Assertions.*;

class AgenticExceptionDomainExceptionTest extends DomainException {

    AgenticExceptionDomainExceptionTest() {
        super("test");
    }

    @Test
    void shouldDeriveErrorCodeFromSessionNotFoundException() {
        SessionNotFoundExceptionDomainException ex = new SessionNotFoundExceptionDomainException(
                SessionIdDomainValueObj.newId());
        TestIo.input("sessionId", "newId()");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("SessionNotFound", ex.getErrorCode());
        assertTrue(ex.getMessage().startsWith("会话未找到: "));
    }

    @Test
    void shouldDeriveErrorCodeFromProviderNotFoundException() {
        ProviderNotFoundExceptionDomainException ex = new ProviderNotFoundExceptionDomainException(
                ProviderIdDomainValueObj.newId());
        TestIo.input("providerId", "newId()");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("ProviderNotFound", ex.getErrorCode());
        assertTrue(ex.getMessage().startsWith("提供商未找到: "));
    }

    @Test
    void shouldDeriveErrorCodeFromProviderNameDuplicateException() {
        DomainException ex = new ProviderNameDuplicateExceptionDomainException("OpenAI");
        TestIo.input("name", "OpenAI");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("ProviderNameDuplicate", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("OpenAI"));
    }

}
