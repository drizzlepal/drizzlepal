package com.drizzlepal.domains.audit.application.service;

import java.time.LocalDateTime;

import com.drizzlepal.domains.audit.domain.repository.LoginAuditRecordRepository;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 审计保留期清理服务：按配置保留期物理删除过期日志，由基础设施调度器每日触发。
 */
public class AuditRetentionAppService implements ApplicationService {

    private final OperationAuditRecordRepository operationRepository;

    private final LoginAuditRecordRepository loginRepository;

    private final RuntimeLogRecordRepository runtimeRepository;

    private final int operationDays;

    private final int loginDays;

    private final int runtimeDays;

    /**
     * 构造保留期清理服务。
     *
     * @param operationRepository 操作审计仓储
     * @param loginRepository     认证审计仓储
     * @param runtimeRepository   运行日志仓储
     * @param operationDays       操作日志保留天数
     * @param loginDays           登录日志保留天数
     * @param runtimeDays         运行日志保留天数
     */
    public AuditRetentionAppService(OperationAuditRecordRepository operationRepository,
            LoginAuditRecordRepository loginRepository, RuntimeLogRecordRepository runtimeRepository, int operationDays,
            int loginDays, int runtimeDays) {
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
