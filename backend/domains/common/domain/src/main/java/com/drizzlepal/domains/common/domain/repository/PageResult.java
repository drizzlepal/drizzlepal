package com.drizzlepal.domains.common.domain.repository;

import java.util.List;

public class PageResult<T> {

    private final List<T> records;

    private final long total;

    private final int page;

    private final int size;

    /**
     * 构造分页结果。
     *
     * @param records
     *        当前页数据列表
     * @param total
     *        总记录数
     * @param page
     *        当前页码（从 1 开始）
     * @param size
     *        每页大小
     */
    public PageResult(List<T> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<T> getRecords() {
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
