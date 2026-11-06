package com.drizzlepal.domains.audit.application.dto;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 链路视图条目：同一 traceId 下三类审计日志（操作/认证/运行日志）按时间混排的单条摘要。
 */
@AllArgsConstructor
@Data
public class AuditTraceEntryAppDto implements ApplicationDto {

    /**
     * 条目来源：操作审计/认证审计/运行日志三类之一
     */
    String origin;

    /**
     * 事件发生时间
     */
    LocalDateTime occurredAt;

    /**
     * 日志级别（INFO/WARN/ERROR 等）
     */
    String level;

    /**
     * 条目摘要描述
     */
    String summary;

    /**
     * 条目详细内容
     */
    String detail;

}
