package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.domains.auth.domain.model.aggregate.Session;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SessionMapper;
import com.drizzlepal.commons.test.TestIo;

class SessionRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private SessionRepositoryImpl sessionRepository;

    @Autowired
    private SessionMapper sessionMapper;

    @BeforeEach
    void setUp() {
        sessionMapper.delete(null);
    }

    private Session createSession(String sessionIdStr, String userIdStr, SessionStatus status, LocalDateTime expiresAt,
            LocalDateTime revokedAt) {
        LocalDateTime now = LocalDateTime.now();
        return new Session(new SessionId(sessionIdStr), new UserId(userIdStr), "web", "device-1", "127.0.0.1", "Chrome",
                status, now, now, expiresAt, revokedAt);
    }

    @Test
    void saveAndFindById() {
        Session session = createSession("session-1", "user-1", SessionStatus.ACTIVE, LocalDateTime.now().plusDays(30),
                null);
        sessionRepository.save(session);

        Session found = sessionRepository.findById(new SessionId("session-1")).orElseThrow();
        TestIo.input("sessionId", "session-1");
        TestIo.output("userId", found.getUserId().getValue());
        TestIo.output("status", found.getStatus());
        assertEquals("user-1", found.getUserId().getValue());
        assertEquals(SessionStatus.ACTIVE, found.getStatus());
    }

    @Test
    void findActiveById_shouldReturnActiveSession() {
        Session session = createSession("session-active-1", "user-2", SessionStatus.ACTIVE,
                LocalDateTime.now().plusDays(30), null);
        sessionRepository.save(session);

        Session found = sessionRepository.findActiveById(new SessionId("session-active-1")).orElseThrow();
        TestIo.input("sessionId", "session-active-1");
        TestIo.output("userId", found.getUserId().getValue());
        assertEquals("user-2", found.getUserId().getValue());
    }

    @Test
    void findActiveById_shouldReturnEmptyForRevokedSession() {
        Session session = createSession("session-revoked", "user-3", SessionStatus.REVOKED,
                LocalDateTime.now().plusDays(30), LocalDateTime.now());
        sessionRepository.save(session);

        TestIo.input("sessionId", "session-revoked");
        TestIo.output("isEmpty", sessionRepository.findActiveById(new SessionId("session-revoked")).isEmpty());
        assertTrue(sessionRepository.findActiveById(new SessionId("session-revoked")).isEmpty());
    }

    @Test
    void findActiveByUserId() {
        String userId = "user-active-sessions";
        sessionRepository
                .save(createSession("s1", userId, SessionStatus.ACTIVE, LocalDateTime.now().plusDays(30), null));
        sessionRepository
                .save(createSession("s2", userId, SessionStatus.ACTIVE, LocalDateTime.now().plusDays(30), null));
        sessionRepository.save(createSession("s3", userId, SessionStatus.REVOKED, LocalDateTime.now().plusDays(30),
                LocalDateTime.now()));

        var sessions = sessionRepository.findActiveByUserId(new UserId(userId));
        TestIo.input("userId", userId);
        TestIo.output("sessionCount", sessions.size());
        assertEquals(2, sessions.size());
    }

    @Test
    void revokeById() {
        Session session = createSession("session-to-revoke", "user-4", SessionStatus.ACTIVE,
                LocalDateTime.now().plusDays(30), null);
        sessionRepository.save(session);

        sessionRepository.revokeById(new SessionId("session-to-revoke"));

        TestIo.input("sessionId", "session-to-revoke");
        TestIo.output("isEmpty", sessionRepository.findActiveById(new SessionId("session-to-revoke")).isEmpty());
        assertTrue(sessionRepository.findActiveById(new SessionId("session-to-revoke")).isEmpty());
    }

    @Test
    void revokeByUserId() {
        String userId = "user-bulk-revoke";
        sessionRepository
                .save(createSession("s-bulk-1", userId, SessionStatus.ACTIVE, LocalDateTime.now().plusDays(30), null));
        sessionRepository
                .save(createSession("s-bulk-2", userId, SessionStatus.ACTIVE, LocalDateTime.now().plusDays(30), null));

        sessionRepository.revokeByUserId(new UserId(userId));

        TestIo.input("userId", userId);
        TestIo.output("isEmpty", sessionRepository.findActiveByUserId(new UserId(userId)).isEmpty());
        assertTrue(sessionRepository.findActiveByUserId(new UserId(userId)).isEmpty());
    }

}
