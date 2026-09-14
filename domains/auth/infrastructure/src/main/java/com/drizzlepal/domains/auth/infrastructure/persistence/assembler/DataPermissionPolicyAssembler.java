package com.drizzlepal.domains.auth.infrastructure.persistence.assembler;

import java.util.Arrays;
import java.util.List;

import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.auth.domain.model.enums.DataScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.DataPermissionPolicyDO;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public final class DataPermissionPolicyAssembler implements InfrastructureAssembler {

    private DataPermissionPolicyAssembler() {}

    /**
     * 将数据对象转换为领域聚合。
     *
     * @param dataObject
     *        数据权限策略数据对象
     * @return 数据权限策略聚合
     */
    public static DataPermissionPolicy toDomain(DataPermissionPolicyDO dataObject) {
        DataPermissionPolicy policy = new DataPermissionPolicy(new DataPermissionPolicyId(dataObject.getId()),
                new RoleId(dataObject.getRoleId()), new ResourceId(dataObject.getResourceId()),
                DataScopeType.valueOf(dataObject.getScopeType()), toScopeValues(dataObject.getScopeValues()));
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
    public static DataPermissionPolicyDO toDO(DataPermissionPolicy policy) {
        DataPermissionPolicyDO dataObject = new DataPermissionPolicyDO();
        dataObject.setId(policy.getId().getValue());
        dataObject.setRoleId(policy.getRoleId().getValue());
        dataObject.setResourceId(policy.getResourceId().getValue());
        dataObject.setScopeType(policy.getScopeType().name());
        dataObject.setScopeValues(toScopeValuesString(policy.getScopeValues()));
        return dataObject;
    }

    private static List<String> toScopeValues(String scopeValues) {
        if (scopeValues == null || scopeValues.isBlank()) {
            return List.of();
        }
        return Arrays.stream(scopeValues.split(",")).map(String::trim).filter(value -> !value.isEmpty()).toList();
    }

    private static String toScopeValuesString(List<String> scopeValues) {
        if (scopeValues == null || scopeValues.isEmpty()) {
            return null;
        }
        return String.join(",", scopeValues);
    }

}
