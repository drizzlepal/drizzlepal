package com.drizzlepal.domains.risk.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractDomainSpringDocConfig;

/**
 * 风控域 OpenAPI 分组配置。
 */
@Configuration
public class RiskSpringDocInfraConfig extends AbstractDomainSpringDocConfig implements InfrastructureConfig {

    /** 构造风控域 OpenAPI 分组配置。 */
    public RiskSpringDocInfraConfig() {
        super("risk", "com.drizzlepal.domains.risk");
    }

    @Bean
    public GroupedOpenApi riskGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}
