package com.drizzlepal.domains.auth.infrastructure.controller.admin.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "资源分页响应")
public class ResourcePageResponse {

    @Schema(description = "数据列表")
    private List<ResourceResponse> records;

    @Schema(description = "总记录数")
    private long total;

    @Schema(description = "当前页码")
    private int page;

    @Schema(description = "每页大小")
    private int size;

    public ResourcePageResponse() {}

    /**
     * 构造 资源分页响应。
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
    public ResourcePageResponse(List<ResourceResponse> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<ResourceResponse> getRecords() {
        return records;
    }

    public void setRecords(List<ResourceResponse> records) {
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
