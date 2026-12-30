package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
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

import com.drizzlepal.domains.auth.domain.model.aggregate.RefreshTokenDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.tag.api.TagRpcApi;
import com.drizzlepal.commons.test.TestIo;

@SpringBootTest(classes = RedisRefreshTokenRepositoryImplIntegrationDomainRepositoryTest.TestConfig.class,
        properties = { "drizzlepal.auth.tokenStore.provider=REDIS" })
@Testcontainers(disabledWithoutDocker = true)
class RedisRefreshTokenRepositoryImplIntegrationDomainRepositoryTest {

    @MockBean
    private TagRpcApi tagApiService;

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @ComponentScan(basePackages = "com.drizzlepal.domains.auth.infrastructure", excludeFilters = {
            @ComponentScan.Filter(type = org.springframework.context.annotation.FilterType.REGEX,
                    pattern = "com\\.drizzlepal\\.domains\\.auth\\.infrastructure\\.controller\\..*"),
            @ComponentScan.Filter(type = org.springframework.context.annotation.FilterType.REGEX,
                    pattern = "com\\.drizzlepal\\.domains\\.auth\\.infrastructure\\.config\\.SpringDocLogPrintTest.*"),
            @ComponentScan.Filter(type = org.springframework.context.annotation.FilterType.ASSIGNABLE_TYPE,
                    classes = com.drizzlepal.domains.auth.infrastructure.port.AuthTagQueryInfraPort.class) })
    static class TestConfig { }

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15").withDatabaseName("test")
            .withUsername("test").withPassword("test")
            .withInitScript("db/test-init/create-auth-schema.sql").withUrlParam("currentSchema", "auth");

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
        registry.add("spring.liquibase.default-schema", () -> "auth");
    }

    @Autowired
    private RedisRefreshTokenInfraRepository repository;

    private RefreshTokenIdDomainValueObj refreshTokenId;
    private SessionIdDomainValueObj sessionId;
    private String tokenHash;
    private RefreshTokenDomainAggregate refreshToken;

    @BeforeEach
    void setUp() {
        long now = System.nanoTime();
        refreshTokenId = new RefreshTokenIdDomainValueObj("rt-" + now);
        sessionId = new SessionIdDomainValueObj("session-" + now);
        tokenHash = "hash-" + now;
        refreshToken = new RefreshTokenDomainAggregate(refreshTokenId, sessionId, tokenHash,
                LocalDateTime.now().plusDays(30), null, null, null, false);
    }

    @Test
    void saveAndFindById_shouldReturnSavedToken() {
        repository.save(refreshToken);

        Optional<RefreshTokenDomainAggregate> found = repository.findById(refreshTokenId);

        TestIo.input("refreshTokenId", refreshTokenId.getValue());
        TestIo.output("isPresent", found.isPresent());
        TestIo.output("tokenHash", found.map(RefreshTokenDomainAggregate::getTokenHash).orElseGet(() -> null));
        TestIo.output("sessionId", found.map(t -> t.getSessionId().getValue()).orElseGet(() -> null));
        assertTrue(found.isPresent());
        assertEquals(refreshTokenId.getValue(), found.get().getId().getValue());
        assertEquals(sessionId.getValue(), found.get().getSessionId().getValue());
        assertEquals(tokenHash, found.get().getTokenHash());
    }

    @Test
    void findById_shouldReturnEmptyWhenNotFound() {
        Optional<RefreshTokenDomainAggregate> found = repository
                .findById(new RefreshTokenIdDomainValueObj("non-existent"));

        TestIo.input("refreshTokenId", "non-existent");
        TestIo.output("isEmpty", found.isEmpty());
        assertTrue(found.isEmpty());
    }

    @Test
    void findActiveByTokenHash_shouldReturnToken() {
        repository.save(refreshToken);

        Optional<RefreshTokenDomainAggregate> found = repository.findActiveByTokenHash(tokenHash);

        TestIo.input("tokenHash", tokenHash);
        TestIo.output("isPresent", found.isPresent());
        TestIo.output("refreshTokenId", found.map(t -> t.getId().getValue()).orElseGet(() -> null));
        assertTrue(found.isPresent());
        assertEquals(refreshTokenId.getValue(), found.get().getId().getValue());
    }

    @Test
    void findActiveByTokenHash_shouldReturnEmptyForUnknownHash() {
        Optional<RefreshTokenDomainAggregate> found = repository.findActiveByTokenHash("unknown-hash");

        TestIo.input("tokenHash", "unknown-hash");
        TestIo.output("isEmpty", found.isEmpty());
        assertTrue(found.isEmpty());
    }

    @Test
    void revokeById_shouldMarkTokenRevoked() {
        repository.save(refreshToken);
        repository.revokeById(refreshTokenId);

        Optional<RefreshTokenDomainAggregate> found = repository.findById(refreshTokenId);

        TestIo.input("refreshTokenId", refreshTokenId.getValue());
        TestIo.output("revokedAt", found.map(RefreshTokenDomainAggregate::getRevokedAt).orElseGet(() -> null));
        assertTrue(found.isPresent());
        assertNotNull(found.get().getRevokedAt());
    }

    @Test
    void findActiveByTokenHash_shouldReturnEmptyAfterRevoke() {
        repository.save(refreshToken);
        repository.revokeById(refreshTokenId);

        Optional<RefreshTokenDomainAggregate> found = repository.findActiveByTokenHash(tokenHash);

        TestIo.input("tokenHash", tokenHash);
        TestIo.output("isEmpty", found.isEmpty());
        assertTrue(found.isEmpty());
    }

    @Test
    void findActiveByTokenHash_shouldReturnEmptyForExpiredToken() {
        RefreshTokenDomainAggregate expired = new RefreshTokenDomainAggregate(refreshTokenId, sessionId, tokenHash,
                LocalDateTime.now().minusDays(1), null, null, null, false);
        repository.save(expired);

        Optional<RefreshTokenDomainAggregate> found = repository.findActiveByTokenHash(tokenHash);

        TestIo.input("tokenHash", tokenHash);
        TestIo.output("isEmpty", found.isEmpty());
        assertTrue(found.isEmpty());
    }

    @Test
    void findActiveBySessionId_shouldReturnActiveToken() {
        repository.save(refreshToken);

        Optional<RefreshTokenDomainAggregate> found = repository.findActiveBySessionId(sessionId);

        TestIo.input("sessionId", sessionId.getValue());
        TestIo.output("isPresent", found.isPresent());
        TestIo.output("refreshTokenId", found.map(t -> t.getId().getValue()).orElseGet(() -> null));
        assertTrue(found.isPresent());
        assertEquals(refreshTokenId.getValue(), found.get().getId().getValue());
    }

    @Test
    void findActiveBySessionId_shouldReturnEmptyAfterRevoke() {
        repository.save(refreshToken);
        repository.revokeById(refreshTokenId);

        Optional<RefreshTokenDomainAggregate> found = repository.findActiveBySessionId(sessionId);

        TestIo.input("sessionId", sessionId.getValue());
        TestIo.output("isEmpty", found.isEmpty());
        assertTrue(found.isEmpty());
    }

    @Test
    void revokeBySessionId_shouldRevokeAllTokensForSession() {
        repository.save(refreshToken);
        RefreshTokenIdDomainValueObj anotherId = new RefreshTokenIdDomainValueObj("rt-another-" + System.nanoTime());
        RefreshTokenDomainAggregate another = new RefreshTokenDomainAggregate(anotherId, sessionId, "another-hash",
                LocalDateTime.now().plusDays(30), null, null, null, false);
        repository.save(another);
        repository.revokeBySessionId(sessionId);

        TestIo.input("sessionId", sessionId.getValue());
        TestIo.output("isEmpty", repository.findActiveBySessionId(sessionId).isEmpty());
        assertTrue(repository.findActiveBySessionId(sessionId).isEmpty());
    }

    @Test
    void save_shouldUpdateExistingToken() {
        repository.save(refreshToken);
        RefreshTokenDomainAggregate updated = new RefreshTokenDomainAggregate(refreshTokenId, sessionId, "updated-hash",
                LocalDateTime.now().plusDays(30), null, null, null, false);
        repository.save(updated);

        Optional<RefreshTokenDomainAggregate> found = repository.findById(refreshTokenId);

        TestIo.input("refreshTokenId", refreshTokenId.getValue());
        TestIo.output("tokenHash", found.map(RefreshTokenDomainAggregate::getTokenHash).orElseGet(() -> null));
        assertTrue(found.isPresent());
        assertEquals("updated-hash", found.get().getTokenHash());
    }

}
