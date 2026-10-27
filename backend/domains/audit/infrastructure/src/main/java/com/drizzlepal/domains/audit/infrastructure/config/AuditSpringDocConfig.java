package com.drizzlepal.domains.audit.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.spring.AbstractDomainSpringDocConfig;

/**
 * audit 域 OpenAPI 分组配置。
 */
@Configuration
public class AuditSpringDocConfig extends AbstractDomainSpringDocConfig {

    public AuditSpringDocConfig() {
        super("audit", "com.drizzlepal.domains.audit");
    }

    @Bean
    public GroupedOpenApi auditGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}
