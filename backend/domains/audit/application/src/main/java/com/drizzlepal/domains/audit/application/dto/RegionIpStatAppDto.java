package com.drizzlepal.domains.audit.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 地域 IP 统计行：单个 IP 在指定省份/城市下的操作/审计/错误统计。
 */
public class RegionIpStatAppDto implements ApplicationDto {

    /** IP 地址。 */
    private String ip;

    /** 省份。 */
    private String province;

    /** 城市。 */
    private String city;

    /** 操作次数。 */
    private long operationCount;

    /** 审计次数。 */
    private long auditCount;

    /** 失败操作次数。 */
    private long errorCount;

    /** 最后出现时间。 */
    private String lastOccurredAt;

    /** 无参构造（序列化友好）。 */
    public RegionIpStatAppDto() {}

    /**
     * 全参构造。
     *
     * @param ip             IP 地址
     * @param province       省份
     * @param city           城市
     * @param operationCount 操作次数
     * @param auditCount     审计次数
     * @param errorCount     失败操作次数
     * @param lastOccurredAt 最后出现时间
     */
    public RegionIpStatAppDto(String ip, String province, String city, long operationCount, long auditCount,
            long errorCount, String lastOccurredAt) {
        this.ip = ip;
        this.province = province;
        this.city = city;
        this.operationCount = operationCount;
        this.auditCount = auditCount;
        this.errorCount = errorCount;
        this.lastOccurredAt = lastOccurredAt;
    }

    /** 获取 IP 地址。 */
    public String getIp() {
        return ip;
    }

    /** 获取省份。 */
    public String getProvince() {
        return province;
    }

    /** 获取城市。 */
    public String getCity() {
        return city;
    }

    /** 获取操作次数。 */
    public long getOperationCount() {
        return operationCount;
    }

    /** 获取审计次数。 */
    public long getAuditCount() {
        return auditCount;
    }

    /** 获取失败操作次数。 */
    public long getErrorCount() {
        return errorCount;
    }

    /** 获取最后出现时间。 */
    public String getLastOccurredAt() {
        return lastOccurredAt;
    }

}