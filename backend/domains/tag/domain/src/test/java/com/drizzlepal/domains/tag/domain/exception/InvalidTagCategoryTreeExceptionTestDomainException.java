package com.drizzlepal.domains.tag.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class InvalidTagCategoryTreeExceptionTestDomainException extends InvalidTagCategoryTreeExceptionDomainException {

    InvalidTagCategoryTreeExceptionTestDomainException() {
        super("环形父类别");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        InvalidTagCategoryTreeExceptionDomainException ex = new InvalidTagCategoryTreeExceptionDomainException(
                "环形父类别");
        TestIo.input("message", "环形父类别");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("InvalidTagCategoryTree", ex.getErrorCode());
        assertEquals("环形父类别", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
