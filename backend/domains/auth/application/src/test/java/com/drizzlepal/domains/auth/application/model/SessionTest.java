package com.drizzlepal.domains.auth.application.model;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.exception.InvalidSessionException;
import com.drizzlepal.domains.auth.domain.model.aggregate.Session;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SessionTest {

    private final SessionId sessionId = new SessionId("s1");
    private final UserId userId = new UserId("u1");

    @Test
    void constructorAndGetters() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusDays(30);
        Session session = new Session(sessionId, userId, "mobile", "d1", "127.0.0.1", "Mozilla", SessionStatus.ACTIVE,
                now, now, expiresAt, null);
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
        assertEquals(SessionStatus.ACTIVE, session.getStatus());
        assertEquals(now, session.getIssuedAt());
        assertEquals(now, session.getLastAccessAt());
        assertEquals(expiresAt, session.getExpiresAt());
        assertNull(session.getRevokedAt());
    }

    @Test
    void ensureSessionValidPassesWhenActiveNotRevokedAndNotExpired() {
        Session session = new Session(sessionId, userId, "mobile", "d1", "ip", "ua", SessionStatus.ACTIVE,
                LocalDateTime.now().minusDays(1), LocalDateTime.now(), LocalDateTime.now().plusDays(1), null);
        TestIo.input("status", session.getStatus());
        TestIo.input("revokedAt", (Object) null);
        TestIo.output("noException", true);
        assertDoesNotThrow(() -> session.ensureSessionValid(LocalDateTime.now()));
    }

    @Test
    void ensureSessionValidThrowsWhenStatusNotActive() {
        Session session = new Session(sessionId, userId, "mobile", "d1", "ip", "ua", SessionStatus.REVOKED,
                LocalDateTime.now().minusDays(1), LocalDateTime.now(), LocalDateTime.now().plusDays(1), null);
        TestIo.input("status", session.getStatus());
        TestIo.output("exception", InvalidSessionException.class.getSimpleName());
        assertThrows(InvalidSessionException.class, () -> session.ensureSessionValid(LocalDateTime.now()));
    }

    @Test
    void ensureSessionValidThrowsWhenRevokedNotNull() {
        Session session = new Session(sessionId, userId, "mobile", "d1", "ip", "ua", SessionStatus.ACTIVE,
                LocalDateTime.now().minusDays(1), LocalDateTime.now(), LocalDateTime.now().plusDays(1),
                LocalDateTime.now());
        TestIo.input("status", session.getStatus());
        TestIo.input("revokedAt", session.getRevokedAt());
        TestIo.output("exception", InvalidSessionException.class.getSimpleName());
        assertThrows(InvalidSessionException.class, () -> session.ensureSessionValid(LocalDateTime.now()));
    }

    @Test
    void ensureSessionValidThrowsWhenExpired() {
        Session session = new Session(sessionId, userId, "mobile", "d1", "ip", "ua", SessionStatus.ACTIVE,
                LocalDateTime.now().minusDays(2), LocalDateTime.now(), LocalDateTime.now().minusDays(1), null);
        TestIo.input("status", session.getStatus());
        TestIo.input("expiresAt", session.getExpiresAt());
        TestIo.output("exception", InvalidSessionException.class.getSimpleName());
        assertThrows(InvalidSessionException.class, () -> session.ensureSessionValid(LocalDateTime.now()));
    }

    @Test
    void revokeTransitionsActiveToRevoked() {
        Session session = new Session(sessionId, userId, "mobile", "d1", "ip", "ua", SessionStatus.ACTIVE,
                LocalDateTime.now().minusDays(1), LocalDateTime.now(), LocalDateTime.now().plusDays(1), null);
        TestIo.input("fromStatus", SessionStatus.ACTIVE);
        session.revoke();
        TestIo.output("status", session.getStatus());
        TestIo.output("revokedAt", session.getRevokedAt());
        assertEquals(SessionStatus.REVOKED, session.getStatus());
        assertNotNull(session.getRevokedAt());
    }

    @Test
    void revokeIsIdempotentOnTerminalStates() {
        Session revoked = new Session(sessionId, userId, "mobile", "d1", "ip", "ua", SessionStatus.REVOKED,
                LocalDateTime.now().minusDays(1), LocalDateTime.now(), LocalDateTime.now().plusDays(1),
                LocalDateTime.now());
        TestIo.input("fromStatus", SessionStatus.REVOKED);
        revoked.revoke();
        TestIo.output("status", revoked.getStatus());
        assertEquals(SessionStatus.REVOKED, revoked.getStatus());

        Session expired = new Session(sessionId, userId, "mobile", "d1", "ip", "ua", SessionStatus.EXPIRED,
                LocalDateTime.now().minusDays(1), LocalDateTime.now(), LocalDateTime.now().plusDays(1), null);
        expired.revoke();
        TestIo.output("expiredStatus", expired.getStatus());
        assertEquals(SessionStatus.EXPIRED, expired.getStatus());
    }

    @Test
    void expireTransitionsActiveToExpired() {
        Session session = new Session(sessionId, userId, "mobile", "d1", "ip", "ua", SessionStatus.ACTIVE,
                LocalDateTime.now().minusDays(1), LocalDateTime.now(), LocalDateTime.now().plusDays(1), null);
        TestIo.input("fromStatus", SessionStatus.ACTIVE);
        session.expire();
        TestIo.output("status", session.getStatus());
        assertEquals(SessionStatus.EXPIRED, session.getStatus());

        session.expire();
        TestIo.output("expireIdempotent", session.getStatus());
        assertEquals(SessionStatus.EXPIRED, session.getStatus());
    }

}
