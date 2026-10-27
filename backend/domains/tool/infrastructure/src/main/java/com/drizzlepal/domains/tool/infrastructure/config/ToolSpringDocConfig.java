package com.drizzlepal.domains.tool.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.spring.AbstractDomainSpringDocConfig;

@Configuration
public class ToolSpringDocConfig extends AbstractDomainSpringDocConfig {

    public ToolSpringDocConfig() {
        super("tool", "com.drizzlepal.domains.tool");
    }

    @Bean
    public GroupedOpenApi toolGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}
