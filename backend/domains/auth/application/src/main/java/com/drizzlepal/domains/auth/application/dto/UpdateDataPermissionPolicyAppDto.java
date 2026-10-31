package com.drizzlepal.domains.auth.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class UpdateDataPermissionPolicyAppDto implements ApplicationDto {

    private final String id;

    private final String roleId;

    private final String resourceId;

    private final String scopeType;

    private final List<String> scopeValues;

    /**
     * 构造更新数据权限策略命令。
     *
     * @param id
     *        策略ID
     * @param roleId
     *        角色ID
     * @param resourceId
     *        资源ID
     * @param scopeType
     *        数据范围类型
     * @param scopeValues
     *        数据范围值列表
     */
    public UpdateDataPermissionPolicyAppDto(String id, String roleId, String resourceId, String scopeType,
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
