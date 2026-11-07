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

    public Pageable(int page, int size) {
        this.page = Math.max(page, 1);
        this.size = Math.max(size, 1);
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public int getOffset() {
        return (page - 1) * size;
    }

}
