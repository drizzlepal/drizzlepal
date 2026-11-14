package com.drizzlepal.domains.agentic.infrastructure.config;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.agentic.domain.repository.ProviderRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.domain.repository.SessionRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.application.port.AgenticAuthorizationAppPort;
import com.drizzlepal.domains.agentic.application.service.ProviderAppService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

/** Agentic 应用服务装配测试。 */
class AgenticAppInfraConfigTest {

    @Test
    void providerAdminService_shouldCreateBean() {
        ProviderRepositoryDomainRepository providerRepository = mock(ProviderRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authorizationPort = mock(AgenticAuthorizationAppPort.class);
        DomainLogger domainLogger = mock(DomainLogger.class);

        AgenticAppInfraConfig config = new AgenticAppInfraConfig();

        TestIo.input("config", "AgenticAppInfraConfig");

        ProviderAppService service = config.providerAdminService(providerRepository, authorizationPort, domainLogger);

        TestIo.output("serviceNotNull", service != null);

        assertNotNull(service);
    }

    @Test
    void sessionAdminService_shouldCreateBean() {
        SessionRepositoryDomainRepository sessionRepository = mock(SessionRepositoryDomainRepository.class);
        com.drizzlepal.domains.agentic.domain.repository.ChatMessageRepositoryDomainRepository messageRepository =
                mock(com.drizzlepal.domains.agentic.domain.repository.ChatMessageRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authorizationPort = mock(AgenticAuthorizationAppPort.class);
        DomainLogger domainLogger = mock(DomainLogger.class);

        AgenticAppInfraConfig config = new AgenticAppInfraConfig();

        TestIo.input("config", "AgenticAppInfraConfig");

        com.drizzlepal.domains.agentic.application.service.SessionAppService service =
                config.sessionAdminService(sessionRepository, messageRepository, authorizationPort, domainLogger);

        TestIo.output("serviceNotNull", service != null);

        assertNotNull(service);
    }
}
