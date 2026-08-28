package com.drizzlepal.domains.auth.application.admin.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatus;

public class OrganizationTreeNode extends AbstractApplicationResult {

    private final String id;

    private final String name;

    private final String parentId;

    private final Integer sort;

    private final OrganizationStatus status;

    private final String description;

    private final List<String> tagIds;

    private final LocalDateTime createdAt;

    private final LocalDateTime updatedAt;

    private final String createdBy;

    private final String updatedBy;

    private final List<OrganizationTreeNode> children;

    public OrganizationTreeNode(String id, String name, String parentId, Integer sort, OrganizationStatus status,
            String description, List<String> tagIds, LocalDateTime createdAt, LocalDateTime updatedAt, String createdBy,
            String updatedBy, List<OrganizationTreeNode> children) {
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

    public OrganizationStatus getStatus() {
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

    public List<OrganizationTreeNode> getChildren() {
        return children;
    }

}
