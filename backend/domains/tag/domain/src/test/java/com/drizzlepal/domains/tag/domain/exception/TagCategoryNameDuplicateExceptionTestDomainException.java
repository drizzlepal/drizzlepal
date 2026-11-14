package com.drizzlepal.domains.tag.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryNameDuplicateExceptionTestDomainException extends TagCategoryNameDuplicateExceptionDomainException {

    TagCategoryNameDuplicateExceptionTestDomainException() {
        super("默认分类");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        TagCategoryNameDuplicateExceptionDomainException ex = new TagCategoryNameDuplicateExceptionDomainException(
                "默认分类");
        TestIo.input("name", "默认分类");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagCategoryNameDuplicate", ex.getErrorCode());
        assertEquals("标签类别名称已存在: 默认分类", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
