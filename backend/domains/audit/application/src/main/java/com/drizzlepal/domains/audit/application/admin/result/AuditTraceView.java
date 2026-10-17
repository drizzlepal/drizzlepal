package com.drizzlepal.domains.audit.application.admin.result;

import java.util.List;

/**
 * 链路视图：按 traceId 聚合的操作/认证/运行日志事件（occurredAt 正序）。
 */
public record AuditTraceView(String traceId, List<AuditTraceEntry> entries) { }
