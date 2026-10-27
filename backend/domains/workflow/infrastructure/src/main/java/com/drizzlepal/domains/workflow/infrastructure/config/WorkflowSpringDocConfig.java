package com.drizzlepal.domains.workflow.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.spring.AbstractDomainSpringDocConfig;

/** Springdoc 配置。 */
@Configuration
public class WorkflowSpringDocConfig extends AbstractDomainSpringDocConfig {

    public WorkflowSpringDocConfig() {
        super("workflow", "com.drizzlepal.domains.workflow");
    }

    @Bean
    public GroupedOpenApi workflowGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}