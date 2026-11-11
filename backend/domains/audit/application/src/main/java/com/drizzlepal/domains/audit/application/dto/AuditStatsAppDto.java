package com.drizzlepal.domains.audit.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 审计统计概览：当日（0 点至今）的关键指标。
 */
public class AuditStatsAppDto implements ApplicationDto {

    /** 当日操作日志总量（含成功与失败）。 */
    private long operationTotal;

    /** 当日审计成功次数（审计成功/权限检查通过等）。 */
    private long auditSuccessCount;

    /** 当日审计失败次数（审计失败/锁定/刷新拒绝等认证失败事件）。 */
    private long auditFailCount;

    /** 当日 ERROR 级运行日志数量。 */
    private long runtimeErrorCount;

    /** 无参构造（序列化友好）。 */
    public AuditStatsAppDto() {}

    /**
     * 全参构造。
     *
     * @param operationTotal
     *        当日操作日志总量（含成功与失败）
     * @param auditSuccessCount
     *        当日审计成功次数（审计成功/权限检查通过等）
     * @param auditFailCount
     *        当日审计失败次数（审计失败/锁定/刷新拒绝等认证失败事件）
     * @param runtimeErrorCount
     *        当日 ERROR 级运行日志数量
     */
    public AuditStatsAppDto(long operationTotal, long auditSuccessCount, long auditFailCount, long runtimeErrorCount) {
        this.operationTotal = operationTotal;
        this.auditSuccessCount = auditSuccessCount;
        this.auditFailCount = auditFailCount;
        this.runtimeErrorCount = runtimeErrorCount;
    }

    /** 获取当日操作日志总量。 */
    public long getOperationTotal() {
        return operationTotal;
    }

    /** 获取当日审计成功次数。 */
    public long getAuditSuccessCount() {
        return auditSuccessCount;
    }

    /** 获取当日审计失败次数。 */
    public long getAuditFailCount() {
        return auditFailCount;
    }

    /** 获取当日 ERROR 级运行日志数量。 */
    public long getRuntimeErrorCount() {
        return runtimeErrorCount;
    }
}
