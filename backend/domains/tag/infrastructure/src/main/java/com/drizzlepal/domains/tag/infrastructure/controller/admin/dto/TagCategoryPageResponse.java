package com.drizzlepal.domains.tag.infrastructure.controller.admin.dto;

import java.util.List;

public class TagCategoryPageResponse {

    private final List<TagCategoryResponse> records;
    private final long total;
    private final int page;
    private final int size;

    /**
     * 构造标签类别分页响应。
     *
     * @param records
     *        标签类别记录列表
     * @param total
     *        总记录数
     * @param page
     *        当前页码
     * @param size
     *        每页大小
     */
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
