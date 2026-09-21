package com.drizzlepal.domains.tag.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;

/** 标签聚合。 */
public class Tag extends AbstractAuditableAggregate {

    private final TagId id;

    private String name;

    private TagCategoryId categoryId;

    private String color;

    private String description;

    /**
     * 系统内置标记：内置标签禁止删除且主键不可变
     */
    private boolean builtIn;

    /**
     * 构造标签聚合。
     *
     * @param id
     *        标签标识
     * @param name
     *        名称
     * @param categoryId
     *        所属类别标识
     * @param color
     *        颜色
     * @param description
     *        描述
     */
    public Tag(TagId id, String name, TagCategoryId categoryId, String color, String description) {
        this.id = id;
        this.name = name;
        this.categoryId = categoryId;
        this.color = color;
        this.description = description;
    }

    public TagId getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public TagCategoryId getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(TagCategoryId categoryId) {
        this.categoryId = categoryId;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

}
