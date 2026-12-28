package com.drizzlepal.domains.tool.infrastructure.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.tool.application.port.ToolAuthorizationAppPort;
import com.drizzlepal.domains.tool.application.port.ToolExecutionAppPort;
import com.drizzlepal.domains.tool.application.service.ToolAdminAppService;
import com.drizzlepal.domains.tool.application.service.ToolAdminAppServiceImpl;
import com.drizzlepal.domains.tool.application.service.ToolAppService;
import com.drizzlepal.domains.tool.application.service.ToolAppServiceImpl;
import com.drizzlepal.domains.tool.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.tool.domain.repository.ToolRepositoryDomainRepository;

@ComponentScan(basePackages = "com.drizzlepal.domains.tool.infrastructure.port")
@Configuration
public class ToolAppInfraConfig implements InfrastructureConfig {

    @Bean
    public ToolAppService toolService(ToolRepositoryDomainRepository toolRepository,
            ToolExecutionAppPort toolExecutionPort, TagQueryPortDomainPort tagQueryPort) {
        return new ToolAppServiceImpl(toolRepository, toolExecutionPort, tagQueryPort);
    }

    @Bean
    public ToolAdminAppService toolAdminService(ToolRepositoryDomainRepository toolRepository,
            DomainLogger domainLogger, TagQueryPortDomainPort tagQueryPort,
            ToolAuthorizationAppPort toolAuthorizationPort,
            BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard) {
        return new ToolAdminAppServiceImpl(toolRepository, domainLogger, tagQueryPort, toolAuthorizationPort,
                builtInEntityDeleteGuard);
    }

    /**
     * 权限判定委托：委托 auth 域 RPC 门面判断用户是否拥有指定资源权限。
     *
     * <p>
     * 由 common 自动装配组装为 {@link PermissionChecker} 供切面使用。
     * 单体部署时 {@link AuthRpcApi} 解析为本地实现，微服务部署时由 {@link ToolDubboInfraConfig} 注册 Dubbo 引用。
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
