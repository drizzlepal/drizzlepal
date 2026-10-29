package com.drizzlepal.domains.audit.infrastructure.controller.response;

/**
 * 审计概览统计响应体。
 */
public class AuditStatsResponse {

    private long operationTotal;

    private long loginSuccessCount;

    private long loginFailCount;

    private long runtimeErrorCount;

    /** 无参构造。 */
    public AuditStatsResponse() {}

    /** 全参构造。 */
    public AuditStatsResponse(long operationTotal, long loginSuccessCount, long loginFailCount,
            long runtimeErrorCount) {
        this.operationTotal = operationTotal;
        this.loginSuccessCount = loginSuccessCount;
        this.loginFailCount = loginFailCount;
        this.runtimeErrorCount = runtimeErrorCount;
    }

    public long getOperationTotal() {
        return operationTotal;
    }

    public long getLoginSuccessCount() {
        return loginSuccessCount;
    }

    public long getLoginFailCount() {
        return loginFailCount;
    }

    public long getRuntimeErrorCount() {
        return runtimeErrorCount;
    }

}
