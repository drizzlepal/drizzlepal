package com.drizzlepal.domains.tool.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import com.drizzlepal.domains.tool.application.ToolService;
import com.drizzlepal.domains.tool.application.ToolServiceImpl;
import com.drizzlepal.domains.tool.application.admin.ToolAdminService;
import com.drizzlepal.domains.tool.application.admin.ToolAdminServiceImpl;
import com.drizzlepal.domains.tool.application.authorization.ToolAuthorizationPort;
import com.drizzlepal.domains.tool.application.port.ToolExecutionPort;
import com.drizzlepal.domains.tool.application.query.ToolQuery;
import com.drizzlepal.domains.tool.domain.port.TagQueryPort;
import com.drizzlepal.domains.tool.domain.repository.ToolRepository;

@Configuration
public class ToolApplicationConfig extends AbstractInfrastructureConfig {

    @Bean
    public ToolService toolService(ToolQuery toolQuery, ToolExecutionPort toolExecutionPort,
            TagQueryPort tagQueryPort, ToolAuthorizationPort toolAuthorizationPort) {
        return new ToolServiceImpl(toolQuery, toolExecutionPort, tagQueryPort, toolAuthorizationPort);
    }

    @Bean
    public ToolAdminService toolAdminService(ToolRepository toolRepository, ToolQuery toolQuery,
            DomainLogger domainLogger, TagQueryPort tagQueryPort, ToolAuthorizationPort toolAuthorizationPort) {
        return new ToolAdminServiceImpl(toolRepository, toolQuery, domainLogger, tagQueryPort,
                toolAuthorizationPort);
    }

}
