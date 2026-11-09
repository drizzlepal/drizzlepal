package com.drizzlepal.domains.medgo.staffing.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractDomainSpringDocConfig;

/** 科室与医生 OpenAPI 分组配置。 */
@Configuration
public class StaffingSpringDocInfraConfig extends AbstractDomainSpringDocConfig implements InfrastructureConfig {

    /** 构造科室与医生 OpenAPI 分组配置。 */
    public StaffingSpringDocInfraConfig() {
        super("medgo-staffing", "com.drizzlepal.domains.medgo.staffing");
    }

    @Bean
    public GroupedOpenApi staffingGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}