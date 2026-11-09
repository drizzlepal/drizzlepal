package com.drizzlepal.domains.audit.infrastructure.controller.response;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/**
 * 地域维度统计响应体（近 N 天，按操作次数倒序）。
 */
public class AuditRegionStatsInfraResult implements InfrastructureResponse {

    /**
     * 地域统计列表
     */
    private List<RegionStatInfraResult> stats;

    /** 无参构造。 */
    public AuditRegionStatsInfraResult() {}

    /** 全参构造。 */
    public AuditRegionStatsInfraResult(List<RegionStatInfraResult> stats) {
        this.stats = stats;
    }

    /** 获取地域统计列表。 */
    public List<RegionStatInfraResult> getStats() {
        return stats;
    }
}
