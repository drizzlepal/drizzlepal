package com.drizzlepal.domains.tag.infrastructure.controller.admin.dto;

import java.util.List;

public class TagCategoryPageResponse {

    private final List<TagCategoryResponse> records;
    private final long total;
    private final int page;
    private final int size;

    public TagCategoryPageResponse(List<TagCategoryResponse> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<TagCategoryResponse> getRecords() {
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
