package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SessionInfraMapper;
import com.drizzlepal.commons.test.TestIo;

class SessionRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private SessionInfraRepository sessionRepository;

    @Autowired
    private SessionInfraMapper sessionMapper;

    @BeforeEach
    void setUp() {
        sessionMapper.delete(null);
    }

    private SessionDomainAggregate createSession(String sessionIdStr, String userIdStr,
            SessionStatusDomainValueObj status, LocalDateTime expiresAt, LocalDateTime revokedAt) {
        LocalDateTime now = LocalDateTime.now();
        return new SessionDomainAggregate(new SessionIdDomainValueObj(sessionIdStr),
                new UserIdDomainValueObj(userIdStr), "web", "device-1", "127.0.0.1", "Chrome", status, now, now,
                expiresAt, revokedAt);
    }

    @Test
    void saveAndFindById() {
        SessionDomainAggregate session = createSession("session-1", "user-1", SessionStatusDomainValueObj.ACTIVE,
                LocalDateTime.now().plusDays(30), null);
        sessionRepository.save(session);

        SessionDomainAggregate found = sessionRepository.findById(new SessionIdDomainValueObj("session-1"))
                .orElseThrow();
        TestIo.input("sessionId", "session-1");
        TestIo.output("userId", found.getUserId().getValue());
        TestIo.output("status", found.getStatus());
        assertEquals("user-1", found.getUserId().getValue());
        assertEquals(SessionStatusDomainValueObj.ACTIVE, found.getStatus());
    }

    @Test
    void findActiveById_shouldReturnActiveSession() {
        SessionDomainAggregate session = createSession("session-active-1", "user-2", SessionStatusDomainValueObj.ACTIVE,
                LocalDateTime.now().plusDays(30), null);
        sessionRepository.save(session);

        SessionDomainAggregate found = sessionRepository.findActiveById(new SessionIdDomainValueObj("session-active-1"))
                .orElseThrow();
        TestIo.input("sessionId", "session-active-1");
        TestIo.output("userId", found.getUserId().getValue());
        assertEquals("user-2", found.getUserId().getValue());
    }

    @Test
    void findActiveById_shouldReturnEmptyForRevokedSession() {
        SessionDomainAggregate session = createSession("session-revoked", "user-3", SessionStatusDomainValueObj.REVOKED,
                LocalDateTime.now().plusDays(30), LocalDateTime.now());
        sessionRepository.save(session);

        TestIo.input("sessionId", "session-revoked");
        TestIo.output("isEmpty",
                sessionRepository.findActiveById(new SessionIdDomainValueObj("session-revoked")).isEmpty());
        assertTrue(sessionRepository.findActiveById(new SessionIdDomainValueObj("session-revoked")).isEmpty());
    }

    @Test
    void findActiveByUserId() {
        String userId = "user-active-sessions";
        sessionRepository.save(createSession("s1", userId, SessionStatusDomainValueObj.ACTIVE,
                LocalDateTime.now().plusDays(30), null));
        sessionRepository.save(createSession("s2", userId, SessionStatusDomainValueObj.ACTIVE,
                LocalDateTime.now().plusDays(30), null));
        sessionRepository.save(createSession("s3", userId, SessionStatusDomainValueObj.REVOKED,
                LocalDateTime.now().plusDays(30), LocalDateTime.now()));

        var sessions = sessionRepository.findActiveByUserId(new UserIdDomainValueObj(userId));
        TestIo.input("userId", userId);
        TestIo.output("sessionCount", sessions.size());
        assertEquals(2, sessions.size());
    }

    @Test
    void revokeById() {
        SessionDomainAggregate session = createSession("session-to-revoke", "user-4",
                SessionStatusDomainValueObj.ACTIVE, LocalDateTime.now().plusDays(30), null);
        sessionRepository.save(session);

        sessionRepository.revokeById(new SessionIdDomainValueObj("session-to-revoke"));

        TestIo.input("sessionId", "session-to-revoke");
        TestIo.output("isEmpty",
                sessionRepository.findActiveById(new SessionIdDomainValueObj("session-to-revoke")).isEmpty());
        assertTrue(sessionRepository.findActiveById(new SessionIdDomainValueObj("session-to-revoke")).isEmpty());
    }

    @Test
    void revokeByUserId() {
        String userId = "user-bulk-revoke";
        sessionRepository.save(createSession("s-bulk-1", userId, SessionStatusDomainValueObj.ACTIVE,
                LocalDateTime.now().plusDays(30), null));
        sessionRepository.save(createSession("s-bulk-2", userId, SessionStatusDomainValueObj.ACTIVE,
                LocalDateTime.now().plusDays(30), null));

        sessionRepository.revokeByUserId(new UserIdDomainValueObj(userId));

        TestIo.input("userId", userId);
        TestIo.output("isEmpty", sessionRepository.findActiveByUserId(new UserIdDomainValueObj(userId)).isEmpty());
        assertTrue(sessionRepository.findActiveByUserId(new UserIdDomainValueObj(userId)).isEmpty());
    }

}
