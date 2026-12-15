package com.drizzlepal.domains.schedule.infrastructure.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.schedule.application.service.ScheduleAdminAppService;
import com.drizzlepal.domains.schedule.application.service.ScheduleAdminAppServiceImpl;
import com.drizzlepal.domains.schedule.application.service.ScheduleAppService;
import com.drizzlepal.domains.schedule.application.service.ScheduleAppServiceImpl;
import com.drizzlepal.domains.schedule.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.schedule.domain.repository.ScheduleRepositoryDomainRepository;

@Configuration
public class ScheduleAppInfraConfig implements InfrastructureConfig {

    @Bean
    public ScheduleAppService scheduleService(ScheduleRepositoryDomainRepository scheduleRepository,
            DomainLogger domainLogger, TagQueryPortDomainPort tagQueryPort) {
        return new ScheduleAppServiceImpl(scheduleRepository, domainLogger, tagQueryPort);
    }

    @Bean
    public ScheduleAdminAppService scheduleAdminService(ScheduleRepositoryDomainRepository scheduleRepository,
            DomainLogger domainLogger, TagQueryPortDomainPort tagQueryPort) {
        return new ScheduleAdminAppServiceImpl(scheduleRepository, domainLogger, tagQueryPort);
    }

    /**
     * 权限判定委托：委托 auth 域 RPC 门面判断用户是否拥有指定资源权限。
     *
     * <p>
     * 由 common 自动装配组装为 {@link PermissionChecker} 供切面使用。
     * 单体部署时 {@link AuthRpcApi} 解析为本地实现，微服务部署时由 {@link ScheduleDubboInfraConfig} 注册 Dubbo 引用。
     * </p>
     *
     * @param authRpcApi auth 域 RPC 门面
     * @return 权限判定委托
     */
    @Bean
    @ConditionalOnMissingBean(PermissionChecker.PermissionDelegate.class)
    @ConditionalOnBean(AuthRpcApi.class)
    public PermissionChecker.PermissionDelegate permissionDelegate(AuthRpcApi authRpcApi) {
        return (userId, resourceId) -> authRpcApi
                .resolveResourceAccess(new ResolveResourceAccessRpcApiCommand(userId, resourceId)).isGranted();
    }

}
