package com.drizzlepal.domains.schedule.infrastructure.controller.response;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

public class SchedulePageInfraResult implements InfrastructureResponse {

    /**
     * 日程记录列表
     */
    private final List<ScheduleInfraResult> records;

    /**
     * 总记录数
     */
    private final long total;

    /**
     * 当前页码
     */
    private final int page;

    /**
     * 每页数量
     */
    private final int size;

    /**
     * 构造日程分页响应。
     *
     * @param records
     *        日程记录列表
     * @param total
     *        总记录数
     * @param page
     *        当前页码
     * @param size
     *        每页数量
     */
    public SchedulePageInfraResult(List<ScheduleInfraResult> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    /** 获取日程记录列表。 */
    public List<ScheduleInfraResult> getRecords() {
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

    /** 获取每页数量。 */
    public int getSize() {
        return size;
    }

}
