package com.drizzlepal.domains.tag.application.admin.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;
import java.time.LocalDateTime;
import java.util.List;

/** 标签类别树节点（含该类别下的标签列表）。 */
public class TagCategoryTagTreeNode extends AbstractApplicationResult {

    private final String id;

    private final String name;

    private final String parentId;

    private final int sort;

    private final String description;

    private final String createdBy;

    private final String updatedBy;

    private final LocalDateTime createdAt;

    private final LocalDateTime updatedAt;

    private final boolean builtIn;

    private final List<TagCategoryTagTreeNode> children;

    private final List<TagResult> tags;

    /**
     * 构造标签类别树节点（含标签列表）。
     *
     * @param id
     *        类别ID
     * @param name
     *        类别名称
     * @param parentId
     *        父类别ID
     * @param sort
     *        排序
     * @param description
     *        描述
     * @param createdBy
     *        创建人
     * @param updatedBy
     *        更新人
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     * @param builtIn
     *        是否系统内置
     * @param children
     *        子节点列表
     * @param tags
     *        标签列表
     */
    public TagCategoryTagTreeNode(String id, String name, String parentId, int sort, String description,
            String createdBy, String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt, boolean builtIn,
            List<TagCategoryTagTreeNode> children, List<TagResult> tags) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.builtIn = builtIn;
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

    public boolean isBuiltIn() {
        return builtIn;
    }

    public List<TagCategoryTagTreeNode> getChildren() {
        return children;
    }

    public List<TagResult> getTags() {
        return tags;
    }

}
