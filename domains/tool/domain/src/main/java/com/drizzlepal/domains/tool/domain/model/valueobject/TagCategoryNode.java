package com.drizzlepal.domains.tool.domain.model.valueobject;

import java.util.List;

/** 标签类别树节点（供工具标签树展示）。 */
public final class TagCategoryNode {

    private final String id;

    private final String name;

    private final String parentId;

    private final int sort;

    private final String description;

    private final List<TagCategoryNode> children;

    private final List<TagInfo> tags;

    /**
     * 构造标签类别节点。
     *
     * @param id
     *        类别标识
     * @param name
     *        类别名
     * @param parentId
     *        父类别标识
     * @param sort
     *        排序值
     * @param description
     *        描述
     * @param children
     *        子类别
     * @param tags
     *        该类别下标签
     */
    public TagCategoryNode(String id, String name, String parentId, int sort, String description,
            List<TagCategoryNode> children, List<TagInfo> tags) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
        this.children = children == null ? List.of() : List.copyOf(children);
        this.tags = tags == null ? List.of() : List.copyOf(tags);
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

    public List<TagCategoryNode> getChildren() {
        return children;
    }

    public List<TagInfo> getTags() {
        return tags;
    }

}
