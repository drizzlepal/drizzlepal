package com.drizzlepal.domains.auth.application.service.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

import java.util.Set;

public class AuthenticationInfoResult extends AbstractApplicationResult {

    private final String userId;

    private final String username;

    private final String sessionId;

    private final Set<String> roleIds;

    private final Set<String> permissionIds;

    private final Set<String> resourceIds;

    public AuthenticationInfoResult(String userId, String username, String sessionId, Set<String> roleIds,
            Set<String> permissionIds, Set<String> resourceIds) {
        this.userId = userId;
        this.username = username;
        this.sessionId = sessionId;
        this.roleIds = roleIds;
        this.permissionIds = permissionIds;
        this.resourceIds = resourceIds;
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getSessionId() {
        return sessionId;
    }

    public Set<String> getRoleIds() {
        return roleIds;
    }

    public Set<String> getPermissionIds() {
        return permissionIds;
    }

    public Set<String> getResourceIds() {
        return resourceIds;
    }

}
