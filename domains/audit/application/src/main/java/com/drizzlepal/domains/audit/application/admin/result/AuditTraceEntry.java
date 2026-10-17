package com.drizzlepal.domains.audit.application.admin.result;

import java.time.LocalDateTime;

/**
 * 链路视图条目：同一 traceId 下三类审计日志（操作/认证/运行日志）按时间混排的单条摘要。
 */
public record AuditTraceEntry(String origin, LocalDateTime occurredAt, String level, String summary, String detail) { }
