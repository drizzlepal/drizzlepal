package com.drizzlepal.domains.auth.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class UpdateDataPermissionPolicyAppDto implements ApplicationDto {

    /**
     * 策略ID
     */
    private final String id;

    /**
     * 角色ID
     */
    private final String roleId;

    /**
     * 资源ID
     */
    private final String resourceId;

    /**
     * 数据范围类型
     */
    private final String scopeType;

    /**
     * 数据范围值列表
     */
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
