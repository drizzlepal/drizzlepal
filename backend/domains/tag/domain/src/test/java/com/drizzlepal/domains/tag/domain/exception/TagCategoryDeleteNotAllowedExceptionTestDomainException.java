package com.drizzlepal.domains.tag.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryDeleteNotAllowedExceptionTestDomainException
        extends TagCategoryDeleteNotAllowedExceptionDomainException {

    TagCategoryDeleteNotAllowedExceptionTestDomainException() {
        super("下存在子类别");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        TagCategoryDeleteNotAllowedExceptionDomainException ex = new TagCategoryDeleteNotAllowedExceptionDomainException(
                "下存在子类别");
        TestIo.input("message", "下存在子类别");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagCategoryDeleteNotAllowed", ex.getErrorCode());
        assertEquals("下存在子类别", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
