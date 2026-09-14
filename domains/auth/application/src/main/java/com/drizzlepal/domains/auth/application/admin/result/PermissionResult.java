package com.drizzlepal.domains.auth.application.admin.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

import java.time.LocalDateTime;
import java.util.Set;

public class PermissionResult extends AbstractApplicationResult {

    private final String id;

    private final String name;

    private final Set<String> resourceIds;

    private final LocalDateTime createdAt;

    private final LocalDateTime updatedAt;

    private final String createdBy;

    private final String updatedBy;

    private final boolean builtIn;

    public PermissionResult(String id, String name, Set<String> resourceIds, LocalDateTime createdAt,
            LocalDateTime updatedAt, String createdBy, String updatedBy, boolean builtIn) {
        this.id = id;
        this.name = name;
        this.resourceIds = resourceIds;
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

    public Set<String> getResourceIds() {
        return resourceIds;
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
