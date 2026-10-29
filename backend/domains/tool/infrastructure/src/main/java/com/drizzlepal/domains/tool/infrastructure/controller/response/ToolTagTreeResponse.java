package com.drizzlepal.domains.tool.infrastructure.controller.response;

import java.util.List;

public class ToolTagTreeResponse {

    private String id;

    private String name;

    private String parentId;

    private int sort;

    private String description;

    private List<ToolTagTreeResponse> children;

    private List<ToolTagResponse> tags;

    public ToolTagTreeResponse() {}

    /** 全参构造。 */
    public ToolTagTreeResponse(String id, String name, String parentId, int sort, String description,
            List<ToolTagTreeResponse> children, List<ToolTagResponse> tags) {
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

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getParentId() {
        return parentId;
    }

    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    public int getSort() {
        return sort;
    }

    public void setSort(int sort) {
        this.sort = sort;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<ToolTagTreeResponse> getChildren() {
        return children;
    }

    public void setChildren(List<ToolTagTreeResponse> children) {
        this.children = children;
    }

    public List<ToolTagResponse> getTags() {
        return tags;
    }

    public void setTags(List<ToolTagResponse> tags) {
        this.tags = tags;
    }

}
