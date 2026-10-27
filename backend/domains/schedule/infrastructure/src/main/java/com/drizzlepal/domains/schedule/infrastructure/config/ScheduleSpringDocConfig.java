package com.drizzlepal.domains.schedule.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.spring.AbstractDomainSpringDocConfig;

@Configuration
public class ScheduleSpringDocConfig extends AbstractDomainSpringDocConfig {

    public ScheduleSpringDocConfig() {
        super("schedule", "com.drizzlepal.domains.schedule");
    }

    @Bean
    public GroupedOpenApi scheduleGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}
