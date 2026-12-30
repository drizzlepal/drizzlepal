package com.drizzlepal.domains.auth.application.model;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.exception.InvalidRefreshTokenExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.RefreshTokenDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RefreshTokenTest {

    @Test
    void constructorAndGetters() {
        RefreshTokenIdDomainValueObj id = new RefreshTokenIdDomainValueObj("rt1");
        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj("s1");
        String tokenHash = "hash123";
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(7);
        RefreshTokenIdDomainValueObj rotatedFromId = new RefreshTokenIdDomainValueObj("rt0");
        RefreshTokenDomainAggregate token = new RefreshTokenDomainAggregate(id, sessionId, tokenHash, expiresAt,
                rotatedFromId, null, null, false);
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
        RefreshTokenDomainAggregate token = new RefreshTokenDomainAggregate(new RefreshTokenIdDomainValueObj("rt1"),
                new SessionIdDomainValueObj("s1"), "hash", LocalDateTime.now().plusDays(7), null, null, null, false);
        TestIo.input("id", "rt1");
        TestIo.input("rotatedFromId", (Object) null);
        TestIo.output("rotatedFromId", token.getRotatedFromId());
        assertNull(token.getRotatedFromId());
    }

    @Test
    void ensureRefreshTokenValidPassesWhenNotRevokedAndNotExpired() {
        RefreshTokenDomainAggregate token = new RefreshTokenDomainAggregate(new RefreshTokenIdDomainValueObj("rt1"),
                new SessionIdDomainValueObj("s1"), "hash", LocalDateTime.now().plusDays(1), null, null, null, false);
        TestIo.input("expiresAt", token.getExpiresAt());
        TestIo.input("revokedAt", (Object) null);
        TestIo.output("noException", true);
        assertDoesNotThrow(() -> token.ensureRefreshTokenValid(LocalDateTime.now()));
    }

    @Test
    void ensureRefreshTokenValidThrowsWhenRevoked() {
        RefreshTokenDomainAggregate token = new RefreshTokenDomainAggregate(new RefreshTokenIdDomainValueObj("rt1"),
                new SessionIdDomainValueObj("s1"), "hash", LocalDateTime.now().plusDays(1), null, LocalDateTime.now(),
                null, false);
        TestIo.input("revokedAt", token.getRevokedAt());
        TestIo.output("exception", InvalidRefreshTokenExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidRefreshTokenExceptionDomainException.class,
                () -> token.ensureRefreshTokenValid(LocalDateTime.now()));
    }

    @Test
    void ensureRefreshTokenValidThrowsWhenExpired() {
        RefreshTokenDomainAggregate token = new RefreshTokenDomainAggregate(new RefreshTokenIdDomainValueObj("rt1"),
                new SessionIdDomainValueObj("s1"), "hash", LocalDateTime.now().minusDays(1), null, null, null, false);
        TestIo.input("expiresAt", token.getExpiresAt());
        TestIo.output("exception", InvalidRefreshTokenExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidRefreshTokenExceptionDomainException.class,
                () -> token.ensureRefreshTokenValid(LocalDateTime.now()));
    }

}
