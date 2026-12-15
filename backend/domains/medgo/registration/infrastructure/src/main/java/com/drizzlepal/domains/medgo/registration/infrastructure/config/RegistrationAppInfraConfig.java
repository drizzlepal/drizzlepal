package com.drizzlepal.domains.medgo.registration.infrastructure.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAdminAppService;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAdminAppServiceImpl;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAppService;
import com.drizzlepal.domains.medgo.registration.application.service.RegistrationAppServiceImpl;
import com.drizzlepal.domains.medgo.registration.domain.repository.RegistrationOrderRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.registration.domain.port.ShiftBookingPortDomainPort;

/** 挂号应用装配配置。 */
@Configuration
public class RegistrationAppInfraConfig implements InfrastructureConfig {

    @Bean
    public RegistrationAppService registrationService(
            RegistrationOrderRepositoryDomainRepository registrationQueryService,
            ShiftBookingPortDomainPort shiftBookingPort, DomainLogger domainLogger) {
        return new RegistrationAppServiceImpl(registrationQueryService, shiftBookingPort, domainLogger);
    }

    @Bean
    public RegistrationAdminAppService registrationAdminService(
            RegistrationOrderRepositoryDomainRepository registrationOrderRepository,
            ShiftBookingPortDomainPort shiftBookingPort, DomainLogger domainLogger) {
        return new RegistrationAdminAppServiceImpl(registrationOrderRepository, shiftBookingPort, domainLogger);
    }

    /**
     * 权限判定委托：委托 auth 域 RPC 门面判断用户是否拥有指定资源权限。
     *
     * <p>
     * 由 common 自动装配组装为 {@link PermissionChecker} 供切面使用。
     * 单体部署时 {@link AuthRpcApi} 解析为本地实现，微服务部署时由 {@link RegistrationDubboInfraConfig} 注册 Dubbo 引用。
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