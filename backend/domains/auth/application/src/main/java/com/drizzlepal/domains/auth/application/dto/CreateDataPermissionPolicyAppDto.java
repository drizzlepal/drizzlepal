package com.drizzlepal.domains.auth.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class CreateDataPermissionPolicyAppDto implements ApplicationDto {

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
     * 构造创建数据权限策略命令。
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
    public CreateDataPermissionPolicyAppDto(String id, String roleId, String resourceId, String scopeType,
            List<String> scopeValues) {
        this.id = id;
        this.roleId = roleId;
        this.resourceId = resourceId;
        this.scopeType = scopeType;
        this.scopeValues = scopeValues;
    }

    /** 获取策略ID。 */
    public String getId() {
        return id;
    }

    /** 获取角色ID。 */
    public String getRoleId() {
        return roleId;
    }

    /** 获取资源ID。 */
    public String getResourceId() {
        return resourceId;
    }

    /** 获取数据范围类型。 */
    public String getScopeType() {
        return scopeType;
    }

    /** 获取数据范围值列表。 */
    public List<String> getScopeValues() {
        return scopeValues;
    }

}
