package com.drizzlepal.domains.audit.application.ingest;

import java.time.LocalDateTime;

/**
 * 运行日志事件应用入参：由运行日志采集 Appender 构造，主键由数据库生成。
 */
public record RuntimeLogEvent(LocalDateTime occurredAt, String level, String traceId, String service, String logger,
        String thread, String message, String exception, String deviceId) {}
