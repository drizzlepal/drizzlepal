package com.drizzlepal.domains.common.domain.repository;

import java.util.List;

public class PageResult<T> {

    /**
     * 当前页数据列表。
     */
    private final List<T> records;

    /**
     * 总记录数。
     */
    private final long total;

    /**
     * 当前页码（从 1 开始）。
     */
    private final int page;

    /**
     * 每页大小。
     */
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

    /**
     * 获取当前页数据列表。
     *
     * @return 当前页数据列表
     */
    public List<T> getRecords() {
        return records;
    }

    /**
     * 获取总记录数。
     *
     * @return 总记录数
     */
    public long getTotal() {
        return total;
    }

    /**
     * 获取当前页码。
     *
     * @return 当前页码（从 1 开始）
     */
    public int getPage() {
        return page;
    }

    /**
     * 获取每页大小。
     *
     * @return 每页大小
     */
    public int getSize() {
        return size;
    }

}
