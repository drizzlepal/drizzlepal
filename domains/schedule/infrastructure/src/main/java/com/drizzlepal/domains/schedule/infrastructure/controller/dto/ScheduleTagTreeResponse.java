package com.drizzlepal.domains.schedule.infrastructure.controller.dto;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

/** 日程标签类别树响应。 */
public class ScheduleTagTreeResponse implements InfrastructureResponse {

    private final String id;

    private final String name;

    private final String parentId;

    private final int sort;

    private final String description;

    private final List<ScheduleTagTreeResponse> children;

    private final List<ScheduleTagResponse> tags;

    public ScheduleTagTreeResponse(String id, String name, String parentId, int sort, String description,
            List<ScheduleTagTreeResponse> children, List<ScheduleTagResponse> tags) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
        this.children = children;
        this.tags = tags;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getParentId() {
        return parentId;
    }

    public int getSort() {
        return sort;
    }

    public String getDescription() {
        return description;
    }

    public List<ScheduleTagTreeResponse> getChildren() {
        return children;
    }

    public List<ScheduleTagResponse> getTags() {
        return tags;
    }

}
