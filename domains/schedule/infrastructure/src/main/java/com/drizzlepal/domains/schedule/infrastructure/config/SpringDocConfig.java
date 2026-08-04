package com.drizzlepal.domains.schedule.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.spring.AbstractDomainSpringDocConfig;

@Configuration
public class SpringDocConfig extends AbstractDomainSpringDocConfig {

    public SpringDocConfig() {
        super("schedule", "com.drizzlepal.domains.schedule");
    }

    @Bean
    public GroupedOpenApi scheduleGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .build();
    }

}
