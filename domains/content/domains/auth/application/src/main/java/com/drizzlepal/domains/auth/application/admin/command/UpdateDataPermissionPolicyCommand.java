package com.drizzlepal.domains.auth.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

import java.util.List;

public class UpdateDataPermissionPolicyCommand extends AbstractApplicationCommand {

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
    public UpdateDataPermissionPolicyCommand(String id, String roleId, String resourceId, String scopeType,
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
