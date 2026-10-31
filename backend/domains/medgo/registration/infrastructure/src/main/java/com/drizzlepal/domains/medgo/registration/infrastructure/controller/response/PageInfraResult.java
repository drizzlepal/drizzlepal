package com.drizzlepal.domains.medgo.registration.infrastructure.controller.response;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 通用分页响应。 */
public class PageInfraResult<T> implements InfrastructureResponse {

    private final List<T> records;

    private final long total;

    private final int page;

    private final int size;

    /**
     * 构造分页响应。
     *
     * @param records
     *        当前页数据
     * @param total
     *        总记录数
     * @param page
     *        页码
     * @param size
     *        每页大小
     */
    public PageInfraResult(List<T> records, long total, int page, int size) {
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