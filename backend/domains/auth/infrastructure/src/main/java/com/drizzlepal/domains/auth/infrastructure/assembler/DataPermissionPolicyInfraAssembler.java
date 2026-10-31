package com.drizzlepal.domains.auth.infrastructure.assembler;

import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicyDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyInfraDataObj;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public final class DataPermissionPolicyInfraAssembler implements InfrastructureAssembler {

    private DataPermissionPolicyInfraAssembler() {}

    /**
     * 将数据对象转换为领域聚合。
     *
     * @param dataObject
     *        数据权限策略数据对象
     * @return 数据权限策略聚合
     */
    public static DataPermissionPolicyDomainAggregate toDomain(DataPermissionPolicyInfraDataObj dataObject) {
        DataPermissionPolicyDomainAggregate policy = new DataPermissionPolicyDomainAggregate(
                new DataPermissionPolicyIdDomainValueObj(dataObject.getId()),
                new RoleIdDomainValueObj(dataObject.getRoleId()),
                new ResourceIdDomainValueObj(dataObject.getResourceId()),
                DataScopeTypeDomainEnum.valueOf(dataObject.getScopeType()));
        policy.setCreatedAt(dataObject.getCreatedAt());
        policy.setUpdatedAt(dataObject.getUpdatedAt());
        policy.setCreatedBy(dataObject.getCreatedBy());
        policy.setUpdatedBy(dataObject.getUpdatedBy());
        policy.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        policy.setDeletedBy(dataObject.getDeletedBy());
        policy.setDeletedAt(dataObject.getDeletedAt());
        return policy;
    }

    /**
     * 将领域聚合转换为数据对象。
     *
     * @param policy
     *        数据权限策略聚合
     * @return 数据权限策略数据对象
     */
    public static DataPermissionPolicyInfraDataObj toDO(DataPermissionPolicyDomainAggregate policy) {
        DataPermissionPolicyInfraDataObj dataObject = new DataPermissionPolicyInfraDataObj();
        dataObject.setId(policy.getId().getValue());
        dataObject.setRoleId(policy.getRoleId().getValue());
        dataObject.setResourceId(policy.getResourceId().getValue());
        dataObject.setScopeType(policy.getScopeType().name());
        return dataObject;
    }

}
