package com.drizzlepal.domains.schedule.infrastructure.controller.response;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 日程标签类别树响应。 */
public class ScheduleTagTreeInfraResult implements InfrastructureResponse {

    /**
     * 类别标识
     */
    private final String id;

    /**
     * 类别名称
     */
    private final String name;

    /**
     * 父类别标识
     */
    private final String parentId;

    /**
     * 排序值
     */
    private final int sort;

    /**
     * 描述
     */
    private final String description;

    /**
     * 子类别列表
     */
    private final List<ScheduleTagTreeInfraResult> children;

    /**
     * 类别下标签列表
     */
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

    /** 获取类别标识。 */
    public String getId() {
        return id;
    }

    /** 获取类别名称。 */
    public String getName() {
        return name;
    }

    /** 获取父类别标识。 */
    public String getParentId() {
        return parentId;
    }

    /** 获取排序值。 */
    public int getSort() {
        return sort;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取子类别列表。 */
    public List<ScheduleTagTreeInfraResult> getChildren() {
        return children;
    }

    /** 获取类别下标签列表。 */
    public List<ScheduleTagInfraResult> getTags() {
        return tags;
    }

}
