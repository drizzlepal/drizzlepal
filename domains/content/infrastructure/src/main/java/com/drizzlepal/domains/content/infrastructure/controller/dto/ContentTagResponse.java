package com.drizzlepal.domains.content.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

/** 内容标签响应。 */
public class ContentTagResponse implements InfrastructureResponse {

    private final String id;

    private final String name;

    private final String categoryId;

    private final String color;

    private final String description;

    /**
     * 构造 ContentTagResponse。
     *
     * @param id
     *        标签 ID
     * @param name
     *        标签名称
     * @param categoryId
     *        所属类别 ID
     * @param color
     *        标签颜色
     * @param description
     *        标签描述
     */
    public ContentTagResponse(String id, String name, String categoryId, String color, String description) {
        this.id = id;
        this.name = name;
        this.categoryId = categoryId;
        this.color = color;
        this.description = description;
    }

    /**
     * 获取标签 ID。
     *
     * @return 标签 ID
     */
    public String getId() {
        return id;
    }

    /**
     * 获取标签名称。
     *
     * @return 标签名称
     */
    public String getName() {
        return name;
    }

    /**
     * 获取所属类别 ID。
     *
     * @return 所属类别 ID
     */
    public String getCategoryId() {
        return categoryId;
    }

    /**
     * 获取标签颜色。
     *
     * @return 标签颜色
     */
    public String getColor() {
        return color;
    }

    /**
     * 获取标签描述。
     *
     * @return 标签描述
     */
    public String getDescription() {
        return description;
    }

}
