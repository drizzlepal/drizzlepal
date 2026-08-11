package com.drizzlepal.domains.schedule.domain.model.valueobject;

/** 标签信息（数据来自标签领域）。 */
public final class TagInfo {

    private final String id;

    private final String name;

    private final String categoryId;

    private final String color;

    private final String description;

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
