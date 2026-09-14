package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 标签信息（数据来自标签领域）。 */
public final class TagInfo extends AbstractDomainValueObject {

    private final String id;

    private final String name;

    private final String categoryId;

    private final String color;

    private final String description;

    /**
     * 构造标签信息值对象。
     *
     * @param id
     *        标签ID
     * @param name
     *        标签名称
     * @param categoryId
     *        所属类别ID
     * @param color
     *        标签颜色
     * @param description
     *        标签描述
     */
    public TagInfo(String id, String name, String categoryId, String color, String description) {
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
