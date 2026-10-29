package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.audit.api.AuditLogRpcApi;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.tag.api.TagRpcApi;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.apache.dubbo.config.spring.reference.ReferenceBeanBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.auth")
public class AuthDubboReferenceConfig implements InfrastructureConfig {

    @Bean("tagApiService")
    public ReferenceBean<TagRpcApi> tagApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(TagRpcApi.class);
        builder.setCheck(false);
        return builder.build();
    }

    @Bean("auditLogApiService")
    public ReferenceBean<AuditLogRpcApi> auditLogApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(AuditLogRpcApi.class);
        builder.setCheck(false);
        return builder.build();
    }

}
