package com.drizzlepal.domains.audit.infrastructure.controller.response;

import java.util.List;

/**
 * 运行日志分页响应体。
 */
public class RuntimeLogPageResponse {

    private List<RuntimeLogResponse> records;

    private long total;

    private int page;

    private int size;

    /** 无参构造。 */
    public RuntimeLogPageResponse() {}

    /** 全参构造。 */
    public RuntimeLogPageResponse(List<RuntimeLogResponse> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<RuntimeLogResponse> getRecords() {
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
