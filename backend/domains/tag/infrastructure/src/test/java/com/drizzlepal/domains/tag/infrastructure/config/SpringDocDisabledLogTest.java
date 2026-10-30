package com.drizzlepal.domains.tag.infrastructure.config;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.liquibase.LiquibaseAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.drizzlepal.commons.test.TestIo;

@SpringBootTest(classes = SpringDocDisabledLogTest.MinimalWebApp.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = { "springdoc.api-docs.enabled=false", "springdoc.swagger-ui.enabled=false" })
@ExtendWith(OutputCaptureExtension.class)
class SpringDocDisabledLogTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration(exclude = { org.apache.dubbo.spring.boot.autoconfigure.DubboAutoConfiguration.class,
            org.apache.dubbo.spring.boot.autoconfigure.DubboListenerAutoConfiguration.class,
            org.apache.dubbo.spring.boot.autoconfigure.DubboRelaxedBinding2AutoConfiguration.class,
            org.apache.dubbo.spring.boot.autoconfigure.DubboTripleAutoConfiguration.class,
            MybatisPlusAutoConfiguration.class, DataSourceAutoConfiguration.class,
            DataSourceTransactionManagerAutoConfiguration.class, LiquibaseAutoConfiguration.class })
    @Import(TagSpringDocInfraConfig.class)
    @RestController
    static class MinimalWebApp {

        @GetMapping("/ping")
        public String ping() {
            return "pong";
        }

    }

    @Test
    void noDocLogsWhenAllDisabled(CapturedOutput output) {
        // springdoc 的 JSON 与 UI 能力都关闭时，不得打印任何文档地址日志
        TestIo.output("docHeaderLogged", output.getAll().contains("OpenAPI 文档已就绪"));
        TestIo.output("uiLogged", output.getAll().contains("/docs/tag/swagger-ui.html"));
        TestIo.output("jsonLogged", output.getAll().contains("/docs/tag/v3/api-docs/tag"));
        assertFalse(output.getAll().contains("OpenAPI 文档已就绪"));
        assertFalse(output.getAll().contains("/docs/tag/swagger-ui.html"));
        assertFalse(output.getAll().contains("/docs/tag/v3/api-docs/tag"));
    }

}
