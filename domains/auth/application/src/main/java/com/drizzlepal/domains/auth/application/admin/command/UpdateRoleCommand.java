package com.drizzlepal.domains.auth.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

import java.util.Set;

public class UpdateRoleCommand extends AbstractApplicationCommand {

    private final String id;

    private final String name;

    private final Set<String> permissionIds;

    public UpdateRoleCommand(String id, String name, Set<String> permissionIds) {
        this.id = id;
        this.name = name;
        this.permissionIds = permissionIds;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Set<String> getPermissionIds() {
        return permissionIds;
    }

}
