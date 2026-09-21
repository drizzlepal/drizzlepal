package com.drizzlepal.domains.content.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

import java.util.List;

/** 内容分页响应。 */
public class ContentPageResponse implements InfrastructureResponse {

    private final List<ContentResponse> records;

    private final long total;

    private final int page;

    private final int size;

    /**
     * 构造 ContentPageResponse。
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
    public ContentPageResponse(List<ContentResponse> records, long total, int page, int size) {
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
    public List<ContentResponse> getRecords() {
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
