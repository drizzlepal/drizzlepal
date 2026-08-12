package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;

import java.time.LocalDateTime;
import java.util.Set;

public class Permission {

    private PermissionId id;

    private String name;

    private Set<ResourceId> resourceIds;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 更新人
     */
    private String updatedBy;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    public Permission(PermissionId id, String name, Set<ResourceId> resourceIds) {
        this.id = id;
        this.name = name;
        this.resourceIds = resourceIds;
    }

    public PermissionId getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Set<ResourceId> getResourceIds() {
        return resourceIds;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

}
