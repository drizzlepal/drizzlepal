package com.drizzlepal.domains.auth.application.admin.command;

import java.util.List;

public class UpdateDataPermissionPolicyCommand {

    private final String id;

    private final String roleId;

    private final String resourceId;

    private final String scopeType;

    private final List<String> scopeValues;

    public UpdateDataPermissionPolicyCommand(String id, String roleId, String resourceId, String scopeType,
            List<String> scopeValues) {
        this.id = id;
        this.roleId = roleId;
        this.resourceId = resourceId;
        this.scopeType = scopeType;
        this.scopeValues = scopeValues;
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

}
