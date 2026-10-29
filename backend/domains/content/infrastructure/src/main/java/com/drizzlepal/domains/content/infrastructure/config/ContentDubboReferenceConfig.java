package com.drizzlepal.domains.content.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.apache.dubbo.config.spring.reference.ReferenceBeanBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.tag.api.TagRpcApi;

@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.content")
public class ContentDubboReferenceConfig implements InfrastructureConfig {

    @Bean("authApiService")
    public ReferenceBean<AuthRpcApi> authApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(AuthRpcApi.class);
        builder.setCheck(false);
        return builder.build();
    }

    @Bean("tagApiService")
    public ReferenceBean<TagRpcApi> tagApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(TagRpcApi.class);
        builder.setCheck(false);
        return builder.build();
    }

}
