package com.drizzlepal.domains.port.infrastructure.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.common.application.port.TransactionPort;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.port.application.port.PortTypeRegistryAppPort;
import com.drizzlepal.domains.port.application.service.PortAppService;
import com.drizzlepal.domains.port.application.service.PortAppServiceImpl;
import com.drizzlepal.domains.port.domain.repository.PortRepositoryDomainRepository;

/** 端口应用装配配置。 */
@Configuration
public class PortAppInfraConfig implements InfrastructureConfig {

    /**
     * 装配端口应用服务（供 Controller 注入）。
     *
     * @param portRepository
     *        端口仓储
     * @param portTypeRegistry
     *        端口类型注册表端口
     * @param transactionPort
     *        事务端口
     * @return 端口应用服务
     */
    @Bean
    public PortAppService portAppService(PortRepositoryDomainRepository portRepository,
            PortTypeRegistryAppPort portTypeRegistry, TransactionPort transactionPort) {
        return new PortAppServiceImpl(portRepository, portTypeRegistry, transactionPort);
    }

    /**
     * 权限判定委托：委托 auth 域 RPC 门面判断用户是否拥有指定资源权限。
     *
     * <p>
     * 由 common 自动装配组装为 {@link PermissionChecker} 供切面使用。
     * 单体部署时 {@link AuthRpcApi} 解析为本地实现，微服务部署时需在 Dubbo 配置中注册 AuthRpcApi 引用。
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
