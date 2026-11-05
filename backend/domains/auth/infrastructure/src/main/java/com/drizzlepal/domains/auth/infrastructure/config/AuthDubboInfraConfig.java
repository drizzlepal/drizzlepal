package com.drizzlepal.domains.auth.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.audit.api.TraceLogRpcApi;
import com.drizzlepal.domains.auth.infrastructure.dubbo.mock.TagRpcApiMock;
import com.drizzlepal.domains.auth.infrastructure.dubbo.mock.TraceLogRpcApiMock;
import com.drizzlepal.domains.common.infrastructure.config.DubboReferenceBeanBuilders;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.tag.api.TagRpcApi;

/**
 * auth 域 Dubbo 消费者配置：标签展示接口可降级（TagRpcApiMock 兜底）；
 * 认证审计上报为 failsafe 无关紧要调用（TraceLogRpcApiMock 丢弃事件并告警），审计不可用不影响登录主流程。
 */
@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.auth")
public class AuthDubboInfraConfig implements InfrastructureConfig {

    @Bean("tagApiService")
    public ReferenceBean<TagRpcApi> tagApiService() {
        // 标签展示读可降级:tag 域不可用时返回空集合,不阻塞认证主流程
        return DubboReferenceBeanBuilders.ref(TagRpcApi.class, 1500, 2, "failover",
                TagRpcApiMock.class.getName());
    }

    @Bean("traceLogApiService")
    public ReferenceBean<TraceLogRpcApi> traceLogApiService() {
        // 审计上报无关紧要:failsafe 失败即放弃,Mock 丢弃事件并告警,不影响登录主流程
        return DubboReferenceBeanBuilders.ref(TraceLogRpcApi.class, 2000, 0, "failsafe",
                TraceLogRpcApiMock.class.getName());
    }

}
