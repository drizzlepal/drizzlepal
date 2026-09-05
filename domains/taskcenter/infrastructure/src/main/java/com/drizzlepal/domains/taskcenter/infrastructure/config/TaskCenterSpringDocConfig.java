package com.drizzlepal.domains.taskcenter.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.spring.AbstractDomainSpringDocConfig;

/** Springdoc 配置。 */
@Configuration
public class TaskCenterSpringDocConfig extends AbstractDomainSpringDocConfig {

    public TaskCenterSpringDocConfig() {
        super("taskcenter", "com.drizzlepal.domains.taskcenter");
    }

    @Bean
    public GroupedOpenApi taskCenterGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).packagesToScan(basePackage()).build();
    }

}
