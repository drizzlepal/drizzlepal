package com.drizzlepal.domains.tag.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagAliasDuplicateExceptionTestDomainException extends TagAliasDuplicateExceptionDomainException {

    TagAliasDuplicateExceptionTestDomainException() {
        super("hot");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        TagAliasDuplicateExceptionDomainException ex = new TagAliasDuplicateExceptionDomainException("hot");
        TestIo.input("alias", "hot");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagAliasDuplicate", ex.getErrorCode());
        assertEquals("该别名已被其他标签占用: hot", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
