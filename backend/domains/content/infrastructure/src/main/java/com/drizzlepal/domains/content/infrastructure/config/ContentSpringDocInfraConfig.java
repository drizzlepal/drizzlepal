package com.drizzlepal.domains.content.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractDomainSpringDocConfig;

@Configuration
public class ContentSpringDocInfraConfig extends AbstractDomainSpringDocConfig {

    /** 构造ContentSpringDocInfraConfig。 */
    public ContentSpringDocInfraConfig() {
        super("content", "com.drizzlepal.domains.content");
    }

    @Bean
    public GroupedOpenApi contentGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}
