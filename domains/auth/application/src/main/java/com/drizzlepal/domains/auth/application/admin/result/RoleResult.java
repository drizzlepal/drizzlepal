package com.drizzlepal.domains.auth.application.admin.result;

import java.util.Set;

public class RoleResult {

    private final String id;

    private final String name;

    private final String status;

    private final Set<String> permissionIds;

    public RoleResult(String id, String name, String status, Set<String> permissionIds) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.permissionIds = permissionIds;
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

}
