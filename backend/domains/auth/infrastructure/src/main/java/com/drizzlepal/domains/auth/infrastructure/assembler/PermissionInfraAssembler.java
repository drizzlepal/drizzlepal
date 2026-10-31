package com.drizzlepal.domains.auth.infrastructure.assembler;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.aggregate.PermissionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.PermissionInfraDataObj;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public final class PermissionInfraAssembler implements InfrastructureAssembler {

    private PermissionInfraAssembler() {}

    /**
     * 将权限聚合转换为数据对象。
     *
     * @param permission
     *        权限聚合
     * @return 权限数据对象
     */
    public static PermissionInfraDataObj toDO(PermissionDomainAggregate permission) {
        PermissionInfraDataObj permissionDO = new PermissionInfraDataObj();
        permissionDO.setId(permission.getId().getValue());
        permissionDO.setName(permission.getName());
        permissionDO.setBuiltIn(permission.isBuiltIn());
        return permissionDO;
    }

    /**
     * 将权限数据对象转换为领域聚合。
     *
     * @param permissionDO
     *        权限数据对象
     * @param resourceIds
     *        资源 ID 列表
     * @return 权限聚合
     */
    public static PermissionDomainAggregate toDomain(PermissionInfraDataObj permissionDO, List<String> resourceIds) {
        Set<ResourceIdDomainValueObj> resources = toResourceIds(resourceIds);
        PermissionDomainAggregate permission = new PermissionDomainAggregate(
                new PermissionIdDomainValueObj(permissionDO.getId()), permissionDO.getName(), resources);
        permission.setCreatedAt(permissionDO.getCreatedAt());
        permission.setUpdatedAt(permissionDO.getUpdatedAt());
        permission.setCreatedBy(permissionDO.getCreatedBy());
        permission.setUpdatedBy(permissionDO.getUpdatedBy());
        permission.setDeleted(Boolean.TRUE.equals(permissionDO.getDeleted()));
        permission.setDeletedBy(permissionDO.getDeletedBy());
        permission.setDeletedAt(permissionDO.getDeletedAt());
        permission.setBuiltIn(Boolean.TRUE.equals(permissionDO.getBuiltIn()));
        return permission;
    }

    private static Set<ResourceIdDomainValueObj> toResourceIds(List<String> resourceIds) {
        Set<ResourceIdDomainValueObj> resources = new LinkedHashSet<>();
        for (String resourceId : resourceIds) {
            resources.add(new ResourceIdDomainValueObj(resourceId));
        }
        return resources;
    }

}
