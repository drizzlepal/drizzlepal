package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.enums.DataScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.common.domain.structure.AbstractAuditableAggregate;

public class DataPermissionPolicy extends AbstractAuditableAggregate {

    private final DataPermissionPolicyId id;

    private final RoleId roleId;

    private final ResourceId resourceId;

    private final DataScopeType scopeType;

    public DataPermissionPolicy(DataPermissionPolicyId id, RoleId roleId, ResourceId resourceId,
            DataScopeType scopeType) {
        this.id = id;
        this.roleId = roleId;
        this.resourceId = resourceId;
        this.scopeType = scopeType;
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

}
