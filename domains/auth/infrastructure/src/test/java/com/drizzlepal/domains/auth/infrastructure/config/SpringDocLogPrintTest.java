package com.drizzlepal.domains.auth.infrastructure.config;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.liquibase.LiquibaseAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.drizzlepal.commons.test.TestIo;

@SpringBootTest(classes = SpringDocLogPrintTest.MinimalWebApp.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class SpringDocLogPrintTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration(exclude = { org.apache.dubbo.spring.boot.autoconfigure.DubboAutoConfiguration.class,
            org.apache.dubbo.spring.boot.autoconfigure.DubboListenerAutoConfiguration.class,
            org.apache.dubbo.spring.boot.autoconfigure.DubboRelaxedBinding2AutoConfiguration.class,
            org.apache.dubbo.spring.boot.autoconfigure.DubboTripleAutoConfiguration.class,
            MybatisPlusAutoConfiguration.class, DataSourceAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class, LiquibaseAutoConfiguration.class,
            RedisAutoConfiguration.class })
    @Import(SpringDocConfig.class)
    @RestController
    static class MinimalWebApp {

        @GetMapping("/ping")
        public String ping() {
            return "pong";
        }

    }

    @Test
    void printOpenApiUrls(CapturedOutput output) {
        // 应用就绪后应打印两份文档的访问地址与说明
        TestIo.output("swaggerUiLogged", output.getAll().contains("/swagger-ui/index.html"));
        TestIo.output("apiDocsLogged", output.getAll().contains("/v3/api-docs/auth"));
        assertTrue(output.getAll().contains("/swagger-ui/index.html"));
        assertTrue(output.getAll().contains("/v3/api-docs/auth"));
    }

}
