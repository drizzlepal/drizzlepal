package com.drizzlepal.domains.audit.infrastructure.config;

import org.slf4j.Marker;
import java.util.List;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.LogMarkers;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.sink.LogOutputStrategy;
import com.drizzlepal.domains.audit.application.dto.OperationAuditAppDto;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Context;

public class AuditLogOutputStrategyInfraConfig implements InfrastructureConfig, LogOutputStrategy {

    /**
     * 审计入库应用服务
     */
    private final AuditIngestAppService auditIngestService;

    public AuditLogOutputStrategyInfraConfig(AuditIngestAppService auditIngestService) {
        this.auditIngestService = auditIngestService;
    }

    @Override
    public String name() {
        return "AuditLogOutputStrategy";
    }

    @Override
    public void start(Context context) {
        LogUtils.info("审计日志入库策略初始化 name: {}", name());
    }

    @Override
    public void output(ILoggingEvent event) {
        List<Marker> markerList = event.getMarkerList();
        markerList.forEach(marker -> {
            if (LogMarkers.AUDIT.equals(marker)) {
                //TODO auditIngestService.enqueueLogin(new LoginAuditAppDto());
            } else if (LogMarkers.TRACE.equals(marker)) {
                //         new OperationAuditAppDto("String id", LogContext.getTraceId().get(), LocalDateTime occurredAt, String userId, String username,
                // String module, String action, String method, String path, String targetType, String targetId,
                // String paramsDigest, String result, String errorCode, String clientIp, String userAgent, String deviceId,
                // int costMs)
                // TODO: 从日志事件构建 OperationAuditAppDto 并入队
            }
        });
    }

}
