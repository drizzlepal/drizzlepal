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

    /** 构造ToolPageInfraResult。 */
    public ToolPageInfraResult() {}

    /** 全参构造。 */
    public ToolPageInfraResult(List<ToolInfraResult> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    /** 获取工具分页记录列表。 */
    public List<ToolInfraResult> getRecords() {
        return records;
    }

    /** 设置工具分页记录列表。 */
    public void setRecords(List<ToolInfraResult> records) {
        this.records = records;
    }

    /** 获取总记录数。 */
    public long getTotal() {
        return total;
    }

    /** 设置总记录数。 */
    public void setTotal(long total) {
        this.total = total;
    }

    /** 获取当前页码。 */
    public int getPage() {
        return page;
    }

    /** 设置当前页码。 */
    public void setPage(int page) {
        this.page = page;
    }

    /** 获取每页大小。 */
    public int getSize() {
        return size;
    }

    /** 设置每页大小。 */
    public void setSize(int size) {
        this.size = size;
    }

}
