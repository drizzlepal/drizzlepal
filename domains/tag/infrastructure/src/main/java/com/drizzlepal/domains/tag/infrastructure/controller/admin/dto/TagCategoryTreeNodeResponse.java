package com.drizzlepal.domains.tag.infrastructure.controller.admin.dto;

import java.util.List;

public class TagCategoryTreeNodeResponse {

    private final String id;
    private final String name;
    private final String parentId;
    private final int sort;
    private final String description;
    private final List<TagCategoryTreeNodeResponse> children;

    public TagCategoryTreeNodeResponse(String id, String name, String parentId, int sort, String description,
            List<TagCategoryTreeNodeResponse> children) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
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

    public List<TagCategoryTreeNodeResponse> getChildren() {
        return children;
    }

}
