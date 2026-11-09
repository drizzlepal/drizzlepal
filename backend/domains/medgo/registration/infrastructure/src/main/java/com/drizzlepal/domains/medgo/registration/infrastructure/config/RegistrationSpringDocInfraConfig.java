package com.drizzlepal.domains.medgo.registration.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractDomainSpringDocConfig;

/** 挂号 OpenAPI 分组配置。 */
@Configuration
public class RegistrationSpringDocInfraConfig extends AbstractDomainSpringDocConfig implements InfrastructureConfig {

    /** 构造挂号 OpenAPI 分组配置。 */
    public RegistrationSpringDocInfraConfig() {
        super("medgo-registration", "com.drizzlepal.domains.medgo.registration");
    }

    @Bean
    public GroupedOpenApi registrationGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}