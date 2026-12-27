package com.drizzlepal.domains.message.infrastructure.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.message.application.service.MessageAppService;
import com.drizzlepal.domains.message.application.service.MessageAppServiceImpl;
import com.drizzlepal.domains.message.domain.port.CommentAuthorPortDomainPort;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/** 消息与评论应用层装配配置。 */
@Configuration
public class MessageAppInfraConfig implements InfrastructureConfig {

    @Bean
    public MessageAppService messageService(
            com.drizzlepal.domains.message.domain.repository.MessageRepositoryDomainRepository messageRepository,
            com.drizzlepal.domains.message.domain.repository.CommentRepositoryDomainRepository commentRepository,
            com.drizzlepal.domains.message.domain.repository.CommentLikeDomainRepository commentLikeRepository,
            CommentAuthorPortDomainPort commentAuthorPort) {
        return new MessageAppServiceImpl(messageRepository, commentRepository, commentLikeRepository,
                commentAuthorPort);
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
