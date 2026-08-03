package com.drizzlepal.domains.tag.infrastructure.controller.admin.dto;

import java.util.List;

public class TagPageResponse {

    private final List<TagResponse> records;
    private final long total;
    private final int page;
    private final int size;

    public TagPageResponse(List<TagResponse> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<TagResponse> getRecords() {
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
