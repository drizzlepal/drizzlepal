package com.drizzlepal.domains.audit.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

import com.drizzlepal.domains.audit.application.dto.AuditTraceEntryAppDto;

/**
 * 链路视图响应体。
 */
public class AuditTraceInfraResult implements InfrastructureResponse {

    /**
     * 链路追踪标识
     */
    private String traceId;

    /**
     * 链路条目列表
     */
    private List<AuditTraceEntryAppDto> entries;

    /** 无参构造。 */
    public AuditTraceInfraResult() {}

    /** 全参构造。 */
    public AuditTraceInfraResult(String traceId, List<AuditTraceEntryAppDto> entries) {
        this.traceId = traceId;
        this.entries = entries;
    }

    /** 获取链路追踪标识。 */
    public String getTraceId() {
        return traceId;
    }

    /** 获取链路条目列表。 */
    public List<AuditTraceEntryAppDto> getEntries() {
        return entries;
    }

}
