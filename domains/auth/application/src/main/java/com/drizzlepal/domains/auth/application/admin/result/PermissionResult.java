package com.drizzlepal.domains.auth.application.admin.result;

import java.util.Set;

public class PermissionResult {

    private final String id;

    private final String name;

    private final Set<String> resourceIds;

    public PermissionResult(String id, String name, Set<String> resourceIds) {
        this.id = id;
        this.name = name;
        this.resourceIds = resourceIds;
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

}
