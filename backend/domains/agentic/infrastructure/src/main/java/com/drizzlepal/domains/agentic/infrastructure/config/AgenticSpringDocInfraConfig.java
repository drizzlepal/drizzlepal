package com.drizzlepal.domains.agentic.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.infrastructure.config.AbstractDomainSpringDocConfig;

/**
 * Springdoc OpenAPI 分组配置：以编程式 GroupedOpenApi 按域划分， 多域整合时各域随自身模块注册分组
 * bean，自动共存互不干扰。就绪后打印文档访问地址由通用基类 {@link AbstractDomainSpringDocConfig} 处理。
 */
@Configuration
public class AgenticSpringDocInfraConfig extends AbstractDomainSpringDocConfig implements InfrastructureConfig {

    /** 构造Springdoc OpenAPI 分组配置：以编程式 GroupedOpenApi 按域划分， 多域整合时各域随自身模块注册分组bean，自动共存互不干扰。就绪后打印文档访问地址由通用基类 {@link AbstractDomainSpringDocConfig} 处理。 */
    public AgenticSpringDocInfraConfig() {
        super("agentic", "com.drizzlepal.domains.agentic");
    }

    @Bean
    public GroupedOpenApi agenticGroupedOpenApi() {
        return GroupedOpenApi.builder().group(domainGroup()).pathsToMatch("/api/**").packagesToScan(basePackage())
                .addOpenApiCustomizer(domainOpenApiCustomizer()).build();
    }

}