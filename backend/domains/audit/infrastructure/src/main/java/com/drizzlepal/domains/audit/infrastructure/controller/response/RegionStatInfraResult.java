package com.drizzlepal.domains.audit.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/**
 * 地域维度统计单行响应体。
 */
public class RegionStatInfraResult implements InfrastructureResponse {

    /**
     * 省份
     */
    private String province;

    /**
     * 城市
     */
    private String city;

    /**
     * 操作次数
     */
    private long operationCount;

    /**
     * 登录次数
     */
    private long loginCount;

    /**
     * 唯一IP数
     */
    private long uniqueIpCount;

    /**
     * 错误次数
     */
    private long errorCount;

    /** 无参构造。 */
    public RegionStatInfraResult() {}

    /** 全参构造。 */
    public RegionStatInfraResult(String province, String city, long operationCount, long loginCount,
            long uniqueIpCount, long errorCount) {
        this.province = province;
        this.city = city;
        this.operationCount = operationCount;
        this.loginCount = loginCount;
        this.uniqueIpCount = uniqueIpCount;
        this.errorCount = errorCount;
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

    /** 获取唯一IP数。 */
    public long getUniqueIpCount() {
        return uniqueIpCount;
    }

    /** 获取错误次数。 */
    public long getErrorCount() {
        return errorCount;
    }
}
