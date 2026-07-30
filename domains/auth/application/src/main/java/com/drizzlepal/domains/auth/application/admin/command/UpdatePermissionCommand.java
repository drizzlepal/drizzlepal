package com.drizzlepal.domains.auth.application.admin.command;

import java.util.Set;

public class UpdatePermissionCommand {

    private final String id;

    private final String name;

    private final Set<String> resourceIds;

    public UpdatePermissionCommand(String id, String name, Set<String> resourceIds) {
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
