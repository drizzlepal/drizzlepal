package com.drizzlepal.domains.tag.application.dto;

import java.time.LocalDateTime;
import java.util.List;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 标签类别树节点（含该类别下的标签列表）。 */
public class TagCategoryTagNodeAppDto implements ApplicationDto {

    /** 类别ID。 */
    private final String id;

    /** 类别名称。 */
    private final String name;

    /** 父类别ID。 */
    private final String parentId;

    /** 排序。 */
    private final int sort;

    /** 描述。 */
    private final String description;

    /** 创建人。 */
    private final String createdBy;

    /** 更新人。 */
    private final String updatedBy;

    /** 创建时间。 */
    private final LocalDateTime createdAt;

    /** 更新时间。 */
    private final LocalDateTime updatedAt;

    /** 是否系统内置。 */
    private final boolean builtIn;

    /** 子节点列表。 */
    private final List<TagCategoryTagNodeAppDto> children;

    /** 标签列表。 */
    private final List<TagAppDto> tags;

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
    public TagCategoryTagNodeAppDto(String id, String name, String parentId, int sort, String description,
            String createdBy, String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt, boolean builtIn,
            List<TagCategoryTagNodeAppDto> children, List<TagAppDto> tags) {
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

    public List<TagCategoryTagNodeAppDto> getChildren() {
        return children;
    }

    public List<TagAppDto> getTags() {
        return tags;
    }

}
