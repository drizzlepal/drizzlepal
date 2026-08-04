package com.drizzlepal.domains.tag.api.result;

import java.io.Serializable;
import java.util.List;

public class ApiTagCategoryTreeNodeResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String name;
    private final String parentId;
    private final int sort;
    private final String description;
    private final List<ApiTagCategoryTreeNodeResult> children;

    public ApiTagCategoryTreeNodeResult(String id, String name, String parentId, int sort, String description,
            List<ApiTagCategoryTreeNodeResult> children) {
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

    public List<ApiTagCategoryTreeNodeResult> getChildren() {
        return children;
    }

}
