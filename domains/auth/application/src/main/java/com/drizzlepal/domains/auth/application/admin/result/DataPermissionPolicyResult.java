package com.drizzlepal.domains.auth.application.admin.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

import java.time.LocalDateTime;
import java.util.List;

public class DataPermissionPolicyResult extends AbstractApplicationResult {

    private final String id;

    private final String roleId;

    private final String resourceId;

    private final String scopeType;

    private final List<String> scopeValues;

    private final LocalDateTime createdAt;

    private final LocalDateTime updatedAt;

    private final String createdBy;

    private final String updatedBy;

    public DataPermissionPolicyResult(String id, String roleId, String resourceId, String scopeType,
            List<String> scopeValues, LocalDateTime createdAt, LocalDateTime updatedAt, String createdBy,
            String updatedBy) {
        this.id = id;
        this.roleId = roleId;
        this.resourceId = resourceId;
        this.scopeType = scopeType;
        this.scopeValues = scopeValues;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
    }

    public String getId() {
        return id;
    }

    public String getRoleId() {
        return roleId;
    }

    public String getResourceId() {
        return resourceId;
    }

    public String getScopeType() {
        return scopeType;
    }

    public List<String> getScopeValues() {
        return scopeValues;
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

}
