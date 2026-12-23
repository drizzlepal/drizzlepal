package com.drizzlepal.domains.content.infrastructure.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.content.application.port.AnonymousReadGuardAppPort;
import com.drizzlepal.domains.content.application.service.ContentAppService;
import com.drizzlepal.domains.content.application.service.ContentAppServiceImpl;
import com.drizzlepal.domains.content.domain.port.ContentAuthorPortDomainPort;
import com.drizzlepal.domains.content.domain.port.ContentIndexPortDomainPort;
import com.drizzlepal.domains.content.domain.port.ContentObjectStoragePortDomainPort;
import com.drizzlepal.domains.content.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.content.domain.port.TextExtractionPortDomainPort;
import com.drizzlepal.domains.content.domain.repository.ContentAttachmentRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRevisionRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentShareRepositoryDomainRepository;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

@Configuration
public class ContentAppInfraConfig implements InfrastructureConfig {

    @Bean
    public ContentAppService contentService(ContentRepositoryDomainRepository contentRepository,
            ContentRevisionRepositoryDomainRepository revisionRepository,
            ContentAttachmentRepositoryDomainRepository attachmentRepository,
            ContentShareRepositoryDomainRepository shareRepository, TagQueryPortDomainPort tagQueryPort,
            ContentObjectStoragePortDomainPort objectStoragePort, ContentIndexPortDomainPort contentIndexPort,
            TextExtractionPortDomainPort textExtractionPort, AnonymousReadGuardAppPort anonymousReadGuardPort,
            ContentAuthorPortDomainPort contentAuthorPort, DomainLogger domainLogger) {
        return new ContentAppServiceImpl(contentRepository, revisionRepository, attachmentRepository, shareRepository,
                tagQueryPort, objectStoragePort, contentIndexPort, textExtractionPort, anonymousReadGuardPort,
                contentAuthorPort, domainLogger);
    }

    /**
     * 权限判定委托：委托 auth 域 RPC 门面判断用户是否拥有指定资源权限。
     *
     * <p>
     * 由 common 自动装配组装为 {@link PermissionChecker} 供切面使用。
     * 单体部署时 {@link AuthRpcApi} 解析为本地实现，微服务部署时由 {@link ContentDubboInfraConfig} 注册 Dubbo 引用。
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
