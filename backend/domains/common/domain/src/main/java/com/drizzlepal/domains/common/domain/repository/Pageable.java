package com.drizzlepal.domains.common.domain.repository;

public class Pageable {

    private final int page;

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
