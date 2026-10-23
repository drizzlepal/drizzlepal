package com.drizzlepal.domains.workflow.infrastructure.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import com.drizzlepal.domains.workflow.application.WorkflowDefinitionAdminService;
import com.drizzlepal.domains.workflow.application.WorkflowDefinitionAdminServiceImpl;
import com.drizzlepal.domains.workflow.domain.repository.WorkflowDefinitionRepository;
import com.drizzlepal.domains.workflow.domain.service.WorkflowGraphValidator;
import com.drizzlepal.domains.workflow.infrastructure.config.properties.WorkflowProperties;

/** 工作流应用配置。 */
@Configuration
@EnableConfigurationProperties(WorkflowProperties.class)
public class WorkflowApplicationConfig extends AbstractInfrastructureConfig {

    @Bean
    public WorkflowGraphValidator workflowGraphValidator() {
        return new WorkflowGraphValidator();
    }

    @Bean
    public WorkflowDefinitionAdminService workflowDefinitionAdminService(
            WorkflowDefinitionRepository workflowDefinitionRepository, DomainLogger domainLogger,
            WorkflowGraphValidator validator) {
        return new WorkflowDefinitionAdminServiceImpl(workflowDefinitionRepository, domainLogger, validator);
    }

}