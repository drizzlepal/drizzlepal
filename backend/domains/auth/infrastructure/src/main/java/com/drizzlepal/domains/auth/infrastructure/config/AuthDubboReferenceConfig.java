package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.apache.dubbo.config.spring.reference.ReferenceBeanBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.tag.api.service.TagApiService;
import com.drizzlepal.domains.audit.api.service.AuditLogApiService;

@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.auth")
public class AuthDubboReferenceConfig extends AbstractInfrastructureConfig {

    @Bean("tagApiService")
    public ReferenceBean<TagApiService> tagApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(TagApiService.class);
        builder.setCheck(false);
        return builder.build();
    }

    @Bean("auditLogApiService")
    public ReferenceBean<AuditLogApiService> auditLogApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(AuditLogApiService.class);
        builder.setCheck(false);
        return builder.build();
    }

}
