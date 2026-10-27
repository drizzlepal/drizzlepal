package com.drizzlepal.domains.resume.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.spring.AbstractDomainSpringDocConfig;

/** 简历域 Springdoc 分组配置（组名 {@code resume}）。 */
@Configuration
public class ResumeSpringDocConfig extends AbstractDomainSpringDocConfig {

    public ResumeSpringDocConfig() {
        super("resume", "com.drizzlepal.domains.resume");
    }

    @Bean
    public GroupedOpenApi resumeGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}
