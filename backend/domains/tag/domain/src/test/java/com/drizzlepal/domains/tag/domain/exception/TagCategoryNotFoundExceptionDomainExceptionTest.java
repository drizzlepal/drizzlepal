package com.drizzlepal.domains.tag.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryNotFoundExceptionDomainExceptionTest extends TagCategoryNotFoundExceptionDomainException {

    TagCategoryNotFoundExceptionDomainExceptionTest() {
        super("cat-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        TagCategoryNotFoundExceptionDomainException ex = new TagCategoryNotFoundExceptionDomainException("cat-1");
        TestIo.input("categoryId", "cat-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagCategoryNotFound", ex.getErrorCode());
        assertEquals("标签类别不存在: cat-1", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
