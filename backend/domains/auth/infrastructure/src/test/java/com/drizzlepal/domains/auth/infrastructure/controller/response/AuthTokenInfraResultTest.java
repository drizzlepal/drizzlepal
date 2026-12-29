package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AuthTokenInfraResultTest {

    @Test
    void constructor_shouldExposeAllFields() {
        LocalDateTime accessExpiresAt = LocalDateTime.of(2026, 8, 12, 11, 0);
        LocalDateTime refreshExpiresAt = LocalDateTime.of(2026, 8, 13, 10, 0);

        TestIo.input("userId", "user-1");
        AuthTokenInfraResult result = new AuthTokenInfraResult("user-1", "session-1", "access-token",
                accessExpiresAt, "refresh-token", refreshExpiresAt);
        TestIo.output("userId", result.getUserId());

        assertEquals("user-1", result.getUserId());
        assertEquals("session-1", result.getSessionId());
        assertEquals("access-token", result.getAccessToken());
        assertEquals(accessExpiresAt, result.getAccessTokenExpiresAt());
        assertEquals("refresh-token", result.getRefreshToken());
        assertEquals(refreshExpiresAt, result.getRefreshTokenExpiresAt());
    }

    @Test
    void defaultConstructor_shouldHaveNullDefaults() {
        TestIo.input("call", "defaultConstructor");
        AuthTokenInfraResult result = new AuthTokenInfraResult();
        TestIo.output("userIdNull", result.getUserId() == null);

        assertNull(result.getUserId());
        assertNull(result.getAccessToken());
    }

}
