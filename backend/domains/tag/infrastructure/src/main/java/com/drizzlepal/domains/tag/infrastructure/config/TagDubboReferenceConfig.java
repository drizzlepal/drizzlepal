package com.drizzlepal.domains.tag.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.apache.dubbo.config.spring.reference.ReferenceBeanBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.auth.api.service.AuthApiService;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.tag")
public class TagDubboReferenceConfig extends AbstractInfrastructureConfig {

    @Bean("authApiService")
    public ReferenceBean<AuthApiService> authApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(AuthApiService.class);
        builder.setCheck(false);
        return builder.build();
    }

}
