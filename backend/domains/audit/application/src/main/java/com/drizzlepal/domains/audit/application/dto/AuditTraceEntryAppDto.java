package com.drizzlepal.domains.audit.application.dto;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 链路视图条目：同一 traceId 下三类审计日志（操作/认证/运行日志）按时间混排的单条摘要。
 */
public record AuditTraceEntryAppDto(String origin, LocalDateTime occurredAt, String level, String summary,
        String detail) implements ApplicationDto {}
