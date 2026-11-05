package com.drizzlepal.domains.audit.infrastructure.config;

import org.slf4j.Marker;
import java.util.List;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogMarkers;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.sink.LogOutputStrategy;
import com.drizzlepal.domains.audit.application.dto.LoginAuditAppDto;
import com.drizzlepal.domains.audit.application.dto.OperationAuditAppDto;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Context;

@Component
public class AuditLogOutputStrategyInfraConfig implements InfrastructureConfig, LogOutputStrategy {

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

                //TODO auditIngestService.enqueueOperation(new OperationAuditAppDto());
            }
        });
    }

}
