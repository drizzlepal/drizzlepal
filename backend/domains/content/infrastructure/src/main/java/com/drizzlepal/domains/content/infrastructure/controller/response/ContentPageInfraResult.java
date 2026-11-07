package com.drizzlepal.domains.content.infrastructure.controller.response;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 内容分页响应。 */
public class ContentPageInfraResult implements InfrastructureResponse {

    /** 当前页记录。 */
    private final List<ContentInfraResult> records;

    /** 总记录数。 */
    private final long total;

    /** 当前页码。 */
    private final int page;

    /** 每页大小。 */
    private final int size;

    /**
     * 构造 ContentPageInfraResult。
     *
     * @param records
     *        当前页记录
     * @param total
     *        总记录数
     * @param page
     *        当前页码
     * @param size
     *        每页大小
     */
    public ContentPageInfraResult(List<ContentInfraResult> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    /**
     * 获取当前页记录。
     *
     * @return 当前页记录
     */
    public List<ContentInfraResult> getRecords() {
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
     * @return 当前页码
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
