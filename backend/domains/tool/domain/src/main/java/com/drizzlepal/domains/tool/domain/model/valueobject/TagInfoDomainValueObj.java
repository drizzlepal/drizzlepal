package com.drizzlepal.domains.tool.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.util.List;

/** 跨域标签数据（供工具聚合装配标签展示）。 */
public final class TagInfoDomainValueObj implements DomainValueObject {

    /** 标识。 */
    private final String id;

    /** 名称。 */
    private final String name;

    /** 所属类别标识列表。 */
    private final List<String> categoryIds;

    /** 颜色。 */
    private final String color;

    /** 描述。 */
    private final String description;

    /**
     * 构造标签信息。
     *
     * @param id
     *        标签标识
     * @param name
     *        标签名
     * @param categoryIds
     *        所属类别标识列表
     * @param color
     *        颜色
     * @param description
     *        描述
     */
    public TagInfoDomainValueObj(String id, String name, List<String> categoryIds, String color, String description) {
        this.id = id;
        this.name = name;
        this.categoryIds = categoryIds == null ? List.of() : List.copyOf(categoryIds);
        this.color = color;
        this.description = description;
    }

    /** 获取标识。 */
    public String getId() {
        return id;
    }

    /** 获取名称。 */
    public String getName() {
        return name;
    }

    /** 获取所属类别标识列表。 */
    public List<String> getCategoryIds() {
        return categoryIds;
    }

    /** 获取颜色。 */
    public String getColor() {
        return color;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

}
