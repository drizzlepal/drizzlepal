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

    /**
     * 构造日程标签类别树响应。
     *
     * @param id
     *        类别标识
     * @param name
     *        类别名称
     * @param parentId
     *        父类别标识
     * @param sort
     *        排序值
     * @param description
     *        描述
     * @param children
     *        子类别列表
     * @param tags
     *        类别下标签列表
     */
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
