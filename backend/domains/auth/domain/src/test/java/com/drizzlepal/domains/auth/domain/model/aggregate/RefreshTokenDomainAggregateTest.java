package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.exception.InvalidRefreshTokenExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class RefreshTokenDomainAggregateTest implements DomainAggregate {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    private RefreshTokenDomainAggregate newToken(LocalDateTime expiresAt, LocalDateTime revokedAt) {
        return new RefreshTokenDomainAggregate(new RefreshTokenIdDomainValueObj("rt-1"),
                new SessionIdDomainValueObj("session-1"), "hash-abc", expiresAt,
                new RefreshTokenIdDomainValueObj("rt-0"), revokedAt, null, false);
    }

    @Test
    void shouldConstructAndReturnGetters() {
        RefreshTokenDomainAggregate token = newToken(NOW.plusDays(1), null);
        TestIo.input("tokenHash", "hash-abc");
        TestIo.output("sessionId", token.getSessionId().getValue());
        assertEquals("rt-1", token.getId().getValue());
        assertEquals("session-1", token.getSessionId().getValue());
        assertEquals("hash-abc", token.getTokenHash());
        assertEquals(NOW.plusDays(1), token.getExpiresAt());
        assertEquals("rt-0", token.getRotatedFromId().getValue());
        assertNull(token.getRevokedAt());
    }

    @Test
    void shouldPassEnsureRefreshTokenValid() {
        RefreshTokenDomainAggregate token = newToken(NOW.plusDays(1), null);
        TestIo.input("now", NOW.toString());
        token.ensureRefreshTokenValid(NOW);
        TestIo.output("valid", true);
        assertTrue(true);
    }

    @Test
    void shouldThrowEnsureRefreshTokenValidWhenRevoked() {
        RefreshTokenDomainAggregate token = newToken(NOW.plusDays(1), NOW.minusMinutes(1));
        InvalidRefreshTokenExceptionDomainException ex = assertThrows(
                InvalidRefreshTokenExceptionDomainException.class, () -> token.ensureRefreshTokenValid(NOW));
        TestIo.input("revokedAt", "present");
        TestIo.output("message", ex.getMessage());
        assertEquals("刷新令牌已撤销", ex.getMessage());
    }

    @Test
    void shouldThrowEnsureRefreshTokenValidWhenExpired() {
        RefreshTokenDomainAggregate token = newToken(NOW, null);
        InvalidRefreshTokenExceptionDomainException ex = assertThrows(
                InvalidRefreshTokenExceptionDomainException.class, () -> token.ensureRefreshTokenValid(NOW));
        TestIo.input("expiresAt", "now");
        TestIo.output("message", ex.getMessage());
        assertEquals("刷新令牌已过期", ex.getMessage());
    }

}
