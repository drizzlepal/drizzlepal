package com.drizzlepal.domains.audit.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.drizzlepal.domains.audit.application.dto.AuditIngestAppDto;
import com.drizzlepal.domains.audit.application.port.AuditAuthorizationAppPort;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;
import com.drizzlepal.domains.audit.application.service.AuditLogAppService;
import com.drizzlepal.domains.audit.application.service.AuditLogAppServiceImpl;
import com.drizzlepal.domains.audit.application.service.AuditRetentionAppService;
import com.drizzlepal.domains.audit.domain.repository.LoginAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepositoryDomainRepository;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

/**
 * audit 域应用装配：采集缓冲/服务、管理端查询服务、保留期清理服务与运行日志挂载器。
 */
@Configuration
@EnableScheduling
public class AuditAppInfraConfig implements InfrastructureConfig {

    /**
     * 采集有界缓冲。
     *
     * @return 缓冲
     */
    @Bean
    public AuditIngestAppDto auditIngestBuffer() {
        return new AuditIngestAppDto();
    }

    /**
     * 审计采集应用服务。
     *
     * @param buffer
     *        采集缓冲
     * @param operationRepository
     *        操作审计仓储
     * @param loginRepository
     *        认证审计仓储
     * @param runtimeRepository
     *        运行日志仓储
     * @return 采集服务
     */
    @Bean
    public AuditIngestAppService auditIngestService(AuditIngestAppDto buffer,
            OperationAuditRecordRepositoryDomainRepository operationRepository,
            LoginAuditRecordRepositoryDomainRepository loginRepository,
            RuntimeLogRecordRepositoryDomainRepository runtimeRepository) {
        return new AuditIngestAppService(buffer, operationRepository, loginRepository, runtimeRepository);
    }

    /**
     * 审计日志管理端查询服务。
     *
     * @param operationRepository
     *        操作审计仓储
     * @param loginRepository
     *        认证审计仓储
     * @param runtimeRepository
     *        运行日志仓储
     * @param authorizationPort
     *        授权端口
     * @return 管理端查询服务
     */
    @Bean
    public AuditLogAppService auditLogAdminService(OperationAuditRecordRepositoryDomainRepository operationRepository,
            LoginAuditRecordRepositoryDomainRepository loginRepository,
            RuntimeLogRecordRepositoryDomainRepository runtimeRepository, AuditAuthorizationAppPort authorizationPort) {
        return new AuditLogAppServiceImpl(operationRepository, loginRepository, runtimeRepository, authorizationPort);
    }

    /**
     * 审计保留期清理服务。
     *
     * @param operationRepository
     *        操作审计仓储
     * @param loginRepository
     *        认证审计仓储
     * @param runtimeRepository
     *        运行日志仓储
     * @param operationDays
     *        操作日志保留天数
     * @param loginDays
     *        登录日志保留天数
     * @param runtimeDays
     *        运行日志保留天数
     * @return 清理服务
     */
    @Bean
    public AuditRetentionAppService auditRetentionService(
            OperationAuditRecordRepositoryDomainRepository operationRepository,
            LoginAuditRecordRepositoryDomainRepository loginRepository,
            RuntimeLogRecordRepositoryDomainRepository runtimeRepository,
            @Value("${drizzlepal.audit.retention.operation-days:90}") int operationDays,
            @Value("${drizzlepal.audit.retention.login-days:90}") int loginDays,
            @Value("${drizzlepal.audit.retention.runtime-days:30}") int runtimeDays) {
        return new AuditRetentionAppService(operationRepository, loginRepository, runtimeRepository, operationDays,
                loginDays, runtimeDays);
    }

    /**
     * 运行日志采集挂载器（应用-缓冲桥接）。
     *
     * @param buffer
     *        采集缓冲
     * @param environment
     *        运行环境（取 spring.application.name）
     * @return 挂载器
     */
    @Bean
    public RuntimeLogCollectorMountInfraConfig runtimeLogCollectorMount(AuditIngestAppDto buffer,
            Environment environment) {
        return new RuntimeLogCollectorMountInfraConfig(buffer,
                environment.getProperty("spring.application.name", "drizzlepal"));
    }
}
