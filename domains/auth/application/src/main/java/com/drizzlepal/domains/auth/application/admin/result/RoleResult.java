package com.drizzlepal.domains.auth.application.admin.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

import java.time.LocalDateTime;
import java.util.Set;

public class RoleResult extends AbstractApplicationResult {

    private final String id;

    private final String name;

    private final String status;

    private final Set<String> permissionIds;

    private final LocalDateTime createdAt;

    private final LocalDateTime updatedAt;

    private final String createdBy;

    private final String updatedBy;

    private final boolean builtIn;

    public RoleResult(String id, String name, String status, Set<String> permissionIds, LocalDateTime createdAt,
            LocalDateTime updatedAt, String createdBy, String updatedBy, boolean builtIn) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.permissionIds = permissionIds;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.builtIn = builtIn;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getStatus() {
        return status;
    }

    public Set<String> getPermissionIds() {
        return permissionIds;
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

    public boolean isBuiltIn() {
        return builtIn;
    }

}
