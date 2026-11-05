package com.drizzlepal.domains.agentic.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.common.infrastructure.config.DubboReferenceBeanBuilders;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/**
 * Agentic 域 Dubbo 消费者配置：在微服务 profile 下引入 auth-api Dubbo 接口。
 */
@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.agentic")
public class AgenticDubboInfraConfig implements InfrastructureConfig {

    /**
     * 引入 AuthRpcApi Dubbo 服务。授权读必得数据：失败抛异常走统一错误响应，禁止空值降级误判为无权限/放行。
     *
     * @return ReferenceBean
     */
    @Bean("authApiService")
    public ReferenceBean<AuthRpcApi> authApiService() {
        return DubboReferenceBeanBuilders.ref(AuthRpcApi.class, 1500, 1, "failover");
    }
}
