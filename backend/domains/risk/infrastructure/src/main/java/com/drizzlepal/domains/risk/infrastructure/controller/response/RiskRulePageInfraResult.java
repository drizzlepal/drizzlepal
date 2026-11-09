package com.drizzlepal.domains.risk.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

/**
 * 风控规则分页响应体。
 */
public class RiskRulePageInfraResult implements InfrastructureResponse {

    /**
     * 风控规则记录列表。
     */
    private List<RiskRuleInfraResult> records;

    /**
     * 总记录数。
     */
    private long total;

    /**
     * 当前页码。
     */
    private int page;

    /**
     * 每页数量。
     */
    private int size;

    /** 无参构造。 */
    public RiskRulePageInfraResult() {}

    /** 全参构造。 */
    public RiskRulePageInfraResult(List<RiskRuleInfraResult> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    /** 获取风控规则记录列表。 */
    public List<RiskRuleInfraResult> getRecords() {
        return records;
    }

    /** 获取总记录数。 */
    public long getTotal() {
        return total;
    }

    /** 获取当前页码。 */
    public int getPage() {
        return page;
    }

    /** 获取每页数量。 */
    public int getSize() {
        return size;
    }
}
