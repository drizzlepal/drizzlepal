package com.drizzlepal.domains.audit.infrastructure.controller.response;

import java.util.List;

/**
 * 操作日志分页响应体。
 */
public class OperationLogPageResponse {

    private List<OperationLogResponse> records;

    private long total;

    private int page;

    private int size;

    /** 无参构造。 */
    public OperationLogPageResponse() {}

    /** 全参构造。 */
    public OperationLogPageResponse(List<OperationLogResponse> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<OperationLogResponse> getRecords() {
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
