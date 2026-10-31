package com.drizzlepal.domains.schedule.infrastructure.controller.response;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 日程标签类别树响应。 */
public class ScheduleTagTreeInfraResult implements InfrastructureResponse {

    private final String id;

    private final String name;

    private final String parentId;

    private final int sort;

    private final String description;

    private final List<ScheduleTagTreeInfraResult> children;

    private final List<ScheduleTagInfraResult> tags;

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
    public ScheduleTagTreeInfraResult(String id, String name, String parentId, int sort, String description,
            List<ScheduleTagTreeInfraResult> children, List<ScheduleTagInfraResult> tags) {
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

    public List<ScheduleTagTreeInfraResult> getChildren() {
        return children;
    }

    public List<ScheduleTagInfraResult> getTags() {
        return tags;
    }

}
