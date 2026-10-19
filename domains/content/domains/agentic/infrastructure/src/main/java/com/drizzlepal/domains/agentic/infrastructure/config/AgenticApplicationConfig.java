package com.drizzlepal.domains.agentic.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.agentic.application.admin.ProviderAdminService;
import com.drizzlepal.domains.agentic.application.admin.ProviderAdminServiceImpl;
import com.drizzlepal.domains.agentic.application.admin.SessionAdminService;
import com.drizzlepal.domains.agentic.application.admin.SessionAdminServiceImpl;
import com.drizzlepal.domains.agentic.domain.repository.ChatMessageRepository;
import com.drizzlepal.domains.agentic.domain.repository.ProviderRepository;
import com.drizzlepal.domains.agentic.domain.repository.SessionRepository;
import com.drizzlepal.domains.agentic.application.authorization.AgenticAuthorizationPort;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

/** Agentic 应用服务装配：手工注册应用服务（应用层不使用 {@code @Service}）。 */
@Configuration
public class AgenticApplicationConfig extends AbstractInfrastructureConfig {

    /**
     * 提供商管理服务。
     *
     * @param providerRepository 提供商仓储
     * @param authorizationPort 授权端口
     * @param domainLogger 领域日志
     * @return 提供商管理服务
     */
    @Bean
    public ProviderAdminService providerAdminService(ProviderRepository providerRepository,
            AgenticAuthorizationPort authorizationPort, DomainLogger domainLogger) {
        return new ProviderAdminServiceImpl(providerRepository, authorizationPort, domainLogger);
    }

    /**
     * 会话管理服务。
     *
     * @param sessionRepository 会话仓储
     * @param messageRepository 消息仓储
     * @param authorizationPort 授权端口
     * @param domainLogger 领域日志
     * @return 会话管理服务
     */
    @Bean
    public SessionAdminService sessionAdminService(SessionRepository sessionRepository,
            ChatMessageRepository messageRepository, AgenticAuthorizationPort authorizationPort,
            DomainLogger domainLogger) {
        return new SessionAdminServiceImpl(sessionRepository, messageRepository, authorizationPort,
                domainLogger);
    }
}
