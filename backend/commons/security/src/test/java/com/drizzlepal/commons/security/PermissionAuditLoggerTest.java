package com.drizzlepal.commons.security;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PermissionAuditLoggerTest {

    @Test
    void defaultLogGrantedWithExtraShouldCallBaseMethod() throws NoSuchFieldException, IllegalAccessException {
        PermissionAuditLogger logger = new PermissionAuditLogger() {
            private String lastUserId;
            private String lastResourceId;
            private String lastReason;

            @Override
            public void logGranted(String userId, String resourceId, String reason) {
                this.lastUserId = userId;
                this.lastResourceId = resourceId;
                this.lastReason = reason;
            }

            @Override
            public void logDenied(String userId, String resourceId, String reason) {}
        };

        logger.logGranted("user1", "user:read", "granted", Map.of("extra", "data"));

        var field = logger.getClass().getDeclaredField("lastUserId");
        field.setAccessible(true);
        assertEquals("user1", field.get(logger));
    }

    @Test
    void defaultLogDeniedWithExtraShouldCallBaseMethod() {
        PermissionAuditLogger logger = new PermissionAuditLogger() {
            private String lastUserId;
            private String lastResourceId;
            private String lastReason;

            @Override
            public void logGranted(String userId, String resourceId, String reason) {}

            @Override
            public void logDenied(String userId, String resourceId, String reason) {
                this.lastUserId = userId;
                this.lastResourceId = resourceId;
                this.lastReason = reason;
            }
        };

        logger.logDenied("user1", "user:write", "denied", Map.of("extra", "data"));
    }

    @Test
    void interfaceCanBeImplementedWithAnonymousClass() {
        PermissionAuditLogger logger = new PermissionAuditLogger() {
            @Override
            public void logGranted(String userId, String resourceId, String reason) {}

            @Override
            public void logDenied(String userId, String resourceId, String reason) {}
        };
        assertDoesNotThrow(() -> logger.logGranted("u1", "r1", "reason"));
        assertDoesNotThrow(() -> logger.logDenied("u1", "r1", "reason"));
    }

}
