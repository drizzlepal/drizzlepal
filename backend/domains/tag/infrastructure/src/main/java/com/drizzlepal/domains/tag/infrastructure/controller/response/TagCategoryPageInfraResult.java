package com.drizzlepal.domains.tag.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

public class TagCategoryPageInfraResult implements InfrastructureResponse {

    /**
     * 标签类别记录列表。
     */
    private final List<TagCategoryInfraResult> records;
    /**
     * 总记录数。
     */
    private final long total;
    /**
     * 当前页码。
     */
    private final int page;
    /**
     * 每页大小。
     */
    private final int size;

    /**
     * 构造标签类别分页响应。
     *
     * @param records
     *        标签类别记录列表
     * @param total
     *        总记录数
     * @param page
     *        当前页码
     * @param size
     *        每页大小
     */
    public TagCategoryPageInfraResult(List<TagCategoryInfraResult> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    /** 获取标签类别记录列表。 */
    public List<TagCategoryInfraResult> getRecords() {
        return records;
    }

    /** 获取总记录数。 */
    public long getTotal() {
        return total;
    }

    /** 获取当前页码。 */
    public int getPage() {
        return page;
    }

    /** 获取每页大小。 */
    public int getSize() {
        return size;
    }

}
