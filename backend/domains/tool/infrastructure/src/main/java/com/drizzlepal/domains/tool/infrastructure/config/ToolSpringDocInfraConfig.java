package com.drizzlepal.domains.tool.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractDomainSpringDocConfig;

@Configuration
public class ToolSpringDocInfraConfig extends AbstractDomainSpringDocConfig implements InfrastructureConfig {

    /** 构造ToolSpringDocInfraConfig。 */
    public ToolSpringDocInfraConfig() {
        super("tool", "com.drizzlepal.domains.tool");
    }

    @Bean
    public GroupedOpenApi toolGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}
