package com.drizzlepal.domains.medgo.staffing.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.common.infrastructure.config.DubboReferenceBeanBuilders;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/**
 * staffing 子域微服务 Dubbo 消费配置：引入 auth-api Dubbo 接口供权限校验。
 */
@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.medgo.staffing")
public class StaffingDubboInfraConfig implements InfrastructureConfig {

    @Bean("authApiService")
    public ReferenceBean<AuthRpcApi> authApiService() {
        // 授权读必得数据:失败抛异常走统一错误响应,禁止空值降级误判为无权限/放行
        return DubboReferenceBeanBuilders.ref(AuthRpcApi.class, 1500, 1, "failover");
    }

}