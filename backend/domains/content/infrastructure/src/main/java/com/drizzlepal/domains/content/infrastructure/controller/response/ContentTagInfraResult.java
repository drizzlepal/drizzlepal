package com.drizzlepal.domains.content.infrastructure.controller.response;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 内容标签响应。标签可同时属于多个类别。 */
public class ContentTagInfraResult implements InfrastructureResponse {

    /** 标签 ID。 */
    private final String id;

    /** 标签名称。 */
    private final String name;

    /** 所属类别 ID 列表（可同时属于多个类别）。 */
    private final List<String> categoryIds;

    /** 标签颜色。 */
    private final String color;

    /** 标签描述。 */
    private final String description;

    /**
     * 构造 ContentTagInfraResult。
     *
     * @param id
     *        标签 ID
     * @param name
     *        标签名称
     * @param categoryIds
     *        所属类别 ID 列表（可同时属于多个类别）
     * @param color
     *        标签颜色
     * @param description
     *        标签描述
     */
    public ContentTagInfraResult(String id, String name, List<String> categoryIds, String color, String description) {
        this.id = id;
        this.name = name;
        this.categoryIds = categoryIds == null ? List.of() : List.copyOf(categoryIds);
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
     * 获取所属类别 ID 列表。
     *
     * @return 所属类别 ID 列表
     */
    public List<String> getCategoryIds() {
        return categoryIds;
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
