package com.drizzlepal.domains.audit.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 链路视图：按 traceId 聚合的操作/认证/运行日志事件（occurredAt 正序）。
 */
@AllArgsConstructor
@Data
public class AuditTraceViewAppDto implements ApplicationDto {

    /**
     * 链路追踪 ID，用于聚合同一链路下的审计条目
     */
    String traceId;

    /**
     * 链路下的审计条目列表，按 occurredAt 正序排列
     */
    List<AuditTraceEntryAppDto> entries;

}
