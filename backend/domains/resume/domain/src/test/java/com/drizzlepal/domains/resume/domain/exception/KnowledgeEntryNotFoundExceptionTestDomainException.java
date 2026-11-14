package com.drizzlepal.domains.resume.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class KnowledgeEntryNotFoundExceptionTestDomainException extends KnowledgeEntryNotFoundExceptionDomainException {

    KnowledgeEntryNotFoundExceptionTestDomainException() {
        super("kb-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        KnowledgeEntryNotFoundExceptionDomainException ex = new KnowledgeEntryNotFoundExceptionDomainException("kb-1");
        TestIo.input("knowledgeId", "kb-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("KnowledgeEntryNotFound", ex.getErrorCode());
        assertEquals("知识条目不存在: kb-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
