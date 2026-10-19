package com.drizzlepal.domains.tag.infrastructure.controller.admin.dto;

import java.util.List;

public class TagPageResponse {

    private final List<TagResponse> records;
    private final long total;
    private final int page;
    private final int size;

    /**
     * 构造标签分页响应。
     *
     * @param records
     *        标签记录列表
     * @param total
     *        总记录数
     * @param page
     *        当前页码
     * @param size
     *        每页大小
     */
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
