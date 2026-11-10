package com.drizzlepal.commons.logging.sink;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.slf4j.Marker;

import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.LogMarkers;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.audit.api.LogRpcApi;
import com.drizzlepal.domains.audit.api.command.TraceLogRpcApiCommand;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Context;

/**
 * 审计日志输出策略
 *
 */
public class AuditLogOutputStrategy implements LogOutputStrategy {

    /**
     * 模型
     */
    private final String model;

    private final String modelGateway;

    /**
     * 日志服务
     */
    private final LogRpcApi logRpcApi;

    /**
     * 构造函数
     *
     * @param model     模型
     * @param logRpcApi 日志服务
     */
    public AuditLogOutputStrategy(String model, LogRpcApi logRpcApi) {
        this.model = model;
        this.modelGateway = model + ":GATEWAY";
        this.logRpcApi = logRpcApi;
    }

    /**
     * 获取名称
     *
     * @return 名称
     */
    @Override
    public String name() {
        return "AuditLogOutputStrategy";
    }

    /**
     * 初始化
     *
     * @param context 上下文
     */
    @Override
    public void start(Context context) {
        LogUtils.info("审计日志策略初始化 name: {}  model:{}", name(), model);
    }

    public static final String UNKNOW = "未知！";

    /**
     * 输出
     *
     * @param event 日志事件
     */
    @Override
    public void output(ILoggingEvent event) {
        List<Marker> markerList = event.getMarkerList();
        for (Marker marker : markerList) {
            if (LogMarkers.isKnownCategory(marker.getName())) {
                if (LogMarkers.AUDIT.equals(marker)) {
                    //TODO 记录审计日志 logRpcApi.recordAuditLog(..)
                } else if (LogMarkers.TRACE.equals(marker)) {
                    logRpcApi.recordTraceLog(new TraceLogRpcApiCommand(LogContext.getTraceId().get(),
                            LocalDateTime.ofInstant(
                                    Instant.ofEpochMilli(
                                            LogContext.getTraceEndAt().orElseGet(System::currentTimeMillis)),
                                    ZoneId.systemDefault()),
                            LogContext.getUserId().orElseGet(() -> UNKNOW),
                            LogContext.getUsername().orElseGet(() -> UNKNOW),
                            LogContext.getGatewayFlag().get() ? modelGateway : model,
                            LogContext.getInterfaceDesc().orElseGet(() -> "-"), LogContext.getInterfaceCode().get(),
                            LogContext.getHttpPath().get(), LogUtils.toJson(LogContext.getInterfaceParams().get()),
                            LogContext.getResult().orElse(null), LogContext.getErrorCode().orElse(null),
                            LogContext.getRemoteClientIp().get(), LogContext.getUserAgent().orElseGet(() -> UNKNOW),
                            LogContext.getDeviceId().orElseGet(() -> UNKNOW),
                            LogContext.getTraceCostMs().get().intValue()));
                }
                return;
            }
        }
        // TODO 记录系统运行日志 （记录error和warning等级的日志到系统日志表中）logRpcApi.recordSystemLog(..);
    }

}
