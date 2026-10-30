package com.drizzlepal.domains.audit.infrastructure.controller.response;
import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

import com.drizzlepal.domains.audit.application.dto.AuditTraceEntryAppDto;

/**
 * 链路视图响应体。
 */
public  class AuditTraceInfraResult implements InfrastructureResponse {

    private String traceId;

    private List<AuditTraceEntryAppDto> entries;

    /** 无参构造。 */
    public AuditTraceInfraResult () {}

    /** 全参构造。 */
    public AuditTraceInfraResult (String traceId, List<AuditTraceEntryAppDto> entries) {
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
