package com.drizzlepal.domains.tag.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.boot.web.server.WebServer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
public class SpringDocConfig {

    private static final String DOMAIN_GROUP = "tag";

    @Bean
    public GroupedOpenApi tagGroupedOpenApi() {
        return GroupedOpenApi.builder().group(DOMAIN_GROUP).pathsToMatch("/api/**")
                .packagesToScan("com.drizzlepal.domains.tag").build();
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
