package com.drizzlepal.domains.auth.infrastructure.controller.admin.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "组织分页响应")
public class OrganizationPageResponse {

    @Schema(description = "数据列表")
    private List<OrganizationResponse> records;

    @Schema(description = "总记录数")
    private long total;

    @Schema(description = "当前页码")
    private int page;

    @Schema(description = "每页大小")
    private int size;

    public OrganizationPageResponse() {}

    /**
     * 构造 组织分页响应。
     *
     * @param records
     *        数据列表
     * @param total
     *        总记录数
     * @param page
     *        当前页码
     * @param size
     *        每页大小
     */
    public OrganizationPageResponse(List<OrganizationResponse> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<OrganizationResponse> getRecords() {
        return records;
    }

    public void setRecords(List<OrganizationResponse> records) {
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
