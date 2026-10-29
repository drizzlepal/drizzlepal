package com.drizzlepal.domains.tool.infrastructure.controller.response;

import java.util.List;

public class ToolPageResponse {

    private List<ToolResponse> records;

    private long total;

    private int page;

    private int size;

    public ToolPageResponse() {}

    /** 全参构造。 */
    public ToolPageResponse(List<ToolResponse> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<ToolResponse> getRecords() {
        return records;
    }

    public void setRecords(List<ToolResponse> records) {
        this.records = records;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

}
