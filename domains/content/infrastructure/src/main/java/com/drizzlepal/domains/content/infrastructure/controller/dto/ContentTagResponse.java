package com.drizzlepal.domains.content.infrastructure.controller.dto;

/** 内容标签响应。 */
public class ContentTagResponse {

    private final String id;

    private final String name;

    private final String categoryId;

    private final String color;

    public ContentTagResponse(String id, String name, String categoryId, String color) {
        this.id = id;
        this.name = name;
        this.categoryId = categoryId;
        this.color = color;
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

}
