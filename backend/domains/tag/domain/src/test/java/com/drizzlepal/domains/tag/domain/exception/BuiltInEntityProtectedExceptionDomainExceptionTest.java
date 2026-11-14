package com.drizzlepal.domains.tag.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class BuiltInEntityProtectedExceptionDomainExceptionTest
        extends BuiltInEntityProtectedExceptionDomainException {

    BuiltInEntityProtectedExceptionDomainExceptionTest() {
        super("标签", "cat-1");
    }

    @Test
    void shouldDeriveErrorCodeAndMessage() {
        BuiltInEntityProtectedExceptionDomainException ex = new BuiltInEntityProtectedExceptionDomainException("标签",
                "cat-1");
        TestIo.input("entity", "标签");
        TestIo.input("id", "cat-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("BuiltInEntityProtected", ex.getErrorCode());
        assertEquals("系统内置标签 (cat-1) 不允许删除，主键不可变", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }

}
