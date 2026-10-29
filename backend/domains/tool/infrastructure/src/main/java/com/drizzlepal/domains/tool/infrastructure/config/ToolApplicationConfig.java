package com.drizzlepal.domains.tool.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.tool.application.port.ToolAuthorizationPort;
import com.drizzlepal.domains.tool.application.port.ToolExecutionPort;
import com.drizzlepal.domains.tool.application.service.ToolAdminService;
import com.drizzlepal.domains.tool.application.service.ToolAdminServiceImpl;
import com.drizzlepal.domains.tool.application.service.ToolService;
import com.drizzlepal.domains.tool.application.service.ToolServiceImpl;
import com.drizzlepal.domains.tool.domain.port.TagQueryPort;
import com.drizzlepal.domains.tool.domain.repository.ToolRepository;

@Configuration
public class ToolApplicationConfig implements InfrastructureConfig {

    @Bean
    public ToolService toolService(ToolRepository toolRepository, ToolExecutionPort toolExecutionPort,
            TagQueryPort tagQueryPort, ToolAuthorizationPort toolAuthorizationPort) {
        return new ToolServiceImpl(toolRepository, toolExecutionPort, tagQueryPort, toolAuthorizationPort);
    }

    @Bean
    public ToolAdminService toolAdminService(ToolRepository toolRepository, DomainLogger domainLogger,
            TagQueryPort tagQueryPort, ToolAuthorizationPort toolAuthorizationPort) {
        return new ToolAdminServiceImpl(toolRepository, domainLogger, tagQueryPort, toolAuthorizationPort);
    }

}
