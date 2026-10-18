package com.drizzlepal.domains.risk.infrastructure;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * risk 域基础设施集成测试抽象基类：静态 PostgreSQL 容器 + risk schema + 本域 Liquibase 回放。
 */
@SpringBootTest(classes = TestRiskInfrastructureApplication.class,
        properties = { "spring.main.allow-bean-definition-overriding=true" })
@ActiveProfiles("integration")
public abstract class AbstractRiskIntegrationTest {

    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("drizzlepal").withUsername("postgres").withPassword("postgres")
            .withInitScript("db/test-init/create-risk-schema.sql").withUrlParam("currentSchema", "risk");

    static {
        postgres.start();
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.liquibase.default-schema", () -> "risk");
        registry.add("spring.liquibase.change-log",
                () -> "classpath:/db/changelog/risk/db.changelog-master.xml");
        registry.add("liquibase.enabled", () -> "true");
        registry.add("drizzlepal.security.token-secret", () -> "test-risk-token-secret-for-integration-tests");
    }

}
