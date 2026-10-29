package com.drizzlepal.domains.risk.infrastructure.controller.response;

import java.util.List;

/**
 * 风险事件分页响应体。
 */
public class RiskEventPageResponse {

    private List<RiskEventResponse> records;

    private long total;

    private int page;

    private int size;

    /** 无参构造。 */
    public RiskEventPageResponse() {}

    /** 全参构造。 */
    public RiskEventPageResponse(List<RiskEventResponse> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<RiskEventResponse> getRecords() {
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
