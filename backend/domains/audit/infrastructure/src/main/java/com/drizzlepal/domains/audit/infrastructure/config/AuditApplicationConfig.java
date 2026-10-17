package com.drizzlepal.domains.audit.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.drizzlepal.domains.audit.application.admin.AuditLogAdminService;
import com.drizzlepal.domains.audit.application.admin.AuditLogAdminServiceImpl;
import com.drizzlepal.domains.audit.application.authorization.AuditAuthorizationPort;
import com.drizzlepal.domains.audit.application.cleanup.AuditRetentionService;
import com.drizzlepal.domains.audit.application.ingest.AuditIngestBuffer;
import com.drizzlepal.domains.audit.application.ingest.AuditIngestService;
import com.drizzlepal.domains.audit.domain.repository.LoginAuditRecordRepository;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepository;
import com.drizzlepal.domains.audit.infrastructure.audit.RuntimeLogCollectorMount;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

/**
 * audit 域应用装配：采集缓冲/服务、管理端查询服务、保留期清理服务与运行日志挂载器。
 */
@Configuration
@EnableScheduling
public class AuditApplicationConfig extends AbstractInfrastructureConfig {

    /**
     * 采集有界缓冲。
     *
     * @return 缓冲
     */
    @Bean
    public AuditIngestBuffer auditIngestBuffer() {
        return new AuditIngestBuffer();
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
    public AuditIngestService auditIngestService(AuditIngestBuffer buffer,
            OperationAuditRecordRepository operationRepository, LoginAuditRecordRepository loginRepository,
            RuntimeLogRecordRepository runtimeRepository) {
        return new AuditIngestService(buffer, operationRepository, loginRepository, runtimeRepository);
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
    public AuditLogAdminService auditLogAdminService(OperationAuditRecordRepository operationRepository,
            LoginAuditRecordRepository loginRepository, RuntimeLogRecordRepository runtimeRepository,
            AuditAuthorizationPort authorizationPort) {
        return new AuditLogAdminServiceImpl(operationRepository, loginRepository, runtimeRepository, authorizationPort);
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
    public AuditRetentionService auditRetentionService(OperationAuditRecordRepository operationRepository,
            LoginAuditRecordRepository loginRepository, RuntimeLogRecordRepository runtimeRepository,
            @Value("${drizzlepal.audit.retention.operation-days:90}") int operationDays,
            @Value("${drizzlepal.audit.retention.login-days:90}") int loginDays,
            @Value("${drizzlepal.audit.retention.runtime-days:30}") int runtimeDays) {
        return new AuditRetentionService(operationRepository, loginRepository, runtimeRepository, operationDays,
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
    public RuntimeLogCollectorMount runtimeLogCollectorMount(AuditIngestBuffer buffer, Environment environment) {
        return new RuntimeLogCollectorMount(buffer, environment.getProperty("spring.application.name", "drizzlepal"));
    }
}
