package com.drizzlepal.domains.auth.application.admin.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

import java.time.LocalDateTime;
import java.util.Set;

public class UserResult extends AbstractApplicationResult {

    private final String id;

    private final String username;

    private final String email;

    private final String mobile;

    private final String status;

    private final Set<String> roleIds;

    private final LocalDateTime createdAt;

    private final LocalDateTime updatedAt;

    private final String createdBy;

    private final String updatedBy;

    private final boolean builtIn;

    public UserResult(String id, String username, String email, String mobile, String status, Set<String> roleIds,
            LocalDateTime createdAt, LocalDateTime updatedAt, String createdBy, String updatedBy, boolean builtIn) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.mobile = mobile;
        this.status = status;
        this.roleIds = roleIds;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.builtIn = builtIn;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getMobile() {
        return mobile;
    }

    public String getStatus() {
        return status;
    }

    public Set<String> getRoleIds() {
        return roleIds;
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
