package com.drizzlepal.domains.audit.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;
import com.drizzlepal.domains.audit.application.service.AuditRetentionAppService;

/**
 * 审计域调度器：每 2 秒批量冲刷缓冲落库；每日 03:30 按保留期物理清理过期日志。
 */
@Component
public class AuditIngestSchedulerInfraConfig implements InfrastructureConfig {

    /**
     * 审计采集应用服务
     */
    private final AuditIngestAppService ingestService;

    /**
     * 保留期清理服务
     */
    private final AuditRetentionAppService retentionService;

    /**
     * 构造审计调度器。
     *
     * @param ingestService    审计采集应用服务
     * @param retentionService 保留期清理服务
     */
    public AuditIngestSchedulerInfraConfig(AuditIngestAppService ingestService,
            AuditRetentionAppService retentionService) {
        this.ingestService = ingestService;
        this.retentionService = retentionService;
    }

    /** 批量冲刷缓冲到仓储（间隔可配置，测试中调大避免与用例显式冲刷并发竞争）。 */
    @Scheduled(fixedDelayString = "${drizzlepal.audit.flush-interval-ms:2000}")
    public void flushPending() {
        int flushed = ingestService.flushPending();
        long dropped = ingestService.droppedSoFar();
        if (flushed > 0 || dropped > 0) {
            LogUtils.debug("审计日志冲刷 flushed={} dropped={}", flushed, dropped);
        }
    }

    /** 保留期到期日志物理清理（操作/认证/运行日志分别为 90/90/30 天）。 */
    @Scheduled(cron = "0 30 3 * * *")
    public void cleanupRetention() {
        long deleted = retentionService.cleanup();
        if (deleted > 0) {
            LogUtils.audit("审计日志保留期清理完成 deleted={}", deleted);
        }
    }
}
