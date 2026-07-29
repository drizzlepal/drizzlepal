package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

public class PermissionResourceRelationDO {

    private String permissionId;

    private String resourceId;

    private LocalDateTime createdAt;

    public String getPermissionId() {
        return permissionId;
    }

    public void setPermissionId(String permissionId) {
        this.permissionId = permissionId;
    }

    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
