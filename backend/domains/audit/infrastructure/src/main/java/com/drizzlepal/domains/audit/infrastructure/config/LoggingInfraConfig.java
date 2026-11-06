package com.drizzlepal.domains.audit.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

@Configuration
public class LoggingInfraConfig implements InfrastructureConfig {

    @Bean
    public AuditLogOutputStrategyInfraConfig auditLogOutputStrategyInfraConfig(
            AuditIngestAppService auditIngestService) {
        return new AuditLogOutputStrategyInfraConfig(auditIngestService);
    }

}
