package com.drizzlepal.domains.auth.application.model;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.exception.InvalidSessionException;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;

import org.junit.jupiter.api.Test;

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
        assertDoesNotThrow(() -> session.ensureSessionValid(LocalDateTime.now()));
    }

    @Test
    void ensureSessionValidThrowsWhenStatusNotActive() {
        Session session = new Session(sessionId, userId, "mobile", "d1", "ip", "ua", SessionStatus.REVOKED,
                LocalDateTime.now().minusDays(1), LocalDateTime.now(), LocalDateTime.now().plusDays(1), null);
        assertThrows(InvalidSessionException.class, () -> session.ensureSessionValid(LocalDateTime.now()));
    }

    @Test
    void ensureSessionValidThrowsWhenRevokedNotNull() {
        Session session = new Session(sessionId, userId, "mobile", "d1", "ip", "ua", SessionStatus.ACTIVE,
                LocalDateTime.now().minusDays(1), LocalDateTime.now(), LocalDateTime.now().plusDays(1),
                LocalDateTime.now());
        assertThrows(InvalidSessionException.class, () -> session.ensureSessionValid(LocalDateTime.now()));
    }

    @Test
    void ensureSessionValidThrowsWhenExpired() {
        Session session = new Session(sessionId, userId, "mobile", "d1", "ip", "ua", SessionStatus.ACTIVE,
                LocalDateTime.now().minusDays(2), LocalDateTime.now(), LocalDateTime.now().minusDays(1), null);
        assertThrows(InvalidSessionException.class, () -> session.ensureSessionValid(LocalDateTime.now()));
    }

}
