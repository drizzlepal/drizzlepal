package com.drizzlepal.domains.auth.application.model;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.exception.InvalidRefreshTokenException;
import com.drizzlepal.domains.auth.domain.model.aggregate.RefreshToken;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenId;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionId;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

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
        TestIo.input("id", id.getValue());
        TestIo.input("tokenHash", tokenHash);
        TestIo.output("id", token.getId().getValue());
        TestIo.output("sessionId", token.getSessionId().getValue());
        TestIo.output("tokenHash", token.getTokenHash());
        TestIo.output("expiresAt", token.getExpiresAt());
        TestIo.output("rotatedFromId", token.getRotatedFromId().getValue());
        TestIo.output("revokedAt", token.getRevokedAt());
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
        TestIo.input("id", "rt1");
        TestIo.input("rotatedFromId", (Object) null);
        TestIo.output("rotatedFromId", token.getRotatedFromId());
        assertNull(token.getRotatedFromId());
    }

    @Test
    void ensureRefreshTokenValidPassesWhenNotRevokedAndNotExpired() {
        RefreshToken token = new RefreshToken(new RefreshTokenId("rt1"), new SessionId("s1"), "hash",
                LocalDateTime.now().plusDays(1), null, null);
        TestIo.input("expiresAt", token.getExpiresAt());
        TestIo.input("revokedAt", (Object) null);
        TestIo.output("noException", true);
        assertDoesNotThrow(() -> token.ensureRefreshTokenValid(LocalDateTime.now()));
    }

    @Test
    void ensureRefreshTokenValidThrowsWhenRevoked() {
        RefreshToken token = new RefreshToken(new RefreshTokenId("rt1"), new SessionId("s1"), "hash",
                LocalDateTime.now().plusDays(1), null, LocalDateTime.now());
        TestIo.input("revokedAt", token.getRevokedAt());
        TestIo.output("exception", InvalidRefreshTokenException.class.getSimpleName());
        assertThrows(InvalidRefreshTokenException.class, () -> token.ensureRefreshTokenValid(LocalDateTime.now()));
    }

    @Test
    void ensureRefreshTokenValidThrowsWhenExpired() {
        RefreshToken token = new RefreshToken(new RefreshTokenId("rt1"), new SessionId("s1"), "hash",
                LocalDateTime.now().minusDays(1), null, null);
        TestIo.input("expiresAt", token.getExpiresAt());
        TestIo.output("exception", InvalidRefreshTokenException.class.getSimpleName());
        assertThrows(InvalidRefreshTokenException.class, () -> token.ensureRefreshTokenValid(LocalDateTime.now()));
    }

}
