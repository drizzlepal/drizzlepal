package com.drizzlepal.domains.tag.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagNotFoundExceptionTestDomainException extends TagNotFoundExceptionDomainException {

    TagNotFoundExceptionTestDomainException() {
        super("tag-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        TagNotFoundExceptionDomainException ex = new TagNotFoundExceptionDomainException("tag-1");
        TestIo.input("tagId", "tag-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagNotFound", ex.getErrorCode());
        assertEquals("标签不存在: tag-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
