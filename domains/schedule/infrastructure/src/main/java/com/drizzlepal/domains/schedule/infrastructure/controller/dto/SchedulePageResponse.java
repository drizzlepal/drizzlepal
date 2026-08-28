package com.drizzlepal.domains.schedule.infrastructure.controller.dto;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

public class SchedulePageResponse implements InfrastructureResponse {

    private final List<ScheduleResponse> records;

    private final long total;

    private final int page;

    private final int size;

    public SchedulePageResponse(List<ScheduleResponse> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<ScheduleResponse> getRecords() {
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
