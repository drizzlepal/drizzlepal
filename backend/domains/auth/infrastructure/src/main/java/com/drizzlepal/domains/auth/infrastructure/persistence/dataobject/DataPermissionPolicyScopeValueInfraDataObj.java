package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;

@TableName("data_permission_policy_scope_values")
public class DataPermissionPolicyScopeValueInfraDataObj implements InfrastructureDataObject {

    /** 主键 ID。 */
    private String id;

    /** 数据权限策略 ID。 */
    private String policyId;

    /** 作用域类型。 */
    private String scopeType;

    /** 作用域值。 */
    private String value;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPolicyId() {
        return policyId;
    }

    public void setPolicyId(String policyId) {
        this.policyId = policyId;
    }

    public String getScopeType() {
        return scopeType;
    }

    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

}
