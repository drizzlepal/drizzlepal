package com.drizzlepal.domains.auth.application.model;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class AccessTokenPayloadTest {

    @Test
    void constructorAndGetters() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusHours(1);
        AccessTokenPayload payload = new AccessTokenPayload("u1", "s1", "testuser", now, expiresAt);
        TestIo.input("userId", "u1");
        TestIo.input("sessionId", "s1");
        TestIo.input("username", "testuser");
        TestIo.output("userId", payload.getUserId());
        TestIo.output("sessionId", payload.getSessionId());
        TestIo.output("username", payload.getUsername());
        TestIo.output("issuedAt", payload.getIssuedAt());
        TestIo.output("expiresAt", payload.getExpiresAt());
        assertEquals("u1", payload.getUserId());
        assertEquals("s1", payload.getSessionId());
        assertEquals("testuser", payload.getUsername());
        assertEquals(now, payload.getIssuedAt());
        assertEquals(expiresAt, payload.getExpiresAt());
    }

}
