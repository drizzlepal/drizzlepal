package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 地域维度统计行：按（省, 市）聚合的操作/审计/独立 IP/错误计数。
 *
 * <p>auditCount 仅审计仓储填充、operationCount 及其余仅操作仓储填充，由应用层合并。</p>
 */
public class RegionStatDomainValueObj implements DomainValueObject {

    /** 省份名称。 */
    private final String province;

    /** 城市名称。 */
    private final String city;

    /** 操作日志条数。 */
    private final long operationCount;

    /** 审计日志条数。 */
    private final long auditCount;

    /** 独立 IP 数。 */
    private final long uniqueIpCount;

    /** 错误日志条数。 */
    private final long errorCount;

    /**
     * 构造地域维度统计行值对象。
     *
     * @param province       省份名称
     * @param city           城市名称
     * @param operationCount 操作日志条数
     * @param auditCount     审计日志条数
     * @param uniqueIpCount  独立 IP 数
     * @param errorCount     错误日志条数
     */
    public RegionStatDomainValueObj(String province, String city, long operationCount, long auditCount,
            long uniqueIpCount, long errorCount) {
        this.province = province;
        this.city = city;
        this.operationCount = operationCount;
        this.auditCount = auditCount;
        this.uniqueIpCount = uniqueIpCount;
        this.errorCount = errorCount;
    }

    /** 获取省份名称。 */
    public String getProvince() {
        return province;
    }

    /** 获取城市名称。 */
    public String getCity() {
        return city;
    }

    /** 获取操作日志条数。 */
    public long getOperationCount() {
        return operationCount;
    }

    /** 获取审计日志条数。 */
    public long getAuditCount() {
        return auditCount;
    }

    /** 获取独立 IP 数。 */
    public long getUniqueIpCount() {
        return uniqueIpCount;
    }

    /** 获取错误日志条数。 */
    public long getErrorCount() {
        return errorCount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        RegionStatDomainValueObj that = (RegionStatDomainValueObj) o;
        return operationCount == that.operationCount && auditCount == that.auditCount
                && uniqueIpCount == that.uniqueIpCount && errorCount == that.errorCount
                && province.equals(that.province) && city.equals(that.city);
    }

    @Override
    public int hashCode() {
        int result = province.hashCode();
        result = 31 * result + city.hashCode();
        result = 31 * result + Long.hashCode(operationCount);
        result = 31 * result + Long.hashCode(auditCount);
        result = 31 * result + Long.hashCode(uniqueIpCount);
        result = 31 * result + Long.hashCode(errorCount);
        return result;
    }

    @Override
    public String toString() {
        return "RegionStatDomainValueObj{province='" + province + "', city='" + city
                + "', operationCount=" + operationCount + ", auditCount=" + auditCount + ", uniqueIpCount="
                + uniqueIpCount + ", errorCount=" + errorCount + "}";
    }

}
