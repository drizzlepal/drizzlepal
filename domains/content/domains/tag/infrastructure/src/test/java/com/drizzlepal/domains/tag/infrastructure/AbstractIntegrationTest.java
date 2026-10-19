package com.drizzlepal.domains.tag.infrastructure;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest(classes = TestTagInfrastructureApplication.class)
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("drizzlepal").withUsername("postgres").withPassword("postgres")
            .withInitScript("db/test-init/create-tag-schema.sql").withUrlParam("currentSchema", "tag");

    static {
        postgres.start();
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.liquibase.default-schema", () -> "tag");
        // 测试专用 changelog：主 master 含跨域的 tag-0005-tool-tag-seed（写 tool_tag 表），
        // Testcontainers 只回放 tag 域表结构，直接用主 master 会因 tool_tag 不存在而失败
        registry.add("spring.liquibase.change-log", () -> "classpath:/db/changelog/tag/db.changelog-test.xml");
    }

}
