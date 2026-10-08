package com.drizzlepal.domains.agentic.infrastructure.controller.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** 提供商分页响应。 */
@Schema(description = "提供商分页响应")
public class ProviderPageResponse {

    @Schema(description = "提供商列表")
    private List<ProviderResponse> records;

    @Schema(description = "总记录数")
    private long total;

    @Schema(description = "当前页码")
    private int page;

    @Schema(description = "每页大小")
    private int size;

    public List<ProviderResponse> getRecords() {
        return records;
    }

    public void setRecords(List<ProviderResponse> records) {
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