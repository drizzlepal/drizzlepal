package com.drizzlepal.domains.auth.application.model;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.exception.InvalidSessionExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SessionTestDomainAggregate {

    private final SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj("s1");
    private final UserIdDomainValueObj userId = new UserIdDomainValueObj("u1");

    @Test
    void constructorAndGetters() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusDays(30);
        SessionDomainAggregate session = new SessionDomainAggregate(sessionId, userId, "mobile", "d1", "127.0.0.1",
                "Mozilla", SessionStatusDomainValueObj.ACTIVE, now, now, expiresAt, null);
        TestIo.input("deviceType", "mobile");
        TestIo.input("clientIp", "127.0.0.1");
        TestIo.output("id", session.getId().getValue());
        TestIo.output("userId", session.getUserId().getValue());
        TestIo.output("deviceType", session.getDeviceType());
        TestIo.output("deviceId", session.getDeviceId());
        TestIo.output("clientIp", session.getClientIp());
        TestIo.output("userAgent", session.getUserAgent());
        TestIo.output("status", session.getStatus());
        TestIo.output("expiresAt", session.getExpiresAt());
        TestIo.output("revokedAt", session.getRevokedAt());
        assertEquals(sessionId, session.getId());
        assertEquals(userId, session.getUserId());
        assertEquals("mobile", session.getDeviceType());
        assertEquals("d1", session.getDeviceId());
        assertEquals("127.0.0.1", session.getClientIp());
        assertEquals("Mozilla", session.getUserAgent());
        assertEquals(SessionStatusDomainValueObj.ACTIVE, session.getStatus());
        assertEquals(now, session.getIssuedAt());
        assertEquals(now, session.getLastAccessAt());
        assertEquals(expiresAt, session.getExpiresAt());
        assertNull(session.getRevokedAt());
    }

    @Test
    void ensureSessionValidPassesWhenActiveNotRevokedAndNotExpired() {
        SessionDomainAggregate session = new SessionDomainAggregate(sessionId, userId, "mobile", "d1", "ip", "ua",
                SessionStatusDomainValueObj.ACTIVE, LocalDateTime.now().minusDays(1), LocalDateTime.now(),
                LocalDateTime.now().plusDays(1), null);
        TestIo.input("status", session.getStatus());
        TestIo.input("revokedAt", (Object) null);
        TestIo.output("noException", true);
        assertDoesNotThrow(() -> session.ensureSessionValid(LocalDateTime.now()));
    }

    @Test
    void ensureSessionValidThrowsWhenStatusNotActive() {
        SessionDomainAggregate session = new SessionDomainAggregate(sessionId, userId, "mobile", "d1", "ip", "ua",
                SessionStatusDomainValueObj.REVOKED, LocalDateTime.now().minusDays(1), LocalDateTime.now(),
                LocalDateTime.now().plusDays(1), null);
        TestIo.input("status", session.getStatus());
        TestIo.output("exception", InvalidSessionExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidSessionExceptionDomainException.class,
                () -> session.ensureSessionValid(LocalDateTime.now()));
    }

    @Test
    void ensureSessionValidThrowsWhenRevokedNotNull() {
        SessionDomainAggregate session = new SessionDomainAggregate(sessionId, userId, "mobile", "d1", "ip", "ua",
                SessionStatusDomainValueObj.ACTIVE, LocalDateTime.now().minusDays(1), LocalDateTime.now(),
                LocalDateTime.now().plusDays(1), LocalDateTime.now());
        TestIo.input("status", session.getStatus());
        TestIo.input("revokedAt", session.getRevokedAt());
        TestIo.output("exception", InvalidSessionExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidSessionExceptionDomainException.class,
                () -> session.ensureSessionValid(LocalDateTime.now()));
    }

    @Test
    void ensureSessionValidThrowsWhenExpired() {
        SessionDomainAggregate session = new SessionDomainAggregate(sessionId, userId, "mobile", "d1", "ip", "ua",
                SessionStatusDomainValueObj.ACTIVE, LocalDateTime.now().minusDays(2), LocalDateTime.now(),
                LocalDateTime.now().minusDays(1), null);
        TestIo.input("status", session.getStatus());
        TestIo.input("expiresAt", session.getExpiresAt());
        TestIo.output("exception", InvalidSessionExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidSessionExceptionDomainException.class,
                () -> session.ensureSessionValid(LocalDateTime.now()));
    }

    @Test
    void revokeTransitionsActiveToRevoked() {
        SessionDomainAggregate session = new SessionDomainAggregate(sessionId, userId, "mobile", "d1", "ip", "ua",
                SessionStatusDomainValueObj.ACTIVE, LocalDateTime.now().minusDays(1), LocalDateTime.now(),
                LocalDateTime.now().plusDays(1), null);
        TestIo.input("fromStatus", SessionStatusDomainValueObj.ACTIVE);
        session.revoke();
        TestIo.output("status", session.getStatus());
        TestIo.output("revokedAt", session.getRevokedAt());
        assertEquals(SessionStatusDomainValueObj.REVOKED, session.getStatus());
        assertNotNull(session.getRevokedAt());
    }

    @Test
    void revokeIsIdempotentOnTerminalStates() {
        SessionDomainAggregate revoked = new SessionDomainAggregate(sessionId, userId, "mobile", "d1", "ip", "ua",
                SessionStatusDomainValueObj.REVOKED, LocalDateTime.now().minusDays(1), LocalDateTime.now(),
                LocalDateTime.now().plusDays(1), LocalDateTime.now());
        TestIo.input("fromStatus", SessionStatusDomainValueObj.REVOKED);
        revoked.revoke();
        TestIo.output("status", revoked.getStatus());
        assertEquals(SessionStatusDomainValueObj.REVOKED, revoked.getStatus());

        SessionDomainAggregate expired = new SessionDomainAggregate(sessionId, userId, "mobile", "d1", "ip", "ua",
                SessionStatusDomainValueObj.EXPIRED, LocalDateTime.now().minusDays(1), LocalDateTime.now(),
                LocalDateTime.now().plusDays(1), null);
        expired.revoke();
        TestIo.output("expiredStatus", expired.getStatus());
        assertEquals(SessionStatusDomainValueObj.EXPIRED, expired.getStatus());
    }

    @Test
    void expireTransitionsActiveToExpired() {
        SessionDomainAggregate session = new SessionDomainAggregate(sessionId, userId, "mobile", "d1", "ip", "ua",
                SessionStatusDomainValueObj.ACTIVE, LocalDateTime.now().minusDays(1), LocalDateTime.now(),
                LocalDateTime.now().plusDays(1), null);
        TestIo.input("fromStatus", SessionStatusDomainValueObj.ACTIVE);
        session.expire();
        TestIo.output("status", session.getStatus());
        assertEquals(SessionStatusDomainValueObj.EXPIRED, session.getStatus());

        session.expire();
        TestIo.output("expireIdempotent", session.getStatus());
        assertEquals(SessionStatusDomainValueObj.EXPIRED, session.getStatus());
    }

}
