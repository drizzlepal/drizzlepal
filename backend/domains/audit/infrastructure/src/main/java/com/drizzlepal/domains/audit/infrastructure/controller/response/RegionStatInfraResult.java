package com.drizzlepal.domains.audit.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/**
 * 地域维度统计单行响应体。
 */
public class RegionStatInfraResult implements InfrastructureResponse {

    private String province;

    private String city;

    private long operationCount;

    private long loginCount;

    private long uniqueIpCount;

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

    public String getProvince() {
        return province;
    }

    public String getCity() {
        return city;
    }

    public long getOperationCount() {
        return operationCount;
    }

    public long getLoginCount() {
        return loginCount;
    }

    public long getUniqueIpCount() {
        return uniqueIpCount;
    }

    public long getErrorCount() {
        return errorCount;
    }
}
