package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatusDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class OrganizationNodeAppDto implements ApplicationDto {

    /**
     * 组织ID
     */
    private final String id;

    /**
     * 组织名称
     */
    private final String name;

    /**
     * 父组织ID
     */
    private final String parentId;

    /**
     * 排序值
     */
    private final Integer sort;

    /**
     * 组织状态
     */
    private final OrganizationStatusDomainEnum status;

    /**
     * 描述
     */
    private final String description;

    /**
     * 标签ID列表
     */
    private final List<String> tagIds;

    /**
     * 创建时间
     */
    private final LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private final LocalDateTime updatedAt;

    /**
     * 创建人
     */
    private final String createdBy;

    /**
     * 更新人
     */
    private final String updatedBy;

    /**
     * 子节点列表
     */
    private final List<OrganizationNodeAppDto> children;

    /**
     * 构造组织树节点。
     *
     * @param id
     *        组织ID
     * @param name
     *        组织名称
     * @param parentId
     *        父组织ID
     * @param sort
     *        排序值
     * @param status
     *        组织状态
     * @param description
     *        描述
     * @param tagIds
     *        标签ID列表
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     * @param createdBy
     *        创建人
     * @param updatedBy
     *        更新人
     * @param children
     *        子节点列表
     */
    public OrganizationNodeAppDto(String id, String name, String parentId, Integer sort,
            OrganizationStatusDomainEnum status, String description, List<String> tagIds, LocalDateTime createdAt,
            LocalDateTime updatedAt, String createdBy, String updatedBy, List<OrganizationNodeAppDto> children) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.status = status;
        this.description = description;
        this.tagIds = tagIds;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.children = children;
    }

    /** 获取组织ID。 */
    public String getId() {
        return id;
    }

    /** 获取组织名称。 */
    public String getName() {
        return name;
    }

    /** 获取父组织ID。 */
    public String getParentId() {
        return parentId;
    }

    /** 获取排序值。 */
    public Integer getSort() {
        return sort;
    }

    /** 获取组织状态。 */
    public OrganizationStatusDomainEnum getStatus() {
        return status;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取标签ID列表。 */
    public List<String> getTagIds() {
        return tagIds;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** 获取创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 获取更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /** 获取子节点列表。 */
    public List<OrganizationNodeAppDto> getChildren() {
        return children;
    }

}
