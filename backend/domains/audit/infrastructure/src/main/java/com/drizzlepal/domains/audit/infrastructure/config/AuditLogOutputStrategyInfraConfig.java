package com.drizzlepal.domains.audit.infrastructure.config;

import org.slf4j.Marker;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.LogMarkers;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.sink.LogOutputStrategy;
import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenContext;
import com.drizzlepal.domains.audit.api.LogRpcApi;
import com.drizzlepal.domains.audit.api.command.TraceLogRpcApiCommand;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Context;

public class AuditLogOutputStrategyInfraConfig implements InfrastructureConfig, LogOutputStrategy {

    /** 日志RPC接口。 */
    private LogRpcApi logRpcApi;

    /** 构造AuditLogOutputStrategyInfraConfig。 */
    public AuditLogOutputStrategyInfraConfig(LogRpcApi logRpcApi) {
        this.logRpcApi = logRpcApi;
    }

    /** 获取审计日志入库策略名称。 */
    @Override
    public String name() {
        return "AuditLogOutputStrategy";
    }

    /** 初始化审计日志入库策略。 */
    @Override
    public void start(Context context) {
        LogUtils.info("审计日志入库策略初始化 name: {}", name());
    }

    /** 输出日志。 */
    @Override
    public void output(ILoggingEvent event) {
        List<Marker> markerList = event.getMarkerList();
        for (Marker marker : markerList) {
            if (LogMarkers.isKnownCategory(marker.getName())) {
                if (LogMarkers.AUDIT.equals(marker)) {
                    //TODO auditIngestService.enqueueLogin(new LoginAuditAppDto());
                } else if (LogMarkers.TRACE.equals(marker)) {
                    // TODO: 从日志事件构建 OperationAuditAppDto 并入队
                    AccessToken accessToken = TokenContext.get();
                    Instant traceEndInstant = Instant.ofEpochMilli(LogContext.getTraceEndAt().get());
                    LocalDateTime traceEndAt = LocalDateTime.ofInstant(traceEndInstant, ZoneId.systemDefault());
                    logRpcApi.recordTraceLog(new TraceLogRpcApiCommand(LogContext.getTraceId().get(),
                            traceEndAt,
                            accessToken.getUserId(), accessToken.getUsername(), "AUDIT",
                            LogContext.getInterfaceDesc().get(), LogContext.getInterfaceCode().get(),
                            LogContext.getHttpPath().get(), LogUtils.toJson(LogContext.getInterfaceParams().get()),
                            LogContext.getResult().get(), LogContext.getErrorCode().get(),
                            LogContext.getRemoteClientIp().get(), LogContext.getUserAgent().get(),
                            LogContext.getDeviceId().get(), LogContext.getTraceCostMs().get().intValue()));
                }
                return;
            }
        }
        // 记录系统运行日志

    }

}
