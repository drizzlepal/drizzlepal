package com.drizzlepal.domains.audit.infrastructure.audit;

import java.time.LocalDateTime;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.UnsynchronizedAppenderBase;

import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.domains.audit.application.ingest.AuditIngestBuffer;
import com.drizzlepal.domains.audit.application.ingest.RuntimeLogEvent;

/**
 * 运行日志采集 Appender：只捕 WARNING/ERROR 级别事件并带 traceId 入缓冲，由域内调度器批量落库。
 */
public class RuntimeLogCollectorAppender extends UnsynchronizedAppenderBase<ILoggingEvent> {

    private static final int MAX_EXCEPTION_LENGTH = 8192;

    private final AuditIngestBuffer buffer;

    private final String serviceName;

    /**
     * 构造运行日志采集 Appender。
     *
     * @param buffer
     *        采集有界缓冲
     * @param serviceName
     *        当前服务标识（spring.application.name）
     */
    public RuntimeLogCollectorAppender(AuditIngestBuffer buffer, String serviceName) {
        this.buffer = buffer;
        this.serviceName = serviceName;
    }

    @Override
    protected void append(ILoggingEvent event) {
        if (event.getLevel() != Level.WARN && event.getLevel() != Level.ERROR) {
            return;
        }
        try {
            buffer.enqueueRuntime(
                    new RuntimeLogEvent(LocalDateTime.ofInstant(event.getInstant(), java.time.ZoneId.systemDefault()),
                            event.getLevel().toString(), event.getMDCPropertyMap().get(TraceId.KEY), serviceName,
                            event.getLoggerName(), event.getThreadName(), event.getFormattedMessage(),
                            formatThrowable(event.getThrowableProxy()),
                            event.getMDCPropertyMap().get("deviceId")));
        } catch (RuntimeException exception) {
            // 采集链路自身异常不允许污染业务日志
        }
    }

    private String formatThrowable(IThrowableProxy throwableProxy) {
        if (throwableProxy == null) {
            return null;
        }
        String stackTrace = ThrowableProxyUtil.asString(throwableProxy);
        // 堆栈畸形超长时截断入库，避免单行超限
        return stackTrace.length() > MAX_EXCEPTION_LENGTH
                ? stackTrace.substring(0, MAX_EXCEPTION_LENGTH) + "..."
                : stackTrace;
    }
}
