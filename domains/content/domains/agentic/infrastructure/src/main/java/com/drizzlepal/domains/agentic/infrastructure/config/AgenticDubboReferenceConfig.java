package com.drizzlepal.domains.agentic.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.apache.dubbo.config.spring.reference.ReferenceBeanBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.auth.api.service.AuthApiService;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

/**
 * Agentic 域 Dubbo 消费者配置：在微服务 profile 下引入 auth-api Dubbo 接口。
 */
@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.agentic")
public class AgenticDubboReferenceConfig extends AbstractInfrastructureConfig {

    /**
     * 引入 AuthApiService Dubbo 服务。
     *
     * @return ReferenceBean
     */
    @Bean("authApiService")
    public ReferenceBean<AuthApiService> authApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(AuthApiService.class);
        builder.setCheck(false);
        return builder.build();
    }
}