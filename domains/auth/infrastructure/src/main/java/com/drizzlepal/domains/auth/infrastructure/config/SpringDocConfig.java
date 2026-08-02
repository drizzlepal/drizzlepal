package com.drizzlepal.domains.auth.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.boot.web.server.WebServer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

import lombok.extern.slf4j.Slf4j;

/**
 * Springdoc OpenAPI 分组配置：以编程式 GroupedOpenApi 按域划分， 多域整合时各域随自身模块注册分组
 * bean，自动共存互不干扰。应用就绪后打印本域两份文档的访问地址与说明。
 */
@Slf4j
@Configuration
public class SpringDocConfig {

    private static final String DOMAIN_GROUP = "auth";

    @Bean
    public GroupedOpenApi authGroupedOpenApi() {
        return GroupedOpenApi.builder().group(DOMAIN_GROUP).pathsToMatch("/api/**")
                .packagesToScan("com.drizzlepal.domains.auth").build();
    }

    @EventListener
    public void printOpenApiUrls(ApplicationReadyEvent event) {
        if (!(event.getApplicationContext() instanceof WebServerApplicationContext context)) {
            return;
        }
        WebServer webServer = context.getWebServer();
        if (webServer == null) {
            return;
        }
        String baseUrl = "http://localhost:" + webServer.getPort();
        log.info("[{}] OpenAPI 文档已就绪：", DOMAIN_GROUP);
        log.info("[{}] Swagger UI（交互调试界面）：{}/swagger-ui/index.html", DOMAIN_GROUP, baseUrl);
        log.info("[{}] OpenAPI JSON（机器可读接口定义）：{}/v3/api-docs/{}", DOMAIN_GROUP, baseUrl, DOMAIN_GROUP);
    }

}
