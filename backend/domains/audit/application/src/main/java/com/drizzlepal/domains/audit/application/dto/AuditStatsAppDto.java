package com.drizzlepal.domains.audit.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 审计统计概览：当日（0 点至今）的关键指标。
 */
public class AuditStatsAppDto implements ApplicationDto {

    /** 当日操作日志总量（含成功与失败）。 */
    private long operationTotal;

    /** 当日登录成功次数。 */
    private long loginSuccessCount;

    /** 当日登录失败次数。 */
    private long loginFailCount;

    /** 当日 ERROR 级运行日志数量。 */
    private long runtimeErrorCount;

    /** 无参构造（序列化友好）。 */
    public AuditStatsAppDto() {}

    /**
     * 全参构造。
     *
     * @param operationTotal
     *        当日操作日志总量（含成功与失败）
     * @param loginSuccessCount
     *        当日登录成功次数
     * @param loginFailCount
     *        当日登录失败次数（含锁定/刷新拒绝之外的失败事件）
     * @param runtimeErrorCount
     *        当日 ERROR 级运行日志数量
     */
    public AuditStatsAppDto(long operationTotal, long loginSuccessCount, long loginFailCount, long runtimeErrorCount) {
        this.operationTotal = operationTotal;
        this.loginSuccessCount = loginSuccessCount;
        this.loginFailCount = loginFailCount;
        this.runtimeErrorCount = runtimeErrorCount;
    }

    /** 获取当日操作日志总量。 */
    public long getOperationTotal() {
        return operationTotal;
    }

    /** 获取当日登录成功次数。 */
    public long getLoginSuccessCount() {
        return loginSuccessCount;
    }

    /** 获取当日登录失败次数。 */
    public long getLoginFailCount() {
        return loginFailCount;
    }

    /** 获取当日 ERROR 级运行日志数量。 */
    public long getRuntimeErrorCount() {
        return runtimeErrorCount;
    }
}
