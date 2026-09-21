package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

@TableName("data_permission_policies")
public class DataPermissionPolicyDO extends BaseAuditDO {

    private String roleId;

    private String resourceId;

    private String scopeType;

    private String scopeValues;

    public String getRoleId() {
        return roleId;
    }

    public void setRoleId(String roleId) {
        this.roleId = roleId;
    }

    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    public String getScopeType() {
        return scopeType;
    }

    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
    }

    public String getScopeValues() {
        return scopeValues;
    }

    public void setScopeValues(String scopeValues) {
        this.scopeValues = scopeValues;
    }

}
