package com.drizzlepal.domains.tag.infrastructure.controller.admin.dto;

import java.time.LocalDateTime;
import java.util.List;

public class TagCategoryTreeNodeResponse {

    private final String id;
    private final String name;
    private final String parentId;
    private final int sort;
    private final String description;
    private final String createdBy;
    private final String updatedBy;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    private final List<TagCategoryTreeNodeResponse> children;

    public TagCategoryTreeNodeResponse(String id, String name, String parentId, int sort, String description,
            String createdBy, String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt,
            List<TagCategoryTreeNodeResponse> children) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.children = children;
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

    public String getCreatedBy() {
        return createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<TagCategoryTreeNodeResponse> getChildren() {
        return children;
    }

}
