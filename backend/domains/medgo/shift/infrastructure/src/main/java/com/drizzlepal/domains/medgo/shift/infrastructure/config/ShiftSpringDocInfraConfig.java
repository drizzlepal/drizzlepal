package com.drizzlepal.domains.medgo.shift.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractDomainSpringDocConfig;

/** 号源排班 OpenAPI 分组配置。 */
@Configuration
public class ShiftSpringDocInfraConfig extends AbstractDomainSpringDocConfig {

    /** 构造号源排班 OpenAPI 分组配置。 */
    public ShiftSpringDocInfraConfig() {
        super("medgo-shift", "com.drizzlepal.domains.medgo.shift");
    }

    @Bean
    public GroupedOpenApi shiftGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}