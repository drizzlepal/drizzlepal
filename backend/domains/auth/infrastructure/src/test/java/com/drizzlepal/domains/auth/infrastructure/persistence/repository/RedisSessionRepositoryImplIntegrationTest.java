package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.ComponentScan;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.drizzlepal.domains.auth.domain.model.aggregate.Session;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.tag.api.service.TagApiService;
import com.drizzlepal.commons.test.TestIo;

@SpringBootTest(classes = RedisSessionRepositoryImplIntegrationTest.TestConfig.class,
        properties = { "drizzlepal.auth.tokenStore.provider=REDIS" })
@Testcontainers(disabledWithoutDocker = true)
class RedisSessionRepositoryImplIntegrationTest {

    @MockBean
    private TagApiService tagApiService;

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @ComponentScan(basePackages = "com.drizzlepal.domains.auth.infrastructure", excludeFilters = {
            @ComponentScan.Filter(type = org.springframework.context.annotation.FilterType.REGEX,
                    pattern = "com\\.drizzlepal\\.domains\\.auth\\.infrastructure\\.controller\\..*"),
            @ComponentScan.Filter(type = org.springframework.context.annotation.FilterType.REGEX,
                    pattern = "com\\.drizzlepal\\.domains\\.auth\\.infrastructure\\.config\\.SpringDocLogPrintTest.*"),
            @ComponentScan.Filter(type = org.springframework.context.annotation.FilterType.ASSIGNABLE_TYPE,
                    classes = com.drizzlepal.domains.auth.infrastructure.port.AuthTagQueryPortImpl.class) })
    static class TestConfig {}

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15").withDatabaseName("test")
            .withUsername("test").withPassword("test");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7").withExposedPorts(6379);

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        registry.add("liquibase.enabled", () -> "true");
        registry.add("spring.liquibase.change-log", () -> "classpath:/db/changelog/auth/db.changelog-master.xml");
    }

    @Autowired
    private RedisSessionRepositoryImpl repository;

    private UserId userId;
    private SessionId sessionId;
    private Session session;

    @BeforeEach
    void setUp() {
        userId = new UserId("test-user-" + System.nanoTime());
        sessionId = new SessionId("test-session-" + System.nanoTime());
        LocalDateTime now = LocalDateTime.now();
        session = new Session(sessionId, userId, "WEB", null, "127.0.0.1", "test-agent", SessionStatus.ACTIVE, now, now,
                now.plusDays(30), null);
    }

    @Test
    void saveAndFindById_shouldReturnSavedSession() {
        repository.save(session);

        Optional<Session> found = repository.findById(sessionId);

        TestIo.input("sessionId", sessionId.getValue());
        TestIo.output("isPresent", found.isPresent());
        TestIo.output("userId", found.map(s -> s.getUserId().getValue()).orElse(null));
        TestIo.output("status", found.map(Session::getStatus).orElse(null));
        TestIo.output("deviceType", found.map(Session::getDeviceType).orElse(null));
        TestIo.output("clientIp", found.map(Session::getClientIp).orElse(null));
        assertTrue(found.isPresent());
        assertEquals(sessionId.getValue(), found.get().getId().getValue());
        assertEquals(userId.getValue(), found.get().getUserId().getValue());
        assertEquals(SessionStatus.ACTIVE, found.get().getStatus());
        assertEquals("WEB", found.get().getDeviceType());
        assertEquals("127.0.0.1", found.get().getClientIp());
    }

    @Test
    void findById_shouldReturnEmptyWhenNotFound() {
        Optional<Session> found = repository.findById(new SessionId("non-existent-id"));

        TestIo.input("sessionId", "non-existent-id");
        TestIo.output("isEmpty", found.isEmpty());
        assertTrue(found.isEmpty());
    }

    @Test
    void findActiveById_shouldReturnActiveSession() {
        repository.save(session);

        Optional<Session> active = repository.findActiveById(sessionId);

        TestIo.input("sessionId", sessionId.getValue());
        TestIo.output("isPresent", active.isPresent());
        TestIo.output("sessionId", active.map(s -> s.getId().getValue()).orElse(null));
        assertTrue(active.isPresent());
        assertEquals(sessionId.getValue(), active.get().getId().getValue());
    }

    @Test
    void findActiveById_shouldReturnEmptyForRevokedSession() {
        repository.save(session);
        repository.revokeById(sessionId);

        Optional<Session> active = repository.findActiveById(sessionId);

        TestIo.input("sessionId", sessionId.getValue());
        TestIo.output("isEmpty", active.isEmpty());
        assertTrue(active.isEmpty());
    }

    @Test
    void findActiveById_shouldReturnEmptyForExpiredSession() {
        LocalDateTime past = LocalDateTime.now().minusDays(1);
        Session expired = new Session(sessionId, userId, "WEB", null, "127.0.0.1", "test-agent", SessionStatus.ACTIVE,
                past, past, past, null);
        repository.save(expired);

        Optional<Session> active = repository.findActiveById(sessionId);

        TestIo.input("sessionId", sessionId.getValue());
        TestIo.output("isEmpty", active.isEmpty());
        assertTrue(active.isEmpty());
    }

    @Test
    void revokeById_shouldMarkSessionRevoked() {
        repository.save(session);
        repository.revokeById(sessionId);

        Optional<Session> found = repository.findById(sessionId);

        TestIo.input("sessionId", sessionId.getValue());
        TestIo.output("revokedAt", found.map(Session::getRevokedAt).orElse(null));
        assertTrue(found.isPresent());
        assertNotNull(found.get().getRevokedAt());
    }

    @Test
    void findActiveByUserId_shouldReturnUserSessions() {
        repository.save(session);
        SessionId sessionId2 = new SessionId("test-session-" + System.nanoTime());
        Session session2 = new Session(sessionId2, userId, "MOBILE", null, "10.0.0.1", "mobile-agent",
                SessionStatus.ACTIVE, LocalDateTime.now(), LocalDateTime.now(), LocalDateTime.now().plusDays(30), null);
        repository.save(session2);

        List<Session> sessions = repository.findActiveByUserId(userId);

        TestIo.input("userId", userId.getValue());
        TestIo.output("sessionCount", sessions.size());
        assertEquals(2, sessions.size());
    }

    @Test
    void findActiveByUserId_shouldExcludeRevokedSessions() {
        repository.save(session);
        repository.revokeById(sessionId);

        List<Session> sessions = repository.findActiveByUserId(userId);

        TestIo.input("userId", userId.getValue());
        TestIo.output("isEmpty", sessions.isEmpty());
        assertTrue(sessions.isEmpty());
    }

    @Test
    void revokeByUserId_shouldRevokeAllUserSessions() {
        repository.save(session);
        SessionId sessionId2 = new SessionId("test-session-" + System.nanoTime());
        Session session2 = new Session(sessionId2, userId, "MOBILE", null, "10.0.0.1", "mobile-agent",
                SessionStatus.ACTIVE, LocalDateTime.now(), LocalDateTime.now(), LocalDateTime.now().plusDays(30), null);
        repository.save(session2);

        repository.revokeByUserId(userId);

        TestIo.input("userId", userId.getValue());
        TestIo.output("isEmpty", repository.findActiveByUserId(userId).isEmpty());
        assertTrue(repository.findActiveByUserId(userId).isEmpty());
    }

    @Test
    void save_shouldUpdateExistingSession() {
        repository.save(session);
        Session updated = new Session(sessionId, userId, "UPDATED_DEVICE", null, "192.168.1.1", "updated-agent",
                SessionStatus.ACTIVE, session.getIssuedAt(), LocalDateTime.now(), LocalDateTime.now().plusDays(30),
                null);
        repository.save(updated);

        Optional<Session> found = repository.findById(sessionId);

        TestIo.input("sessionId", sessionId.getValue());
        TestIo.output("deviceType", found.map(Session::getDeviceType).orElse(null));
        TestIo.output("clientIp", found.map(Session::getClientIp).orElse(null));
        assertTrue(found.isPresent());
        assertEquals("UPDATED_DEVICE", found.get().getDeviceType());
        assertEquals("192.168.1.1", found.get().getClientIp());
    }

}
