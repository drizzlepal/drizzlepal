package com.drizzlepal.domains.medgo.registration.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.apache.dubbo.config.spring.reference.ReferenceBeanBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import com.drizzlepal.domains.medgo.shift.api.service.ShiftApiService;

/**
 * registration 子域跨服务 Dubbo 消费装配：仅微服务形态生效（单体形态注入同进程的 shift 门面实现）。
 */
@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.medgo.registration")
public class RegistrationDubboReferenceConfig extends AbstractInfrastructureConfig {

    @Bean("shiftApiService")
    public ReferenceBean<ShiftApiService> shiftApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(ShiftApiService.class);
        builder.setCheck(false);
        return builder.build();
    }

}
