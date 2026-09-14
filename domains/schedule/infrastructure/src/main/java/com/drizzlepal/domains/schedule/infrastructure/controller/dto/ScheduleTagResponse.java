package com.drizzlepal.domains.schedule.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

/** 日程标签响应。 */
public class ScheduleTagResponse implements InfrastructureResponse {

    private final String id;

    private final String name;

    private final String categoryId;

    private final String color;

    private final String description;

    /**
     * 构造日程标签响应。
     *
     * @param id
     *        标签标识
     * @param name
     *        标签名称
     * @param categoryId
     *        标签类别标识
     * @param color
     *        颜色
     * @param description
     *        描述
     */
    public ScheduleTagResponse(String id, String name, String categoryId, String color, String description) {
        this.id = id;
        this.name = name;
        this.categoryId = categoryId;
        this.color = color;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public String getColor() {
        return color;
    }

    public String getDescription() {
        return description;
    }

}
