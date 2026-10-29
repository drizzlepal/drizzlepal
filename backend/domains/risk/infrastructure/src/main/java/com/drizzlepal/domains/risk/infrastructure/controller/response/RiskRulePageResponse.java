package com.drizzlepal.domains.risk.infrastructure.controller.response;

import java.util.List;

/**
 * 风控规则分页响应体。
 */
public class RiskRulePageResponse {

    private List<RiskRuleResponse> records;

    private long total;

    private int page;

    private int size;

    /** 无参构造。 */
    public RiskRulePageResponse() {}

    /** 全参构造。 */
    public RiskRulePageResponse(List<RiskRuleResponse> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<RiskRuleResponse> getRecords() {
        return records;
    }

    public long getTotal() {
        return total;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }
}
