package com.drizzlepal.domains.common.infrastructure.config;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

/**
 * {@link DomainLogger} 端口适配实现：委托 {@link LogUtils} 写入分类日志（操作/审计/常规）， 由日志体系（异步
 * Appender + 按 Marker 拆分文件）落地。由 {@code CommonInfrastructureAutoConfiguration} 以
 * {@code @ConditionalOnMissingBean} 自动装配，各业务域无需重复实现。
 */
public class DomainLoggerAdapter implements DomainLogger {

    @Override
    public void trace(long startMs, String desc, Map<String, Object> params) {
        LogContext.setDomainTraceDesc(desc);
        LogContext.setDomainTraceParams(params);
        LogUtils.trace(startMs);
    }

    @Override
    public void audit(String format, Object... args) {
        LogUtils.audit(format, args);
    }

    @Override
    public void auditEvent(String eventType, Map<String, Object> payload) {
        Map<String, Object> safePayload = payload == null ? new LinkedHashMap<>() : new LinkedHashMap<>(payload);
        safePayload.values().removeIf(Objects::isNull);
        // 补充当前链路 traceId，使审计日志消息中可关联同一请求，便于问题排查
        LogContext.getTraceId().ifPresent(tid -> safePayload.putIfAbsent("traceId", tid));
        LogUtils.audit(eventType, safePayload);
    }

    @Override
    public void debug(String format, Object... args) {
        LogUtils.debug(format, args);
    }

    @Override
    public void info(String format, Object... args) {
        LogUtils.info(format, args);
    }

    @Override
    public void warn(String format, Object... args) {
        LogUtils.warn(format, args);
    }

    @Override
    public void error(String format, Object... args) {
        LogUtils.error(format, args);
    }

    @Override
    public void error(Throwable throwable, String format, Object... args) {
        LogUtils.error(throwable, format, args);
    }

}
