package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.util.ArrayList;
import java.util.List;

import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

public class DataPermissionPolicyDomainAggregate extends AbstractAuditableAggregate {

    /** 策略 ID。 */
    private final DataPermissionPolicyIdDomainValueObj id;

    /** 角色 ID。 */
    private final RoleIdDomainValueObj roleId;

    /** 资源 ID。 */
    private final ResourceIdDomainValueObj resourceId;

    /** 数据范围类型。 */
    private DataScopeTypeDomainEnum scopeType;

    /** 作用域值列表（白/黑名单对应的 ID 集合）。 */
    private List<String> scopeValues;

    /**
     * 构造数据权限策略（无作用域值）。
     *
     * @param id
     *        策略ID
     * @param roleId
     *        角色ID
     * @param resourceId
     *        资源ID
     * @param scopeType
     *        数据范围类型
     */
    public DataPermissionPolicyDomainAggregate(DataPermissionPolicyIdDomainValueObj id, RoleIdDomainValueObj roleId,
            ResourceIdDomainValueObj resourceId, DataScopeTypeDomainEnum scopeType) {
        this(id, roleId, resourceId, scopeType, List.of());
    }

    /**
     * 构造数据权限策略。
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
     *        作用域值列表（白/黑名单对应的ID集合）
     */
    public DataPermissionPolicyDomainAggregate(DataPermissionPolicyIdDomainValueObj id, RoleIdDomainValueObj roleId,
            ResourceIdDomainValueObj resourceId, DataScopeTypeDomainEnum scopeType, List<String> scopeValues) {
        this.id = id;
        this.roleId = roleId;
        this.resourceId = resourceId;
        this.scopeType = scopeType;
        this.scopeValues = scopeValues == null ? List.of() : new ArrayList<>(scopeValues);
    }

    /** 获取策略 ID。 */
    public DataPermissionPolicyIdDomainValueObj getId() {
        return id;
    }

    /** 获取角色 ID。 */
    public RoleIdDomainValueObj getRoleId() {
        return roleId;
    }

    /** 获取资源 ID。 */
    public ResourceIdDomainValueObj getResourceId() {
        return resourceId;
    }

    /** 获取数据范围类型。 */
    public DataScopeTypeDomainEnum getScopeType() {
        return scopeType;
    }

    /** 获取作用域值列表。 */
    public List<String> getScopeValues() {
        return scopeValues;
    }

    /** 设置作用域值列表。 */
    public void setScopeValues(List<String> scopeValues) {
        this.scopeValues = scopeValues == null ? new ArrayList<>() : new ArrayList<>(scopeValues);
    }

}
