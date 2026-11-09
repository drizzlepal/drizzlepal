package com.drizzlepal.domains.auth.application.dto;

import java.util.Set;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class CreatePermissionAppDto implements ApplicationDto {

    /**
     * 权限ID
     */
    private final String id;

    /**
     * 权限名称
     */
    private final String name;

    /**
     * 资源ID集合
     */
    private final Set<String> resourceIds;

    /**
     * 构造创建权限命令。
     *
     * @param id
     *        权限ID
     * @param name
     *        权限名称
     * @param resourceIds
     *        资源ID集合
     */
    public CreatePermissionAppDto(String id, String name, Set<String> resourceIds) {
        this.id = id;
        this.name = name;
        this.resourceIds = resourceIds;
    }

    /** 获取权限ID。 */
    public String getId() {
        return id;
    }

    /** 获取权限名称。 */
    public String getName() {
        return name;
    }

    /** 获取资源ID集合。 */
    public Set<String> getResourceIds() {
        return resourceIds;
    }

}
