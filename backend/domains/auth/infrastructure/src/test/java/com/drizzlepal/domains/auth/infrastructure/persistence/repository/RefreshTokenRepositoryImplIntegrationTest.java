package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.domains.auth.domain.model.aggregate.RefreshTokenDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.RefreshTokenInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SessionInfraMapper;
import com.drizzlepal.commons.test.TestIo;

class RefreshTokenRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private RefreshTokenInfraRepository refreshTokenRepository;

    @Autowired
    private SessionInfraRepository sessionRepository;

    @Autowired
    private RefreshTokenInfraMapper refreshTokenMapper;

    @Autowired
    private SessionInfraMapper sessionMapper;

    @BeforeEach
    void setUp() {
        refreshTokenMapper.delete(null);
        sessionMapper.delete(null);
    }

    private SessionDomainAggregate createSession(String sessionIdStr) {
        LocalDateTime now = LocalDateTime.now();
        SessionDomainAggregate session = new SessionDomainAggregate(new SessionIdDomainValueObj(sessionIdStr),
                new UserIdDomainValueObj("rt-test-user"), "web", "device-rt", "10.0.0.1", "Firefox",
                SessionStatusDomainValueObj.ACTIVE, now, now, now.plusDays(30), null);
        sessionRepository.save(session);
        return session;
    }

    @Test
    void saveAndFindById() {
        createSession("rt-session-1");
        RefreshTokenDomainAggregate rt = new RefreshTokenDomainAggregate(new RefreshTokenIdDomainValueObj("rt-1"),
                new SessionIdDomainValueObj("rt-session-1"), "hash-abc-123", LocalDateTime.now().plusDays(30), null,
                null, null, false);
        refreshTokenRepository.save(rt);

        RefreshTokenDomainAggregate found = refreshTokenRepository.findById(new RefreshTokenIdDomainValueObj("rt-1"))
                .orElseThrow();
        TestIo.input("refreshTokenId", "rt-1");
        TestIo.output("tokenHash", found.getTokenHash());
        TestIo.output("sessionId", found.getSessionId().getValue());
        assertEquals("hash-abc-123", found.getTokenHash());
        assertEquals("rt-session-1", found.getSessionId().getValue());
    }

    @Test
    void findActiveByTokenHash() {
        createSession("rt-session-2");
        RefreshTokenDomainAggregate rt = new RefreshTokenDomainAggregate(new RefreshTokenIdDomainValueObj("rt-2"),
                new SessionIdDomainValueObj("rt-session-2"), "hash-find-by-token-hash",
                LocalDateTime.now().plusDays(30), null, null, null, false);
        refreshTokenRepository.save(rt);

        RefreshTokenDomainAggregate found = refreshTokenRepository.findActiveByTokenHash("hash-find-by-token-hash")
                .orElseThrow();
        TestIo.input("tokenHash", "hash-find-by-token-hash");
        TestIo.output("refreshTokenId", found.getId().getValue());
        assertEquals("rt-2", found.getId().getValue());
    }

    @Test
    void findActiveByTokenHash_shouldReturnEmptyForRevoked() {
        createSession("rt-session-expired");
        RefreshTokenDomainAggregate rt = new RefreshTokenDomainAggregate(new RefreshTokenIdDomainValueObj("rt-revoked"),
                new SessionIdDomainValueObj("rt-session-expired"), "hash-revoked-token",
                LocalDateTime.now().plusDays(30), null, LocalDateTime.now(), null, false);
        refreshTokenRepository.save(rt);

        TestIo.input("tokenHash", "hash-revoked-token");
        TestIo.output("isEmpty", refreshTokenRepository.findActiveByTokenHash("hash-revoked-token").isEmpty());
        assertTrue(refreshTokenRepository.findActiveByTokenHash("hash-revoked-token").isEmpty());
    }

    @Test
    void findActiveBySessionId() {
        createSession("rt-session-3");
        RefreshTokenDomainAggregate rt = new RefreshTokenDomainAggregate(new RefreshTokenIdDomainValueObj("rt-3"),
                new SessionIdDomainValueObj("rt-session-3"), "hash-by-session", LocalDateTime.now().plusDays(30), null,
                null, null, false);
        refreshTokenRepository.save(rt);

        RefreshTokenDomainAggregate found = refreshTokenRepository
                .findActiveBySessionId(new SessionIdDomainValueObj("rt-session-3")).orElseThrow();
        TestIo.input("sessionId", "rt-session-3");
        TestIo.output("refreshTokenId", found.getId().getValue());
        assertEquals("rt-3", found.getId().getValue());
    }

    @Test
    void revokeById() {
        createSession("rt-session-revoke-by-id");
        RefreshTokenDomainAggregate rt = new RefreshTokenDomainAggregate(
                new RefreshTokenIdDomainValueObj("rt-revoke-by-id"),
                new SessionIdDomainValueObj("rt-session-revoke-by-id"), "hash-revoke-by-id",
                LocalDateTime.now().plusDays(30), null, null, null, false);
        refreshTokenRepository.save(rt);

        refreshTokenRepository.revokeById(new RefreshTokenIdDomainValueObj("rt-revoke-by-id"));

        TestIo.input("refreshTokenId", "rt-revoke-by-id");
        TestIo.output("isEmpty", refreshTokenRepository.findActiveByTokenHash("hash-revoke-by-id").isEmpty());
        assertTrue(refreshTokenRepository.findActiveByTokenHash("hash-revoke-by-id").isEmpty());
    }

    @Test
    void revokeBySessionId() {
        createSession("rt-session-bulk");
        refreshTokenRepository.save(new RefreshTokenDomainAggregate(new RefreshTokenIdDomainValueObj("rt-bulk-1"),
                new SessionIdDomainValueObj("rt-session-bulk"), "hash-bulk-1", LocalDateTime.now().plusDays(30), null,
                null, null, false));
        refreshTokenRepository.save(new RefreshTokenDomainAggregate(new RefreshTokenIdDomainValueObj("rt-bulk-2"),
                new SessionIdDomainValueObj("rt-session-bulk"), "hash-bulk-2", LocalDateTime.now().plusDays(30), null,
                null, null, false));

        refreshTokenRepository.revokeBySessionId(new SessionIdDomainValueObj("rt-session-bulk"));

        TestIo.input("sessionId", "rt-session-bulk");
        TestIo.output("bulk1Empty", refreshTokenRepository.findActiveByTokenHash("hash-bulk-1").isEmpty());
        TestIo.output("bulk2Empty", refreshTokenRepository.findActiveByTokenHash("hash-bulk-2").isEmpty());
        assertTrue(refreshTokenRepository.findActiveByTokenHash("hash-bulk-1").isEmpty());
        assertTrue(refreshTokenRepository.findActiveByTokenHash("hash-bulk-2").isEmpty());
    }

}
