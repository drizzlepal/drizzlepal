package com.drizzlepal.domains.tag.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;
import java.util.List;

public class TagCategoryTreeNodeInfraResult implements InfrastructureResponse {

    /**
     * 类别ID。
     */
    private final String id;
    /**
     * 类别名称。
     */
    private final String name;
    /**
     * 父类别ID。
     */
    private final String parentId;
    /**
     * 排序序号。
     */
    private final int sort;
    /**
     * 类别描述。
     */
    private final String description;
    /**
     * 创建人。
     */
    private final String createdBy;
    /**
     * 更新人。
     */
    private final String updatedBy;
    /**
     * 创建时间。
     */
    private final LocalDateTime createdAt;
    /**
     * 更新时间。
     */
    private final LocalDateTime updatedAt;
    /**
     * 是否系统内置。
     */
    private final boolean builtIn;
    /**
     * 子节点列表。
     */
    private final List<TagCategoryTreeNodeInfraResult> children;

    /**
     * 构造标签类别树节点响应。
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
     */
    public TagCategoryTreeNodeInfraResult(String id, String name, String parentId, int sort, String description,
            String createdBy, String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt, boolean builtIn,
            List<TagCategoryTreeNodeInfraResult> children) {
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
    }

    /** 获取类别ID。 */
    public String getId() {
        return id;
    }

    /** 获取类别名称。 */
    public String getName() {
        return name;
    }

    /** 获取父类别ID。 */
    public String getParentId() {
        return parentId;
    }

    /** 获取排序序号。 */
    public int getSort() {
        return sort;
    }

    /** 获取类别描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 获取更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** 是否是否系统内置。 */
    public boolean isBuiltIn() {
        return builtIn;
    }

    /** 获取子节点列表。 */
    public List<TagCategoryTreeNodeInfraResult> getChildren() {
        return children;
    }

}
