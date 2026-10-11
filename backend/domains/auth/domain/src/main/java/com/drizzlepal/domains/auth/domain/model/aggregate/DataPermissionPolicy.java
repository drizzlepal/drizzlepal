package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.util.ArrayList;
import java.util.List;

import com.drizzlepal.domains.auth.domain.model.enums.DataScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

public class DataPermissionPolicy extends AbstractAuditableAggregate {

    private final DataPermissionPolicyId id;

    private final RoleId roleId;

    private final ResourceId resourceId;

    private DataScopeType scopeType;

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
    public DataPermissionPolicy(DataPermissionPolicyId id, RoleId roleId, ResourceId resourceId,
            DataScopeType scopeType) {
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
    public DataPermissionPolicy(DataPermissionPolicyId id, RoleId roleId, ResourceId resourceId,
            DataScopeType scopeType, List<String> scopeValues) {
        this.id = id;
        this.roleId = roleId;
        this.resourceId = resourceId;
        this.scopeType = scopeType;
        this.scopeValues = scopeValues == null ? List.of() : new ArrayList<>(scopeValues);
    }

    public DataPermissionPolicyId getId() {
        return id;
    }

    public RoleId getRoleId() {
        return roleId;
    }

    public ResourceId getResourceId() {
        return resourceId;
    }

    public DataScopeType getScopeType() {
        return scopeType;
    }

    public List<String> getScopeValues() {
        return scopeValues;
    }

    public void setScopeValues(List<String> scopeValues) {
        this.scopeValues = scopeValues == null ? new ArrayList<>() : new ArrayList<>(scopeValues);
    }

}
