package com.drizzlepal.domains.tag.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagSlugDuplicateExceptionDomainExceptionTest extends TagSlugDuplicateExceptionDomainException {

    TagSlugDuplicateExceptionDomainExceptionTest() {
        super("hot-news");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        TagSlugDuplicateExceptionDomainException ex = new TagSlugDuplicateExceptionDomainException("hot-news");
        TestIo.input("slug", "hot-news");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagSlugDuplicate", ex.getErrorCode());
        assertEquals("该 slug 已被其他标签占用: hot-news", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
