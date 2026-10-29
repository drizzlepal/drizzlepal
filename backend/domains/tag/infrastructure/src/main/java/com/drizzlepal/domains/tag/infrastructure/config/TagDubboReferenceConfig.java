package com.drizzlepal.domains.tag.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.apache.dubbo.config.spring.reference.ReferenceBeanBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.AuthTagReferenceRpcApi;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.content.api.ContentTagReferenceRpcApi;
import com.drizzlepal.domains.schedule.api.ScheduleTagReferenceRpcApi;

@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.tag")
public class TagDubboReferenceConfig implements InfrastructureConfig {

    @Bean("authApiService")
    public ReferenceBean<AuthRpcApi> authApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(AuthRpcApi.class);
        builder.setCheck(false);
        return builder.build();
    }

    @Bean("authTagReferenceApiService")
    public ReferenceBean<AuthTagReferenceRpcApi> authTagReferenceApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(AuthTagReferenceRpcApi.class);
        builder.setCheck(false);
        return builder.build();
    }

    @Bean("contentTagReferenceApiService")
    public ReferenceBean<ContentTagReferenceRpcApi> contentTagReferenceApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(ContentTagReferenceRpcApi.class);
        builder.setCheck(false);
        return builder.build();
    }

    @Bean("scheduleTagReferenceApiService")
    public ReferenceBean<ScheduleTagReferenceRpcApi> scheduleTagReferenceApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(ScheduleTagReferenceRpcApi.class);
        builder.setCheck(false);
        return builder.build();
    }

}
