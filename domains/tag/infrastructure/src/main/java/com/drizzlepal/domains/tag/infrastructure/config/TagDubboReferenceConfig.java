package com.drizzlepal.domains.tag.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.apache.dubbo.config.spring.reference.ReferenceBeanBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.auth.api.service.AuthApiService;
import com.drizzlepal.domains.auth.api.service.AuthTagReferenceApiService;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import com.drizzlepal.domains.content.api.service.ContentTagReferenceApiService;
import com.drizzlepal.domains.schedule.api.service.ScheduleTagReferenceApiService;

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

    @Bean("authTagReferenceApiService")
    public ReferenceBean<AuthTagReferenceApiService> authTagReferenceApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(AuthTagReferenceApiService.class);
        builder.setCheck(false);
        return builder.build();
    }

    @Bean("contentTagReferenceApiService")
    public ReferenceBean<ContentTagReferenceApiService> contentTagReferenceApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(ContentTagReferenceApiService.class);
        builder.setCheck(false);
        return builder.build();
    }

    @Bean("scheduleTagReferenceApiService")
    public ReferenceBean<ScheduleTagReferenceApiService> scheduleTagReferenceApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(ScheduleTagReferenceApiService.class);
        builder.setCheck(false);
        return builder.build();
    }

}
