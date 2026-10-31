package com.drizzlepal.domains.auth.application.dto;

import java.util.Set;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class UpdateRoleAppDto implements ApplicationDto {

    private final String id;

    private final String name;

    private final Set<String> permissionIds;

    /**
     * 构造更新角色命令。
     *
     * @param id
     *        角色ID
     * @param name
     *        角色名称
     * @param permissionIds
     *        权限ID集合
     */
    public UpdateRoleAppDto(String id, String name, Set<String> permissionIds) {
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
