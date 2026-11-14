package com.drizzlepal.domains.tag.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryNotProvidedExceptionTestDomainException extends TagCategoryNotProvidedExceptionDomainException {

    TagCategoryNotProvidedExceptionTestDomainException() {
        super();
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        TagCategoryNotProvidedExceptionDomainException ex = new TagCategoryNotProvidedExceptionDomainException();
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagCategoryNotProvided", ex.getErrorCode());
        assertEquals("标签必须至少属于一个类别", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
