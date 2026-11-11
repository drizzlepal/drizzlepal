package com.drizzlepal.domains.audit.application.service;

import java.time.LocalDateTime;

import com.drizzlepal.domains.audit.domain.repository.AuthAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 审计保留期清理服务：按配置保留期物理删除过期日志，由基础设施调度器每日触发。
 */
public class AuditRetentionAppService implements ApplicationService {

    /** 操作审计仓储。 */
    private final OperationAuditRecordRepositoryDomainRepository operationRepository;

    /** 审计仓储。 */
    private final AuthAuditRecordRepositoryDomainRepository auditRepository;

    /** 运行日志仓储。 */
    private final RuntimeLogRecordRepositoryDomainRepository runtimeRepository;

    /** 操作日志保留天数。 */
    private final int operationDays;

    /** 审计日志保留天数。 */
    private final int auditDays;

    /** 运行日志保留天数。 */
    private final int runtimeDays;

    /**
     * 构造保留期清理服务。
     *
     * @param operationRepository
     *        操作审计仓储
     * @param auditRepository
     *        审计仓储
     * @param runtimeRepository
     *        运行日志仓储
     * @param operationDays
     *        操作日志保留天数
     * @param auditDays
     *        审计日志保留天数
     * @param runtimeDays
     *        运行日志保留天数
     */
    public AuditRetentionAppService(OperationAuditRecordRepositoryDomainRepository operationRepository,
            AuthAuditRecordRepositoryDomainRepository auditRepository,
            RuntimeLogRecordRepositoryDomainRepository runtimeRepository, int operationDays, int auditDays,
            int runtimeDays) {
        this.operationRepository = operationRepository;
        this.auditRepository = auditRepository;
        this.runtimeRepository = runtimeRepository;
        this.operationDays = operationDays;
        this.auditDays = auditDays;
        this.runtimeDays = runtimeDays;
    }

    /**
     * 执行一次过期日志清理。
     *
     * @return 总删除行数
     */
    public long cleanup() {
        LocalDateTime now = LocalDateTime.now();
        long deleted = operationRepository.deleteOccurredBefore(now.minusDays(operationDays));
        deleted += auditRepository.deleteOccurredBefore(now.minusDays(auditDays));
        deleted += runtimeRepository.deleteOccurredBefore(now.minusDays(runtimeDays));
        return deleted;
    }
}
