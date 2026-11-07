package com.drizzlepal.domains.audit.application.service;

import java.time.LocalDateTime;

import com.drizzlepal.domains.audit.domain.repository.LoginAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 审计保留期清理服务：按配置保留期物理删除过期日志，由基础设施调度器每日触发。
 */
public class AuditRetentionAppService implements ApplicationService {

    /** 操作审计仓储。 */
    private final OperationAuditRecordRepositoryDomainRepository operationRepository;

    /** 认证审计仓储。 */
    private final LoginAuditRecordRepositoryDomainRepository loginRepository;

    /** 运行日志仓储。 */
    private final RuntimeLogRecordRepositoryDomainRepository runtimeRepository;

    /** 操作日志保留天数。 */
    private final int operationDays;

    /** 登录日志保留天数。 */
    private final int loginDays;

    /** 运行日志保留天数。 */
    private final int runtimeDays;

    /**
     * 构造保留期清理服务。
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
     */
    public AuditRetentionAppService(OperationAuditRecordRepositoryDomainRepository operationRepository,
            LoginAuditRecordRepositoryDomainRepository loginRepository,
            RuntimeLogRecordRepositoryDomainRepository runtimeRepository, int operationDays, int loginDays,
            int runtimeDays) {
        this.operationRepository = operationRepository;
        this.loginRepository = loginRepository;
        this.runtimeRepository = runtimeRepository;
        this.operationDays = operationDays;
        this.loginDays = loginDays;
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
        deleted += loginRepository.deleteOccurredBefore(now.minusDays(loginDays));
        deleted += runtimeRepository.deleteOccurredBefore(now.minusDays(runtimeDays));
        return deleted;
    }
}
