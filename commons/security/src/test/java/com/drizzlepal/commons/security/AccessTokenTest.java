package com.drizzlepal.commons.security;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class AccessTokenTest {

    @Test
    void constructorAndGetters() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusHours(1);
        AccessToken token = new AccessToken("u1", "s1", "testuser", now, expiresAt);
        TestIo.input("userId", "u1");
        TestIo.input("sessionId", "s1");
        TestIo.input("username", "testuser");
        TestIo.output("userId", token.getUserId());
        TestIo.output("sessionId", token.getSessionId());
        TestIo.output("username", token.getUsername());
        TestIo.output("issuedAt", token.getIssuedAt());
        TestIo.output("expiresAt", token.getExpiresAt());
        assertEquals("u1", token.getUserId());
        assertEquals("s1", token.getSessionId());
        assertEquals("testuser", token.getUsername());
        assertEquals(now, token.getIssuedAt());
        assertEquals(expiresAt, token.getExpiresAt());
    }

}
