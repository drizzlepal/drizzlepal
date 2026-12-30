package com.drizzlepal.domains.canvas.infrastructure.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractDomainSpringDocConfig;

/** 画布域 Springdoc 分组配置（组名 {@code canvas}）。 */
@Configuration
public class CanvasSpringDocInfraConfig extends AbstractDomainSpringDocConfig {

    /** 构造画布域 Springdoc 分组配置。 */
    public CanvasSpringDocInfraConfig() {
        super("canvas", "com.drizzlepal.domains.canvas");
    }

    /**
     * 构建画布分组 OpenAPI。
     *
     * @return 分组 OpenAPI
     */
    @Bean
    public GroupedOpenApi canvasGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**")
                .packagesToScan(basePackage()).addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}
