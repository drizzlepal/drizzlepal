package com.drizzlepal.domains.audit.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/**
 * 审计概览统计响应体。
 */
public class AuditStatsInfraResult implements InfrastructureResponse {

    /**
     * 操作日志总数
     */
    private long operationTotal;

    /**
     * 审计成功次数
     */
    private long auditSuccessCount;

    /**
     * 审计失败次数
     */
    private long auditFailCount;

    /**
     * 运行错误次数
     */
    private long runtimeErrorCount;

    /** 无参构造。 */
    public AuditStatsInfraResult() {}

    /** 全参构造。 */
    public AuditStatsInfraResult(long operationTotal, long auditSuccessCount, long auditFailCount,
            long runtimeErrorCount) {
        this.operationTotal = operationTotal;
        this.auditSuccessCount = auditSuccessCount;
        this.auditFailCount = auditFailCount;
        this.runtimeErrorCount = runtimeErrorCount;
    }

    /** 获取操作日志总数。 */
    public long getOperationTotal() {
        return operationTotal;
    }

    /** 获取审计成功次数。 */
    public long getAuditSuccessCount() {
        return auditSuccessCount;
    }

    /** 获取审计失败次数。 */
    public long getAuditFailCount() {
        return auditFailCount;
    }

    /** 获取运行错误次数。 */
    public long getRuntimeErrorCount() {
        return runtimeErrorCount;
    }

}
