package com.drizzlepal.domains.tag.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.AuthTagReferenceRpcApi;
import com.drizzlepal.domains.common.infrastructure.config.DubboReferenceBeanBuilders;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.content.api.ContentTagReferenceRpcApi;
import com.drizzlepal.domains.schedule.api.ScheduleTagReferenceRpcApi;
import com.drizzlepal.domains.tool.api.ToolTagReferenceRpcApi;

/**
 * tag 域 Dubbo 消费者配置：授权接口 fail-closed（不配 Mock，失败即拒绝）；
 * 标签引用反查/重映射接口不配 Mock（引用计数与 remap 都是合并/删除标签的关键数据，
 * 失败异常上抛由合并流程终止事务），remap 调用依赖接口幂等语义允许 failover+重试 1 次。
 */
@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.tag")
public class TagDubboInfraConfig implements InfrastructureConfig {

    @Bean("authApiService")
    public ReferenceBean<AuthRpcApi> authApiService() {
        // 授权读必得数据:失败抛异常走统一错误响应,禁止空值降级误判为无权限/放行
        return DubboReferenceBeanBuilders.ref(AuthRpcApi.class, 1500, 1, "failover");
    }

    @Bean("authTagReferenceApiService")
    public ReferenceBean<AuthTagReferenceRpcApi> authTagReferenceApiService() {
        // 引用计数/重映射是合并标签的关键数据:不配 Mock,异常上抛终止合并;接口实现幂等故重试 1 次安全
        return DubboReferenceBeanBuilders.ref(AuthTagReferenceRpcApi.class, 2000, 1, "failover");
    }

    @Bean("contentTagReferenceApiService")
    public ReferenceBean<ContentTagReferenceRpcApi> contentTagReferenceApiService() {
        return DubboReferenceBeanBuilders.ref(ContentTagReferenceRpcApi.class, 2000, 1, "failover");
    }

    @Bean("scheduleTagReferenceApiService")
    public ReferenceBean<ScheduleTagReferenceRpcApi> scheduleTagReferenceApiService() {
        return DubboReferenceBeanBuilders.ref(ScheduleTagReferenceRpcApi.class, 2000, 1, "failover");
    }

    @Bean("toolTagReferenceApiService")
    public ReferenceBean<ToolTagReferenceRpcApi> toolTagReferenceApiService() {
        // 微服务形态下 TagReferenceInfraPort 注入 tool 域引用接口,补齐此前缺失的 Reference 声明
        return DubboReferenceBeanBuilders.ref(ToolTagReferenceRpcApi.class, 2000, 1, "failover");
    }

}
