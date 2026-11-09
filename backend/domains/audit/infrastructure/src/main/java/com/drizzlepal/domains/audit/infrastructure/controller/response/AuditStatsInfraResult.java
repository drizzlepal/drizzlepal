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
     * 登录成功次数
     */
    private long loginSuccessCount;

    /**
     * 登录失败次数
     */
    private long loginFailCount;

    /**
     * 运行错误次数
     */
    private long runtimeErrorCount;

    /** 无参构造。 */
    public AuditStatsInfraResult() {}

    /** 全参构造。 */
    public AuditStatsInfraResult(long operationTotal, long loginSuccessCount, long loginFailCount,
            long runtimeErrorCount) {
        this.operationTotal = operationTotal;
        this.loginSuccessCount = loginSuccessCount;
        this.loginFailCount = loginFailCount;
        this.runtimeErrorCount = runtimeErrorCount;
    }

    /** 获取操作日志总数。 */
    public long getOperationTotal() {
        return operationTotal;
    }

    /** 获取登录成功次数。 */
    public long getLoginSuccessCount() {
        return loginSuccessCount;
    }

    /** 获取登录失败次数。 */
    public long getLoginFailCount() {
        return loginFailCount;
    }

    /** 获取运行错误次数。 */
    public long getRuntimeErrorCount() {
        return runtimeErrorCount;
    }

}
