package com.drizzlepal.domains.auth.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

import java.util.Set;

public class UpdatePermissionCommand extends AbstractApplicationCommand {

    private final String id;

    private final String name;

    private final Set<String> resourceIds;

    /**
     * 构造更新权限命令。
     *
     * @param id
     *        权限ID
     * @param name
     *        权限名称
     * @param resourceIds
     *        资源ID集合
     */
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
