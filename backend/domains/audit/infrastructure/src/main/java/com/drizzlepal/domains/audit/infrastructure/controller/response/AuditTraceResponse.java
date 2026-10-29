package com.drizzlepal.domains.audit.infrastructure.controller.response;

import java.util.List;

import com.drizzlepal.domains.audit.application.dto.AuditTraceEntryAppDto;

/**
 * 链路视图响应体。
 */
public class AuditTraceResponse {

    private String traceId;

    private List<AuditTraceEntryAppDto> entries;

    /** 无参构造。 */
    public AuditTraceResponse() {}

    /** 全参构造。 */
    public AuditTraceResponse(String traceId, List<AuditTraceEntryAppDto> entries) {
        this.traceId = traceId;
        this.entries = entries;
    }

    public String getTraceId() {
        return traceId;
    }

    public List<AuditTraceEntryAppDto> getEntries() {
        return entries;
    }

}
