package com.drizzlepal.domains.agentic.infrastructure.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.domains.agentic.domain.repository.ChatMessageRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.domain.repository.ProviderRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.application.service.ProviderAppService;
import com.drizzlepal.domains.agentic.application.service.ProviderAppServiceImpl;
import com.drizzlepal.domains.agentic.application.service.SessionAppService;
import com.drizzlepal.domains.agentic.application.service.SessionAppServiceImpl;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/** Agentic 应用服务装配：手工注册应用服务（应用层不使用 {@code @Service}）。 */
@Configuration
public class AgenticAppInfraConfig implements InfrastructureConfig {

    /**
     * 提供商管理服务。
     *
     * @param providerRepository
     *        提供商仓储
     * @param domainLogger
     *        领域日志
     * @return 提供商管理服务
     */
    @Bean
    public ProviderAppService providerAdminService(ProviderRepositoryDomainRepository providerRepository,
            DomainLogger domainLogger) {
        return new ProviderAppServiceImpl(providerRepository, domainLogger);
    }

    /**
     * 会话管理服务。
     *
     * @param sessionRepository
     *        会话仓储
     * @param messageRepository
     *        消息仓储
     * @param domainLogger
     *        领域日志
     * @return 会话管理服务
     */
    @Bean
    public SessionAppService sessionAdminService(SessionRepositoryDomainRepository sessionRepository,
            ChatMessageRepositoryDomainRepository messageRepository, DomainLogger domainLogger) {
        return new SessionAppServiceImpl(sessionRepository, messageRepository, domainLogger);
    }

    /**
     * 权限判定委托：委托 auth 域 RPC 门面判断用户是否拥有指定资源权限。
     *
     * <p>
     * 由 common 自动装配组装为 {@link PermissionChecker} 供切面使用。
     * 单体部署时 {@link AuthRpcApi} 解析为本地实现，微服务部署时由 {@link AgenticDubboInfraConfig} 注册 Dubbo 引用。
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