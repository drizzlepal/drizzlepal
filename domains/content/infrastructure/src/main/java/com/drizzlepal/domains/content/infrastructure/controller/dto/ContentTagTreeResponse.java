package com.drizzlepal.domains.content.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

import java.util.List;

/** 内容标签类别树响应。 */
public class ContentTagTreeResponse implements InfrastructureResponse {

    private final String id;

    private final String name;

    private final String parentId;

    private final int sort;

    private final String description;

    private final List<ContentTagTreeResponse> children;

    private final List<ContentTagResponse> tags;

    public ContentTagTreeResponse(String id, String name, String parentId, int sort, String description,
            List<ContentTagTreeResponse> children, List<ContentTagResponse> tags) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
        this.children = children;
        this.tags = tags;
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

    public List<ContentTagTreeResponse> getChildren() {
        return children;
    }

    public List<ContentTagResponse> getTags() {
        return tags;
    }

}
