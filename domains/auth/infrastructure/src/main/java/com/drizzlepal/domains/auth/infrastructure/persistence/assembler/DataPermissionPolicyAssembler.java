package com.drizzlepal.domains.auth.infrastructure.persistence.assembler;

import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyDO;

public final class DataPermissionPolicyAssembler {

    private DataPermissionPolicyAssembler() {}

    public static DataPermissionPolicy toDomain(DataPermissionPolicyDO dataObject) {
        return new DataPermissionPolicy(new DataPermissionPolicyId(dataObject.getId()),
                new RoleId(dataObject.getRoleId()), new ResourceId(dataObject.getResourceId()),
                DataScopeType.valueOf(dataObject.getScopeType()));
    }

    public static DataPermissionPolicyDO toDO(DataPermissionPolicy policy) {
        DataPermissionPolicyDO dataObject = new DataPermissionPolicyDO();
        dataObject.setId(policy.getId().getValue());
        dataObject.setRoleId(policy.getRoleId().getValue());
        dataObject.setResourceId(policy.getResourceId().getValue());
        dataObject.setScopeType(policy.getScopeType().name());
        return dataObject;
    }

}
