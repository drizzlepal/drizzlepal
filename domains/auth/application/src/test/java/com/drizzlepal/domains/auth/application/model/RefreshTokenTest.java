package com.drizzlepal.domains.auth.application.model;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.exception.InvalidRefreshTokenException;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RefreshTokenTest {

    @Test
    void constructorAndGetters() {
        RefreshTokenId id = new RefreshTokenId("rt1");
        SessionId sessionId = new SessionId("s1");
        String tokenHash = "hash123";
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(7);
        RefreshTokenId rotatedFromId = new RefreshTokenId("rt0");
        RefreshToken token = new RefreshToken(id, sessionId, tokenHash, expiresAt, rotatedFromId, null);
        assertEquals(id, token.getId());
        assertEquals(sessionId, token.getSessionId());
        assertEquals(tokenHash, token.getTokenHash());
        assertEquals(expiresAt, token.getExpiresAt());
        assertEquals(rotatedFromId, token.getRotatedFromId());
        assertNull(token.getRevokedAt());
    }

    @Test
    void constructorAllowsNullRotatedFromId() {
        RefreshToken token = new RefreshToken(new RefreshTokenId("rt1"), new SessionId("s1"), "hash",
                LocalDateTime.now().plusDays(7), null, null);
        assertNull(token.getRotatedFromId());
    }

    @Test
    void ensureRefreshTokenValidPassesWhenNotRevokedAndNotExpired() {
        RefreshToken token = new RefreshToken(new RefreshTokenId("rt1"), new SessionId("s1"), "hash",
                LocalDateTime.now().plusDays(1), null, null);
        assertDoesNotThrow(() -> token.ensureRefreshTokenValid(LocalDateTime.now()));
    }

    @Test
    void ensureRefreshTokenValidThrowsWhenRevoked() {
        RefreshToken token = new RefreshToken(new RefreshTokenId("rt1"), new SessionId("s1"), "hash",
                LocalDateTime.now().plusDays(1), null, LocalDateTime.now());
        assertThrows(InvalidRefreshTokenException.class, () -> token.ensureRefreshTokenValid(LocalDateTime.now()));
    }

    @Test
    void ensureRefreshTokenValidThrowsWhenExpired() {
        RefreshToken token = new RefreshToken(new RefreshTokenId("rt1"), new SessionId("s1"), "hash",
                LocalDateTime.now().minusDays(1), null, null);
        assertThrows(InvalidRefreshTokenException.class, () -> token.ensureRefreshTokenValid(LocalDateTime.now()));
    }

}
