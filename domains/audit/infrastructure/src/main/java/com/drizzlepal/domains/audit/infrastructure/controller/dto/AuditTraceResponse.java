package com.drizzlepal.domains.audit.infrastructure.controller.dto;

import java.util.List;

import com.drizzlepal.domains.audit.application.admin.result.AuditTraceEntry;

/**
 * 链路视图响应体。
 */
public class AuditTraceResponse {

    private String traceId;

    private List<AuditTraceEntry> entries;

    /** 无参构造。 */
    public AuditTraceResponse() {}

    /** 全参构造。 */
    public AuditTraceResponse(String traceId, List<AuditTraceEntry> entries) {
        this.traceId = traceId;
        this.entries = entries;
    }

    public String getTraceId() {
        return traceId;
    }

    public List<AuditTraceEntry> getEntries() {
        return entries;
    }

}
