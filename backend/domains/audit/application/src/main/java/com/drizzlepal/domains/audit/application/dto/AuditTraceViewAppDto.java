package com.drizzlepal.domains.audit.application.dto;

import java.util.List;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 链路视图：按 traceId 聚合的操作/认证/运行日志事件（occurredAt 正序）。
 */
public record AuditTraceViewAppDto(String traceId, List<AuditTraceEntryAppDto> entries)  implements ApplicationDto {}
