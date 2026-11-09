package com.drizzlepal.domains.audit.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 地域维度统计行：操作/登录/独立 IP/错误计数（由操作与登录两仓储结果合并而成）。
 */
public class RegionStatAppDto implements ApplicationDto {

    /** 省份（解析时可能为空）。 */
    private String province;

    /** 城市。 */
    private String city;

    /** 操作次数。 */
    private long operationCount;

    /** 登录次数。 */
    private long loginCount;

    /** 独立 IP 数。 */
    private long uniqueIpCount;

    /** 失败操作次数。 */
    private long errorCount;

    /** 无参构造（序列化友好）。 */
    public RegionStatAppDto() {}

    /**
     * 全参构造。
     *
     * @param province
     *        省份（解析时可能为空）
     * @param city
     *        城市
     * @param operationCount
     *        操作次数
     * @param loginCount
     *        登录次数
     * @param uniqueIpCount
     *        独立 IP 数
     * @param errorCount
     *        失败操作次数
     */
    public RegionStatAppDto(String province, String city, long operationCount, long loginCount, long uniqueIpCount,
            long errorCount) {
        this.province = province;
        this.city = city;
        this.operationCount = operationCount;
        this.loginCount = loginCount;
        this.uniqueIpCount = uniqueIpCount;
        this.errorCount = errorCount;
    }

    /** 累加登录次数（应用层合并登录仓储结果用）。 */
    public void addLoginCount(long loginCount) {
        this.loginCount += loginCount;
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

    /** 获取登录次数。 */
    public long getLoginCount() {
        return loginCount;
    }

    /** 获取独立 IP 数。 */
    public long getUniqueIpCount() {
        return uniqueIpCount;
    }

    /** 获取失败操作次数。 */
    public long getErrorCount() {
        return errorCount;
    }
}
