package com.drizzlepal.domains.auth.application.model;

import java.util.List;

public class DomainApplicationPage<T> {

    private final List<T> records;

    private final long total;

    private final int page;

    private final int size;

    public DomainApplicationPage(List<T> records, long total, int page, int size) {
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
