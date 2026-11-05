package com.drizzlepal.domains.schedule.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.common.infrastructure.config.DubboReferenceBeanBuilders;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.schedule.infrastructure.dubbo.mock.TagRpcApiMock;
import com.drizzlepal.domains.tag.api.TagRpcApi;

/**
 * schedule 域 Dubbo 消费者配置：授权接口 fail-closed（不配 Mock，失败即拒绝），
 * 标签展示接口在 tag 域不可用时降级为空数据（TagRpcApiMock 兜底）。
 */
@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.schedule")
public class ScheduleDubboInfraConfig implements InfrastructureConfig {

    @Bean("authApiService")
    public ReferenceBean<AuthRpcApi> authApiService() {
        // 授权读必得数据:失败抛异常走统一错误响应,禁止空值降级误判为无权限/放行
        return DubboReferenceBeanBuilders.ref(AuthRpcApi.class, 1500, 1, "failover");
    }

    @Bean("tagApiService")
    public ReferenceBean<TagRpcApi> tagApiService() {
        // 标签展示读可降级:tag 域不可用时返回空集合,不阻塞日程展示主流程
        return DubboReferenceBeanBuilders.ref(TagRpcApi.class, 1500, 2, "failover",
                TagRpcApiMock.class.getName());
    }

}
