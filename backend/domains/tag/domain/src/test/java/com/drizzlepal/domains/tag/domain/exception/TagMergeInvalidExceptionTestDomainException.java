package com.drizzlepal.domains.tag.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagMergeInvalidExceptionTestDomainException extends TagMergeInvalidExceptionDomainException {

    TagMergeInvalidExceptionTestDomainException() {
        super("目标标签不存在");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        TagMergeInvalidExceptionDomainException ex = new TagMergeInvalidExceptionDomainException("目标标签不存在");
        TestIo.input("message", "目标标签不存在");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagMergeInvalid", ex.getErrorCode());
        assertEquals("目标标签不存在", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
