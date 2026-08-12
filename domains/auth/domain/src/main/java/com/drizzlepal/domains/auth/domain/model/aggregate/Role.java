package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatus;

import java.time.LocalDateTime;
import java.util.Set;

public class Role {

    private RoleId id;

    private String name;

    private RoleStatus status;

    private Set<PermissionId> permissionIds;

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

    public Role(RoleId id, String name, RoleStatus status, Set<PermissionId> permissionIds) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.permissionIds = permissionIds;
    }

    public RoleId getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public RoleStatus getStatus() {
        return status;
    }

    public Set<PermissionId> getPermissionIds() {
        return permissionIds;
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
