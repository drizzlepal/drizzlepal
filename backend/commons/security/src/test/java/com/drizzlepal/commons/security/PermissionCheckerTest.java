package com.drizzlepal.commons.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PermissionCheckerTest {

    @Test
    void defaultImplementationOfIsGrantedShouldBeImplementedBySubclass() {
        PermissionChecker checker = (userId, resourceId) -> "user:read".equals(resourceId);

        assertTrue(checker.isGranted("user1", "user:read"));
        assertFalse(checker.isGranted("user1", "user:write"));
    }

    @Test
    void ensureGrantedShouldNotThrowWhenGranted() {
        PermissionChecker checker = (userId, resourceId) -> true;
        assertDoesNotThrow(() -> checker.ensureGranted("user1", "any:resource"));
    }

    @Test
    void ensureGrantedShouldThrowWhenNotGranted() {
        PermissionChecker checker = (userId, resourceId) -> false;
        PermissionDeniedException ex = assertThrows(PermissionDeniedException.class,
                () -> checker.ensureGranted("user1", "user:create"));
        assertEquals("无权访问资源: user:create", ex.getMessage());
        assertEquals("user:create", ex.getResourceId());
    }

}
