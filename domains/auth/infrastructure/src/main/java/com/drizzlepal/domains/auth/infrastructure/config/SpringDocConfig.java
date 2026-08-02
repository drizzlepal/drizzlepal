package com.drizzlepal.domains.auth.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Springdoc OpenAPI 分组配置：以编程式 GroupedOpenApi 按域划分， 多域整合时各域随自身模块注册分组
 * bean，自动共存互不干扰。
 */
@Configuration
public class SpringDocConfig {

    @Bean
    public GroupedOpenApi authGroupedOpenApi() {
        return GroupedOpenApi.builder().group("auth").pathsToMatch("/api/**")
                .packagesToScan("com.drizzlepal.domains.auth").build();
    }

}
