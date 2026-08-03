package com.drizzlepal.domains.tag.application.admin.result;

import java.util.List;

public class TagCategoryTreeNode {

    private final String id;
    private final String name;
    private final String parentId;
    private final int sort;
    private final String description;
    private final List<TagCategoryTreeNode> children;

    public TagCategoryTreeNode(String id, String name, String parentId, int sort, String description,
            List<TagCategoryTreeNode> children) {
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

    public List<TagCategoryTreeNode> getChildren() {
        return children;
    }

}
