package com.drizzlepal.domains.tool.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

public class ToolPageInfraResult implements InfrastructureResponse {

    /** 工具分页记录列表。 */
    private List<ToolInfraResult> records;

    /** 总记录数。 */
    private long total;

    /** 当前页码。 */
    private int page;

    /** 每页大小。 */
    private int size;

    public ToolPageInfraResult() {}

    /** 全参构造。 */
    public ToolPageInfraResult(List<ToolInfraResult> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<ToolInfraResult> getRecords() {
        return records;
    }

    public void setRecords(List<ToolInfraResult> records) {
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
