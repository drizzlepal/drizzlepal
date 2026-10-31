package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatusDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class OrganizationNodeAppDto implements ApplicationDto {

    private final String id;

    private final String name;

    private final String parentId;

    private final Integer sort;

    private final OrganizationStatusDomainEnum status;

    private final String description;

    private final List<String> tagIds;

    private final LocalDateTime createdAt;

    private final LocalDateTime updatedAt;

    private final String createdBy;

    private final String updatedBy;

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

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getParentId() {
        return parentId;
    }

    public Integer getSort() {
        return sort;
    }

    public OrganizationStatusDomainEnum getStatus() {
        return status;
    }

    public String getDescription() {
        return description;
    }

    public List<String> getTagIds() {
        return tagIds;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public List<OrganizationNodeAppDto> getChildren() {
        return children;
    }

}
