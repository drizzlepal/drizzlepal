package com.drizzlepal.domains.content.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

import java.util.List;

public class ContentPageResponse implements InfrastructureResponse {

    private final List<ContentResponse> records;

    private final long total;

    private final int page;

    private final int size;

    public ContentPageResponse(List<ContentResponse> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<ContentResponse> getRecords() {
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
