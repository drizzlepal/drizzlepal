package com.drizzlepal.domains.tool.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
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
            ToolExecutionAppPort toolExecutionPort, TagQueryPortDomainPort tagQueryPort,
            ToolAuthorizationAppPort toolAuthorizationPort) {
        return new ToolAppServiceImpl(toolRepository, toolExecutionPort, tagQueryPort, toolAuthorizationPort);
    }

    @Bean
    public ToolAdminAppService toolAdminService(ToolRepositoryDomainRepository toolRepository,
            DomainLogger domainLogger, TagQueryPortDomainPort tagQueryPort,
            ToolAuthorizationAppPort toolAuthorizationPort) {
        return new ToolAdminAppServiceImpl(toolRepository, domainLogger, tagQueryPort, toolAuthorizationPort);
    }

}
