package com.drizzlepal.domains.auth.infrastructure;

import java.time.Duration;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;

import com.github.dockerjava.api.model.ExposedPort;
import com.github.dockerjava.api.model.PortBinding;
import com.github.dockerjava.api.model.Ports;

@SpringBootTest(classes = TestAuthInfrastructureApplication.class)
@ActiveProfiles({ "integration", "microservice" })
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("drizzlepal").withUsername("postgres").withPassword("postgres")
            .withInitScript("db/test-init/create-auth-schema.sql").withUrlParam("currentSchema", "auth");

    static final GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    /**
     * Nacos 容器（standalone 免鉴权）：Nacos 2.x 客户端按主端口+1000 硬推导 gRPC 端口，
     * 固定宿主端口绑定（28848→8848、29848→9848）保证偏移关系成立；集成测试串行执行，端口互不冲突。 镜像内置
     * JDK8（Temurin 8u372）在 cgroup v2 宿主上 micrometer ProcessorMetrics 会
     * NPE（JDK-8287073）， 通过 entrypoint wrapper 给 JVM 注入 -XX:-UseContainerSupport
     * 绕过容器指标检测。
     */
    static final GenericContainer<?> nacos = new GenericContainer<>("nacos/nacos-server:v2.4.3-slim")
            .withEnv("MODE", "standalone").withEnv("NACOS_AUTH_ENABLE", "false").withCreateContainerCmdModifier(cmd -> {
                cmd.withPortBindings(new PortBinding(Ports.Binding.bindPort(28848), new ExposedPort(8848)),
                        new PortBinding(Ports.Binding.bindPort(29848), new ExposedPort(9848)));
                cmd.withEntrypoint("sh", "-c");
            })
            .withCommand(new String[]{
                    "printf '#!/bin/sh\\nexec /opt/java/openjdk/bin/java -XX:-UseContainerSupport \"$@\"\\n'"
                            + " > /usr/local/wjava && chmod +x /usr/local/wjava"
                            + " && JAVA=/usr/local/wjava exec /home/nacos/bin/docker-startup.sh" })
            .waitingFor(Wait.forHttp("/nacos/v1/console/health/readiness").forPort(8848).forStatusCode(200)
                    .withStartupTimeout(Duration.ofMinutes(3)));

    static {
        postgres.start();
        redis.start();
        nacos.start();
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.liquibase.default-schema", () -> "auth");
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379).toString());
        registry.add("spring.data.redis.password", () -> "");
        registry.add("drizzlepal.auth.token.accessTokenSecret", () -> "test-access-token-secret-for-integration-tests");
        registry.add("drizzlepal.auth.token.accessTokenTtl", () -> "15m");
        registry.add("drizzlepal.auth.token.refreshTokenTtl", () -> "30d");
        registry.add("drizzlepal.auth.token.sessionTtl", () -> "30d");
        registry.add("liquibase.enabled", () -> "true");
        registry.add("spring.liquibase.change-log", () -> "classpath:/db/changelog/auth/db.changelog-master.xml");
        registry.add("drizzlepal.auth.tokenStore.provider", () -> "DB");
        // 头像存储占位配置：真实 MinIO 端口仅构造客户端（无网络调用），头像走测试假实现（@Primary）
        registry.add("drizzlepal.auth.avatar.storage.endpoint", () -> "http://127.0.0.1:19000");
        registry.add("drizzlepal.auth.avatar.storage.public-endpoint", () -> "http://127.0.0.1:19000");
        registry.add("drizzlepal.auth.avatar.storage.access-key", () -> "minioadmin");
        registry.add("drizzlepal.auth.avatar.storage.secret-key", () -> "minioadmin");
        registry.add("drizzlepal.auth.avatar.storage.bucket", () -> "drizzlepal-avatars-test");
        // 注册/配置中心一律使用容器化 Nacos（不依赖宿主机任何外部基础设施）
        registry.add("dubbo.registry.address", () -> "nacos://127.0.0.1:28848");
        registry.add("spring.cloud.nacos.discovery.server-addr", () -> "127.0.0.1:28848");
    }

}
