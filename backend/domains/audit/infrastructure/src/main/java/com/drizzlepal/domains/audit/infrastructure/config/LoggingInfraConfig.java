package com.drizzlepal.domains.audit.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.audit.api.LogRpcApi;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/**
 * Logging Infrastructure Configuration
 */
@Configuration
public class LoggingInfraConfig implements InfrastructureConfig {

    /**
     * Audit Log Output Strategy Infrastructure Configuration
     * 
     * @param logRpcApi Log RPC API
     * @return AuditLogOutputStrategyInfraConfig
     */
    @Bean
    public AuditLogOutputStrategyInfraConfig auditLogOutputStrategyInfraConfig(LogRpcApi logRpcApi) {
        return new AuditLogOutputStrategyInfraConfig(logRpcApi);
    }

}
