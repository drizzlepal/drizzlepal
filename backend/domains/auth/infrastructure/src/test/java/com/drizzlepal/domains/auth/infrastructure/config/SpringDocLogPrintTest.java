package com.drizzlepal.domains.auth.infrastructure.config;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.liquibase.LiquibaseAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.drizzlepal.commons.test.TestIo;

@SpringBootTest(classes = SpringDocLogPrintTest.MinimalWebApp.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = { "springdoc.api-docs.path=/docs/auth/v3/api-docs",
        "springdoc.swagger-ui.path=/docs/auth/swagger-ui.html" })
@ExtendWith(OutputCaptureExtension.class)
class SpringDocLogPrintTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @SpringBootConfiguration
    @EnableAutoConfiguration(exclude = { org.apache.dubbo.spring.boot.autoconfigure.DubboAutoConfiguration.class,
            org.apache.dubbo.spring.boot.autoconfigure.DubboListenerAutoConfiguration.class,
            org.apache.dubbo.spring.boot.autoconfigure.DubboRelaxedBinding2AutoConfiguration.class,
            org.apache.dubbo.spring.boot.autoconfigure.DubboTripleAutoConfiguration.class,
            MybatisPlusAutoConfiguration.class, DataSourceAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class, LiquibaseAutoConfiguration.class,
            RedisAutoConfiguration.class })
    @Import(AuthSpringDocInfraConfig.class)
    @RestController
    static class MinimalWebApp {

        @GetMapping("/ping")
        public String ping() {
            return "pong";
        }

    }

    @Test
    void printOpenApiUrls(CapturedOutput output) {
        // 应用就绪后应打印两份文档的访问地址（已带 /docs/auth 前缀）与说明
        // 注意：基类日志按实际生效的 springdoc 配置推导地址（9c0a452），UI 路径为配置值
        // （springdoc.swagger-ui.path=/docs/auth/swagger-ui.html），不再硬编码 index.html。
        TestIo.output("swaggerUiLogged", output.getAll().contains("/docs/auth/swagger-ui.html"));
        TestIo.output("apiDocsLogged", output.getAll().contains("/docs/auth/v3/api-docs/auth"));
        TestIo.output("gatewaySwaggerUiLogged",
                output.getAll().contains("http://localhost:9000/docs/auth/swagger-ui.html"));
        TestIo.output("gatewayApiDocsLogged",
                output.getAll().contains("http://localhost:9000/docs/auth/v3/api-docs/auth"));
        assertTrue(output.getAll().contains("/docs/auth/swagger-ui.html"));
        assertTrue(output.getAll().contains("/docs/auth/v3/api-docs/auth"));
        assertTrue(output.getAll().contains("http://localhost:9000/docs/auth/swagger-ui.html"));
        assertTrue(output.getAll().contains("http://localhost:9000/docs/auth/v3/api-docs/auth"));
    }

    @Test
    void docsServedUnderPrefixedPaths() {
        ResponseEntity<String> swaggerUi = restTemplate.getForEntity("/docs/auth/swagger-ui/index.html", String.class);
        ResponseEntity<String> apiDocs = restTemplate.getForEntity("/docs/auth/v3/api-docs/auth", String.class);
        ResponseEntity<String> swaggerConfig = restTemplate.getForEntity("/docs/auth/v3/api-docs/swagger-config",
                String.class);
        TestIo.output("swaggerUiStatus", swaggerUi.getStatusCode());
        TestIo.output("apiDocsStatus", apiDocs.getStatusCode());
        TestIo.output("swaggerConfigStatus", swaggerConfig.getStatusCode());
        TestIo.output("apiDocsServerUrl",
                apiDocs.getBody() != null && apiDocs.getBody().contains("http://localhost:9000"));
        assertTrue(swaggerUi.getStatusCode() == HttpStatus.OK);
        assertTrue(apiDocs.getStatusCode() == HttpStatus.OK);
        assertTrue(swaggerConfig.getStatusCode() == HttpStatus.OK);
        assertTrue(apiDocs.getBody() != null && apiDocs.getBody().contains("http://localhost:9000"));
    }

}
