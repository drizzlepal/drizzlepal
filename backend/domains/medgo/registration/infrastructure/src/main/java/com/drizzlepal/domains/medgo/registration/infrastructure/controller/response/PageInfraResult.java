package com.drizzlepal.domains.medgo.registration.infrastructure.controller.response;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 通用分页响应。 */
public class PageInfraResult<T> implements InfrastructureResponse {

    /**
     * 当前页数据
     */
    private final List<T> records;

    /**
     * 总记录数
     */
    private final long total;

    /**
     * 页码
     */
    private final int page;

    /**
     * 每页大小
     */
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

    /** 获取当前页数据。 */
    public List<T> getRecords() {
        return records;
    }

    /** 获取总记录数。 */
    public long getTotal() {
        return total;
    }

    /** 获取页码。 */
    public int getPage() {
        return page;
    }

    /** 获取每页大小。 */
    public int getSize() {
        return size;
    }

}