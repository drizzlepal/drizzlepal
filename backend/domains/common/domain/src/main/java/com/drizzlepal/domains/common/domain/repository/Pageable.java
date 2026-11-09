package com.drizzlepal.domains.common.domain.repository;

public class Pageable {

    /**
     * 当前页码（从 1 开始）。
     */
    private final int page;

    /**
     * 每页大小。
     */
    private final int size;

    /**
     * 构造分页请求。
     *
     * @param page  当前页码（从 1 开始）
     * @param size  每页大小
     */
    public Pageable(int page, int size) {
        this.page = Math.max(page, 1);
        this.size = Math.max(size, 1);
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

    /**
     * 获取偏移量。
     *
     * @return 偏移量
     */
    public int getOffset() {
        return (page - 1) * size;
    }

}
