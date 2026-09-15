package com.drizzlepal.domains.workflow.infrastructure;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest(classes = TestWorkflowInfrastructureApplication.class)
@ActiveProfiles("integration")
public abstract class AbstractWorkflowIntegrationTest {

    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("drizzlepal").withUsername("postgres").withPassword("postgres")
            .withInitScript("db/test-init/create-workflow-schema.sql").withUrlParam("currentSchema", "workflow");

    static {
        postgres.start();
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.liquibase.default-schema", () -> "workflow");
        registry.add("spring.liquibase.change-log", () -> "classpath:/db/changelog/workflow/db.changelog-master.xml");
        registry.add("liquibase.enabled", () -> "true");
        registry.add("drizzlepal.security.token-secret", () -> "test-workflow-token-secret-for-integration-tests");
        registry.add("drizzlepal.workflow.llm-base-url", () -> "http://localhost:9999/v1");
        registry.add("drizzlepal.workflow.llm-api-key", () -> "test-key");
        registry.add("drizzlepal.workflow.llm-model", () -> "test-model");
    }

}