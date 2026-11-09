package com.drizzlepal.domains.content.domain.model.valueobject;

import java.util.List;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 标签信息（数据来自标签领域）。标签可同时属于多个类别。 */
public final class TagInfoDomainValueObj extends AbstractDomainValueObject {

    /**
     * 标签标识
     */
    private final String id;

    /**
     * 标签名称
     */
    private final String name;

    /**
     * 所属类别标识列表（可同时属于多个类别）
     */
    private final List<String> categoryIds;

    /**
     * 标签颜色
     */
    private final String color;

    /**
     * 标签描述
     */
    private final String description;

    /**
     * 构造标签信息。
     *
     * @param id
     *        标签标识
     * @param name
     *        标签名称
     * @param categoryIds
     *        所属类别标识列表（可同时属于多个类别）
     * @param color
     *        标签颜色
     * @param description
     *        标签描述
     */
    public TagInfoDomainValueObj(String id, String name, List<String> categoryIds, String color, String description) {
        this.id = id;
        this.name = name;
        this.categoryIds = categoryIds == null ? List.of() : List.copyOf(categoryIds);
        this.color = color;
        this.description = description;
    }

    /** 获取标签标识。 */
    public String getId() {
        return id;
    }

    /** 获取标签名称。 */
    public String getName() {
        return name;
    }

    /** 获取所属类别标识列表。 */
    public List<String> getCategoryIds() {
        return categoryIds;
    }

    /** 获取标签颜色。 */
    public String getColor() {
        return color;
    }

    /** 获取标签描述。 */
    public String getDescription() {
        return description;
    }

}
