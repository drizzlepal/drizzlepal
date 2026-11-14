package com.drizzlepal.domains.tag.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagReferencedExceptionDomainExceptionTest extends TagReferencedExceptionDomainException {

    TagReferencedExceptionDomainExceptionTest() {
        super("tag-1", 3L);
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        TagReferencedExceptionDomainException ex = new TagReferencedExceptionDomainException("tag-1", 3L);
        TestIo.input("tagId", "tag-1");
        TestIo.input("references", 3L);
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagReferenced", ex.getErrorCode());
        assertEquals("标签 tag-1 仍被引用 3 处，无法删除；请先解除引用或改用合并", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
