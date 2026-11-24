package com.drizzlepal.domains.audit.infrastructure.config;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;
import com.drizzlepal.domains.audit.application.service.AuditRetentionAppService;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.AuthAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepositoryDomainRepository;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 审计域调度器：每 2 秒批量冲刷缓冲落库；每日 03:30 按保留期物理清理过期日志。
 * 每月 04:00 创建未来分区；每月 05:00 分离过期分区。
 */
@Component
public class AuditIngestSchedulerInfraConfig implements InfrastructureConfig {

    /**
     * 审计摄入应用服务。
     */
    private final AuditIngestAppService ingestService;

    /**
     * 审计保留应用服务。
     */
    private final AuditRetentionAppService retentionService;

    /**
     * 操作审计记录仓储。
     */
    private final OperationAuditRecordRepositoryDomainRepository operationRepository;

    /**
     * 认证审计记录仓储。
     */
    private final AuthAuditRecordRepositoryDomainRepository auditRepository;

    /**
     * 运行日志记录仓储。
     */
    private final RuntimeLogRecordRepositoryDomainRepository runtimeRepository;

    /**
     * 构造函数。
     *
     * @param ingestService      审计摄入应用服务
     * @param retentionService   审计保留应用服务
     * @param operationRepository 操作审计记录仓储
     * @param auditRepository    认证审计记录仓储
     * @param runtimeRepository  运行日志记录仓储
     */
    public AuditIngestSchedulerInfraConfig(AuditIngestAppService ingestService,
            AuditRetentionAppService retentionService,
            OperationAuditRecordRepositoryDomainRepository operationRepository,
            AuthAuditRecordRepositoryDomainRepository auditRepository,
            RuntimeLogRecordRepositoryDomainRepository runtimeRepository) {
        this.ingestService = ingestService;
        this.retentionService = retentionService;
        this.operationRepository = operationRepository;
        this.auditRepository = auditRepository;
        this.runtimeRepository = runtimeRepository;
    }

    /**
     * 批量冲刷缓冲到仓储（间隔可配置，测试中调大避免与用例显式冲刷并发竞争）。
     */
    @Scheduled(fixedDelayString = "${drizzlepal.audit.flush-interval-ms:2000}")
    public void flushPending() {
        int flushed = ingestService.flushPending();
        long dropped = ingestService.droppedSoFar();
        if (flushed > 0 || dropped > 0) {
            LogUtils.debug("审计日志冲刷 flushed={} dropped={}", flushed, dropped);
        }
    }

    /**
     * 保留期到期日志物理清理（操作/认证/运行日志分别为 90/90/30 天）。
     */
    @Scheduled(cron = "0 30 3 * * *")
    public void cleanupRetention() {
        long deleted = retentionService.cleanup();
        if (deleted > 0) {
            LogUtils.audit("审计日志保留期清理完成 deleted={}", deleted);
        }
    }

    /**
     * 每月 1 号 04:00 创建未来 3 个月的分区。
     */
    @Scheduled(cron = "0 0 4 1 * *")
    public void createFuturePartitions() {
        long opCreated = operationRepository.createFuturePartitions(3);
        long auCreated = auditRepository.createFuturePartitions(3);
        long rtCreated = runtimeRepository.createFuturePartitions(3);
        LogUtils.audit("分区表创建未来分区完成: operation={}, audit={}, runtime={}", opCreated, auCreated, rtCreated);
    }

    /**
     * 每月 1 号 05:00 分离过期分区（默认保留 24 个月）。
     */
    @Scheduled(cron = "0 0 5 1 * *")
    public void detachOldPartitions() {
        long opDetached = operationRepository.detachOldPartitions(24);
        long auDetached = auditRepository.detachOldPartitions(24);
        long rtDetached = runtimeRepository.detachOldPartitions(24);
        LogUtils.audit("分区表分离过期分区完成: operation={}, audit={}, runtime={}", opDetached, auDetached, rtDetached);
    }
}