package com.drizzlepal.domains.content.infrastructure;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(classes = TestContentInfrastructureApplication.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public abstract class AbstractIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("drizzlepal").withUsername("postgres").withPassword("postgres")
            .withInitScript("db/test-init/create-content-schema.sql").withUrlParam("currentSchema", "content");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.liquibase.default-schema", () -> "content");
        registry.add("spring.liquibase.change-log", () -> "classpath:/db/changelog/content/db.changelog-master.xml");
        registry.add("drizzlepal.content.storage.endpoint",
                () -> envOrDefault("MINIO_ENDPOINT", "http://127.0.0.1:19000"));
        registry.add("drizzlepal.content.storage.access-key", () -> envOrDefault("MINIO_ACCESS_KEY", "minioadmin"));
        registry.add("drizzlepal.content.storage.secret-key", () -> envOrDefault("MINIO_SECRET_KEY", "minioadmin"));
        registry.add("drizzlepal.content.storage.bucket",
                () -> envOrDefault("MINIO_BUCKET", "drizzlepal-content-test"));
        registry.add("drizzlepal.content.search.host", () -> envOrDefault("ELASTICSEARCH_HOST", "127.0.0.1"));
        registry.add("drizzlepal.content.search.port", () -> envOrDefault("ELASTICSEARCH_PORT", "19200"));
        registry.add("drizzlepal.content.search.index",
                () -> envOrDefault("ELASTICSEARCH_CONTENT_INDEX", "drizzlepal-content-test"));
    }

    private static String envOrDefault(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }

}
