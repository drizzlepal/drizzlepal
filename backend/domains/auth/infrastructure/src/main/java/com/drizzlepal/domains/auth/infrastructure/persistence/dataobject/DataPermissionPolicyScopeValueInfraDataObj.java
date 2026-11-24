package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;

@TableName("auth.data_permission_policy_scope_values")
public class DataPermissionPolicyScopeValueInfraDataObj implements InfrastructureDataObject {

    /** 主键 ID。 */
    private String id;

    /** 数据权限策略 ID。 */
    private String policyId;

    /** 作用域类型。 */
    private String scopeType;

    /** 作用域值。 */
    private String value;

    /** 获取主键 ID。 */
    public String getId() {
        return id;
    }

    /** 设置主键 ID。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取数据权限策略 ID。 */
    public String getPolicyId() {
        return policyId;
    }

    /** 设置数据权限策略 ID。 */
    public void setPolicyId(String policyId) {
        this.policyId = policyId;
    }

    /** 获取作用域类型。 */
    public String getScopeType() {
        return scopeType;
    }

    /** 设置作用域类型。 */
    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
    }

    /** 获取作用域值。 */
    public String getValue() {
        return value;
    }

    /** 设置作用域值。 */
    public void setValue(String value) {
        this.value = value;
    }

}
