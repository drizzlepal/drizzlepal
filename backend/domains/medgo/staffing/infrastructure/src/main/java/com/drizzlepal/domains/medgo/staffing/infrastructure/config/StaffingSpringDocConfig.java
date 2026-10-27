package com.drizzlepal.domains.medgo.staffing.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.spring.AbstractDomainSpringDocConfig;

/** 科室与医生 OpenAPI 分组配置。 */
@Configuration
public class StaffingSpringDocConfig extends AbstractDomainSpringDocConfig {

    public StaffingSpringDocConfig() {
        super("medgo-staffing", "com.drizzlepal.domains.medgo.staffing");
    }

    @Bean
    public GroupedOpenApi staffingGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}