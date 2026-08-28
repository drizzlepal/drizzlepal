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

}
