package com.drizzlepal.domains.tag.infrastructure.config;

import static org.junit.jupiter.api.Assertions.assertTrue;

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
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.drizzlepal.commons.test.TestIo;

@SpringBootTest(classes = SpringDocGroupRouteLogTest.MinimalWebApp.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = { "springdoc.api-docs.path=/docs/tag/v3/api-docs",
        "springdoc.swagger-ui.path=/docs/tag/swagger-ui.html",
        "drizzlepal.openapi.group-docs-prefix=/drizzlepal/apidoc" })
@ExtendWith(OutputCaptureExtension.class)
class SpringDocGroupRouteLogTest {

    @LocalServerPort
    private int port;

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
    void logGroupScopedUiWhenRouteEnabled(CapturedOutput output) {
        // group-docs-prefix 配置后，日志额外打印"本分组直达"行（{prefix}/{group}/swagger），
        // 与"全部分组切换"行（swagger-ui.path）区分
        TestIo.output("groupUiLineLogged", output.getAll().contains("Swagger UI（本分组直达）"));
        // 用实际端口做完整地址断言，确保 baseUrl 与前缀拼接无双斜杠
        TestIo.output("groupUiUrlLogged",
                output.getAll().contains("http://localhost:" + port + "/drizzlepal/apidoc/tag/swagger"));
        assertTrue(output.getAll().contains("http://localhost:" + port + "/drizzlepal/apidoc/tag/swagger"));
    }

}
