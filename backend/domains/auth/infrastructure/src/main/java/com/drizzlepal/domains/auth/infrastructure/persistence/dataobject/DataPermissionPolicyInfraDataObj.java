package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

@TableName("data_permission_policies")
public class DataPermissionPolicyInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /** 角色 ID。 */
    private String roleId;

    /** 资源 ID。 */
    private String resourceId;

    /** 作用域类型。 */
    private String scopeType;

    /** 获取角色 ID。 */
    public String getRoleId() {
        return roleId;
    }

    /** 设置角色 ID。 */
    public void setRoleId(String roleId) {
        this.roleId = roleId;
    }

    /** 获取资源 ID。 */
    public String getResourceId() {
        return resourceId;
    }

    /** 设置资源 ID。 */
    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    /** 获取作用域类型。 */
    public String getScopeType() {
        return scopeType;
    }

    /** 设置作用域类型。 */
    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
    }

}
