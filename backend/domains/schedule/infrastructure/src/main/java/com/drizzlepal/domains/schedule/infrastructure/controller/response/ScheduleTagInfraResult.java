package com.drizzlepal.domains.schedule.infrastructure.controller.response;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 日程标签响应。标签可同时属于多个类别。 */
public class ScheduleTagInfraResult implements InfrastructureResponse {

    /**
     * 标签标识
     */
    private final String id;

    /**
     * 标签名称
     */
    private final String name;

    /**
     * 标签所属类别标识列表（可同时属于多个类别）
     */
    private final List<String> categoryIds;

    /**
     * 颜色
     */
    private final String color;

    /**
     * 描述
     */
    private final String description;

    /**
     * 构造日程标签响应。
     *
     * @param id
     *        标签标识
     * @param name
     *        标签名称
     * @param categoryIds
     *        标签所属类别标识列表（可同时属于多个类别）
     * @param color
     *        颜色
     * @param description
     *        描述
     */
    public ScheduleTagInfraResult(String id, String name, List<String> categoryIds, String color, String description) {
        this.id = id;
        this.name = name;
        this.categoryIds = categoryIds == null ? List.of() : List.copyOf(categoryIds);
        this.color = color;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<String> getCategoryIds() {
        return categoryIds;
    }

    public String getColor() {
        return color;
    }

    public String getDescription() {
        return description;
    }

}
