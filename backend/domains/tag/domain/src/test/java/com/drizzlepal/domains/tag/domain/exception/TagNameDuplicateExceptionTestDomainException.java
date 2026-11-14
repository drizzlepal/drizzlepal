package com.drizzlepal.domains.tag.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagNameDuplicateExceptionTestDomainException extends TagNameDuplicateExceptionDomainException {

    TagNameDuplicateExceptionTestDomainException() {
        super("热门");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        TagNameDuplicateExceptionDomainException ex = new TagNameDuplicateExceptionDomainException("热门");
        TestIo.input("name", "热门");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagNameDuplicate", ex.getErrorCode());
        assertEquals("已存在同名标签: 热门", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
