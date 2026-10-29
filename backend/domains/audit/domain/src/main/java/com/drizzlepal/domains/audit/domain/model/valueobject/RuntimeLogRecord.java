package com.drizzlepal.domains.audit.domain.model.valueobject;

import java.time.LocalDateTime;

/**
 * 运行日志记录：一条 WARNING/ERROR 级别的系统运行日志（带 traceId，可按链路聚合）。
 */
public record RuntimeLogRecord(Long id, LocalDateTime occurredAt, String level, String traceId, String service,
        String logger, String thread, String message, String exception, String deviceId) {}
