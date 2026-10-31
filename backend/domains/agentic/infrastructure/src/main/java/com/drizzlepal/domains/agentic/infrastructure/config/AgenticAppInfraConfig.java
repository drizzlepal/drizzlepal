package com.drizzlepal.domains.agentic.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.agentic.domain.repository.ChatMessageRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.domain.repository.ProviderRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.application.port.AgenticAuthorizationAppPort;
import com.drizzlepal.domains.agentic.application.service.ProviderAppService;
import com.drizzlepal.domains.agentic.application.service.ProviderAppServiceImpl;
import com.drizzlepal.domains.agentic.application.service.SessionAppService;
import com.drizzlepal.domains.agentic.application.service.SessionAppServiceImpl;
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
     * @param authorizationPort
     *        授权端口
     * @param domainLogger
     *        领域日志
     * @return 提供商管理服务
     */
    @Bean
    public ProviderAppService providerAdminService(ProviderRepositoryDomainRepository providerRepository,
            AgenticAuthorizationAppPort authorizationPort, DomainLogger domainLogger) {
        return new ProviderAppServiceImpl(providerRepository, authorizationPort, domainLogger);
    }

    /**
     * 会话管理服务。
     *
     * @param sessionRepository
     *        会话仓储
     * @param messageRepository
     *        消息仓储
     * @param authorizationPort
     *        授权端口
     * @param domainLogger
     *        领域日志
     * @return 会话管理服务
     */
    @Bean
    public SessionAppService sessionAdminService(SessionRepositoryDomainRepository sessionRepository,
            ChatMessageRepositoryDomainRepository messageRepository, AgenticAuthorizationAppPort authorizationPort,
            DomainLogger domainLogger) {
        return new SessionAppServiceImpl(sessionRepository, messageRepository, authorizationPort, domainLogger);
    }
}
