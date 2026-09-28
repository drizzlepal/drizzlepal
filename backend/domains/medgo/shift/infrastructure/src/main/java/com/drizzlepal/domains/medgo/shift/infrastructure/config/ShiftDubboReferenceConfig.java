package com.drizzlepal.domains.medgo.shift.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.apache.dubbo.config.spring.reference.ReferenceBeanBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import com.drizzlepal.domains.medgo.staffing.api.service.StaffingApiService;

/**
 * shift 子域跨服务 Dubbo 消费装配：仅微服务形态生效（单体形态注入同进程的 staffing 门面实现）。
 */
@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.medgo.shift")
public class ShiftDubboReferenceConfig extends AbstractInfrastructureConfig {

    @Bean("staffingApiService")
    public ReferenceBean<StaffingApiService> staffingApiService() {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(StaffingApiService.class);
        builder.setCheck(false);
        return builder.build();
    }

}
