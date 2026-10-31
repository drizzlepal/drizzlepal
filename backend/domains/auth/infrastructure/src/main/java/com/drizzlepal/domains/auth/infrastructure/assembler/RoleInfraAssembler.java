package com.drizzlepal.domains.auth.infrastructure.assembler;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.aggregate.RoleDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatusDomainEnum;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RoleInfraDataObj;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public final class RoleInfraAssembler implements InfrastructureAssembler {

    private RoleInfraAssembler() {}

    /**
     * 将角色聚合转换为数据对象。
     *
     * @param role
     *        角色聚合
     * @return 角色数据对象
     */
    public static RoleInfraDataObj toDO(RoleDomainAggregate role) {
        RoleInfraDataObj roleDO = new RoleInfraDataObj();
        roleDO.setId(role.getId().getValue());
        roleDO.setName(role.getName());
        roleDO.setStatus(role.getStatus().name());
        roleDO.setBuiltIn(role.isBuiltIn());
        return roleDO;
    }

    /**
     * 将角色数据对象转换为领域聚合。
     *
     * @param roleDO
     *        角色数据对象
     * @param permissionIds
     *        权限 ID 列表
     * @return 角色聚合
     */
    public static RoleDomainAggregate toDomain(RoleInfraDataObj roleDO, List<String> permissionIds) {
        Set<PermissionIdDomainValueObj> permissions = toPermissionIds(permissionIds);
        RoleDomainAggregate role = new RoleDomainAggregate(new RoleIdDomainValueObj(roleDO.getId()), roleDO.getName(),
                RoleStatusDomainEnum.valueOf(roleDO.getStatus()), permissions);
        role.setCreatedAt(roleDO.getCreatedAt());
        role.setUpdatedAt(roleDO.getUpdatedAt());
        role.setCreatedBy(roleDO.getCreatedBy());
        role.setUpdatedBy(roleDO.getUpdatedBy());
        role.setDeleted(Boolean.TRUE.equals(roleDO.getDeleted()));
        role.setDeletedBy(roleDO.getDeletedBy());
        role.setDeletedAt(roleDO.getDeletedAt());
        role.setBuiltIn(Boolean.TRUE.equals(roleDO.getBuiltIn()));
        return role;
    }

    private static Set<PermissionIdDomainValueObj> toPermissionIds(List<String> permissionIds) {
        Set<PermissionIdDomainValueObj> permissions = new LinkedHashSet<>();
        for (String permissionId : permissionIds) {
            permissions.add(new PermissionIdDomainValueObj(permissionId));
        }
        return permissions;
    }

}
