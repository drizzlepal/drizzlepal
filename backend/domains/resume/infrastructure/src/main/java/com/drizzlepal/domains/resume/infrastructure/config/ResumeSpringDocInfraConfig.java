package com.drizzlepal.domains.resume.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractDomainSpringDocConfig;

/** 简历域 Springdoc 分组配置（组名 {@code resume}）。 */
@Configuration
public class ResumeSpringDocInfraConfig extends AbstractDomainSpringDocConfig implements InfrastructureConfig {

    /** 构造简历域 Springdoc 分组配置（组名 {@code resume}）。 */
    public ResumeSpringDocInfraConfig() {
        super("resume", "com.drizzlepal.domains.resume");
    }

    @Bean
    public GroupedOpenApi resumeGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}
