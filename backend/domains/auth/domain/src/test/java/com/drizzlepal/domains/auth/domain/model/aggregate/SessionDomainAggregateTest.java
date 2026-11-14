package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.exception.InvalidSessionExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SessionDomainAggregateTest implements DomainAggregate {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    private SessionDomainAggregate newSession(SessionStatusDomainValueObj status, LocalDateTime expiresAt,
            LocalDateTime revokedAt) {
        return new SessionDomainAggregate(new SessionIdDomainValueObj("session-1"), new UserIdDomainValueObj("user-1"),
                "web", "device-1", "127.0.0.1", "Mozilla/5.0", status, NOW.minusHours(1), NOW.minusMinutes(5),
                expiresAt, revokedAt);
    }

    private SessionDomainAggregate activeSession() {
        return newSession(SessionStatusDomainValueObj.ACTIVE, NOW.plusHours(1), null);
    }

    @Test
    void shouldConstructAndReturnGetters() {
        SessionDomainAggregate session = activeSession();
        TestIo.input("sessionId", "session-1");
        TestIo.output("status", session.getStatus().name());
        assertEquals("session-1", session.getId().getValue());
        assertEquals("user-1", session.getUserId().getValue());
        assertEquals("web", session.getDeviceType());
        assertEquals("device-1", session.getDeviceId());
        assertEquals("127.0.0.1", session.getClientIp());
        assertEquals("Mozilla/5.0", session.getUserAgent());
        assertEquals(SessionStatusDomainValueObj.ACTIVE, session.getStatus());
        assertEquals(NOW.minusHours(1), session.getIssuedAt());
        assertEquals(NOW.minusMinutes(5), session.getLastAccessAt());
        assertEquals(NOW.plusHours(1), session.getExpiresAt());
        assertNull(session.getRevokedAt());
    }

    @Test
    void shouldRevokeActiveSession() {
        SessionDomainAggregate session = activeSession();
        session.revoke();
        TestIo.input("action", "revoke");
        TestIo.output("status", session.getStatus().name());
        assertEquals(SessionStatusDomainValueObj.REVOKED, session.getStatus());
        assertNotNull(session.getRevokedAt());
    }

    @Test
    void shouldBeIdempotentWhenRevokeNonActiveSession() {
        SessionDomainAggregate revoked = newSession(SessionStatusDomainValueObj.REVOKED, NOW.plusHours(1),
                NOW.minusMinutes(1));
        LocalDateTime revokedAt = revoked.getRevokedAt();
        revoked.revoke();
        TestIo.input("initialStatus", "REVOKED");
        TestIo.output("statusAfterRevoke", revoked.getStatus().name());
        assertEquals(SessionStatusDomainValueObj.REVOKED, revoked.getStatus());
        assertEquals(revokedAt, revoked.getRevokedAt());
    }

    @Test
    void shouldExpireActiveSession() {
        SessionDomainAggregate session = activeSession();
        session.expire();
        TestIo.input("action", "expire");
        TestIo.output("status", session.getStatus().name());
        assertEquals(SessionStatusDomainValueObj.EXPIRED, session.getStatus());
        assertNull(session.getRevokedAt());
    }

    @Test
    void shouldBeIdempotentWhenExpireNonActiveSession() {
        SessionDomainAggregate expired = newSession(SessionStatusDomainValueObj.EXPIRED, NOW.minusHours(1), null);
        expired.expire();
        TestIo.input("initialStatus", "EXPIRED");
        TestIo.output("statusAfterExpire", expired.getStatus().name());
        assertEquals(SessionStatusDomainValueObj.EXPIRED, expired.getStatus());
    }

    @Test
    void shouldPassEnsureSessionValidForActiveUnrevokedUnexpired() {
        SessionDomainAggregate session = activeSession();
        TestIo.input("now", NOW.toString());
        session.ensureSessionValid(NOW);
        TestIo.output("valid", true);
        assertTrue(true);
    }

    @Test
    void shouldThrowEnsureSessionValidWhenNotActive() {
        SessionDomainAggregate session = newSession(SessionStatusDomainValueObj.REVOKED, NOW.plusHours(1), null);
        InvalidSessionExceptionDomainException ex = assertThrows(InvalidSessionExceptionDomainException.class,
                () -> session.ensureSessionValid(NOW));
        TestIo.input("status", "REVOKED");
        TestIo.output("message", ex.getMessage());
        assertEquals("会话已失效", ex.getMessage());
    }

    @Test
    void shouldThrowEnsureSessionValidWhenRevokedAtPresent() {
        SessionDomainAggregate session = newSession(SessionStatusDomainValueObj.ACTIVE, NOW.plusHours(1),
                NOW.minusMinutes(1));
        InvalidSessionExceptionDomainException ex = assertThrows(InvalidSessionExceptionDomainException.class,
                () -> session.ensureSessionValid(NOW));
        TestIo.input("revokedAt", "present");
        TestIo.output("message", ex.getMessage());
        assertEquals("会话已撤销", ex.getMessage());
    }

    @Test
    void shouldThrowEnsureSessionValidWhenExpired() {
        SessionDomainAggregate session = newSession(SessionStatusDomainValueObj.ACTIVE, NOW, null);
        InvalidSessionExceptionDomainException ex = assertThrows(InvalidSessionExceptionDomainException.class,
                () -> session.ensureSessionValid(NOW));
        TestIo.input("expiresAt", "now");
        TestIo.output("message", ex.getMessage());
        assertEquals("会话已过期", ex.getMessage());
    }

}
