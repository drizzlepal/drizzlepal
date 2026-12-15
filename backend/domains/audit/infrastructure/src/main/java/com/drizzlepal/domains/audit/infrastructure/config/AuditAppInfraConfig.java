package com.drizzlepal.domains.audit.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.audit.application.dto.AuditIngestAppDto;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;
import com.drizzlepal.domains.audit.application.service.TraceLogAppService;
import com.drizzlepal.domains.audit.application.service.TraceLogAppServiceImpl;
import com.drizzlepal.domains.audit.application.service.AuditRetentionAppService;
import com.drizzlepal.domains.audit.domain.repository.AuthAuditRecordRepositoryDomainRepository;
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
     * @param buffer              采集缓冲
     * @param operationRepository 操作审计仓储
     * @param auditRepository     审计仓储
     * @param runtimeRepository   运行日志仓储
     * @return 采集服务
     */
    @Bean
    public AuditIngestAppService auditIngestService(AuditIngestAppDto buffer,
            OperationAuditRecordRepositoryDomainRepository operationRepository,
            AuthAuditRecordRepositoryDomainRepository auditRepository,
            RuntimeLogRecordRepositoryDomainRepository runtimeRepository) {
        return new AuditIngestAppService(buffer, operationRepository, auditRepository, runtimeRepository);
    }

    /**
     * 审计日志管理端查询服务。
     *
     * @param operationRepository 操作审计仓储
     * @param auditRepository     审计仓储
     * @param runtimeRepository   运行日志仓储
     * @param authorizationPort   授权端口
     * @return 管理端查询服务
     */
    @Bean
    public TraceLogAppService traceLogAdminService(OperationAuditRecordRepositoryDomainRepository operationRepository,
            AuthAuditRecordRepositoryDomainRepository auditRepository,
            RuntimeLogRecordRepositoryDomainRepository runtimeRepository) {
        return new TraceLogAppServiceImpl(operationRepository, auditRepository, runtimeRepository);
    }

    /**
     * 审计保留期清理服务。
     *
     * @param operationRepository 操作审计仓储
     * @param auditRepository     审计仓储
     * @param runtimeRepository   运行日志仓储
     * @param operationDays       操作日志保留天数
     * @param auditDays           审计日志保留天数
     * @param runtimeDays         运行日志保留天数
     * @return 清理服务
     */
    @Bean
    public AuditRetentionAppService auditRetentionService(
            OperationAuditRecordRepositoryDomainRepository operationRepository,
            AuthAuditRecordRepositoryDomainRepository auditRepository,
            RuntimeLogRecordRepositoryDomainRepository runtimeRepository,
            @Value("${drizzlepal.audit.retention.operation-days:90}") int operationDays,
            @Value("${drizzlepal.audit.retention.login-days:90}") int auditDays,
            @Value("${drizzlepal.audit.retention.runtime-days:30}") int runtimeDays) {
        return new AuditRetentionAppService(operationRepository, auditRepository, runtimeRepository, operationDays,
                auditDays, runtimeDays);
    }

    /**
     * 权限判定委托：委托 auth 域 RPC 门面判断用户是否拥有指定资源权限。
     *
     * <p>
     * 由 common 自动装配组装为 {@link PermissionChecker} 供切面使用。
     * 单体部署时 {@link AuthRpcApi} 解析为本地实现，微服务部署时需在 Dubbo 配置中注册 AuthRpcApi 引用。
     * </p>
     *
     * @param authRpcApi auth 域 RPC 门面
     * @return 权限判定委托
     */
    @Bean
    @ConditionalOnMissingBean(PermissionChecker.PermissionDelegate.class)
    @ConditionalOnBean(AuthRpcApi.class)
    public PermissionChecker.PermissionDelegate permissionDelegate(AuthRpcApi authRpcApi) {
        return (userId, resourceId) -> authRpcApi
                .resolveResourceAccess(new ResolveResourceAccessRpcApiCommand(userId, resourceId)).isGranted();
    }

}
