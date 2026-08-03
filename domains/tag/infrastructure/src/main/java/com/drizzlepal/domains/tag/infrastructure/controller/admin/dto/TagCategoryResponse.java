package com.drizzlepal.domains.tag.infrastructure.controller.admin.dto;

public class TagCategoryResponse {

    private final String id;
    private final String name;
    private final String parentId;
    private final int sort;
    private final String description;

    public TagCategoryResponse(String id, String name, String parentId, int sort, String description) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getParentId() {
        return parentId;
    }

    public int getSort() {
        return sort;
    }

    public String getDescription() {
        return description;
    }

}
