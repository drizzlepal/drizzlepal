package com.drizzlepal.commons.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PermissionDeniedExceptionTest {

    @Test
    void constructorWithMessageAndResourceId() {
        PermissionDeniedException ex = new PermissionDeniedException("无权访问资源: user:create", "user:create");
        assertEquals("无权访问资源: user:create", ex.getMessage());
        assertEquals("user:create", ex.getResourceId());
        assertNull(ex.getCause());
    }

    @Test
    void constructorWithMessageResourceIdAndCause() {
        Throwable cause = new RuntimeException("原始异常");
        PermissionDeniedException ex = new PermissionDeniedException("无权访问资源: user:create", "user:create", cause);
        assertEquals("无权访问资源: user:create", ex.getMessage());
        assertEquals("user:create", ex.getResourceId());
        assertSame(cause, ex.getCause());
    }

    @Test
    void getResourceIdReturnsCorrectValue() {
        PermissionDeniedException ex = new PermissionDeniedException("msg", "resource123");
        assertEquals("resource123", ex.getResourceId());
    }

    @Test
    void exceptionIsRuntimeException() {
        PermissionDeniedException ex = new PermissionDeniedException("msg", "res");
        assertTrue(ex instanceof RuntimeException);
    }

}
