package com.drizzlepal.domains.medgo.registration.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.spring.AbstractDomainSpringDocConfig;

/** 挂号 OpenAPI 分组配置。 */
@Configuration
public class RegistrationSpringDocConfig extends AbstractDomainSpringDocConfig {

    public RegistrationSpringDocConfig() {
        super("medgo-registration", "com.drizzlepal.domains.medgo.registration");
    }

    @Bean
    public GroupedOpenApi registrationGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}