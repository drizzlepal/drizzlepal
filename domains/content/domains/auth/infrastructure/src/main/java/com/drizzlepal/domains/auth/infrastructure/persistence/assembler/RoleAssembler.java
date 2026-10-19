package com.drizzlepal.domains.auth.infrastructure.persistence.assembler;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.aggregate.Role;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatus;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RoleDO;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public final class RoleAssembler implements InfrastructureAssembler {

    private RoleAssembler() {}

    /**
     * 将角色聚合转换为数据对象。
     *
     * @param role
     *        角色聚合
     * @return 角色数据对象
     */
    public static RoleDO toDO(Role role) {
        RoleDO roleDO = new RoleDO();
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
    public static Role toDomain(RoleDO roleDO, List<String> permissionIds) {
        Set<PermissionId> permissions = toPermissionIds(permissionIds);
        Role role = new Role(new RoleId(roleDO.getId()), roleDO.getName(), RoleStatus.valueOf(roleDO.getStatus()),
                permissions);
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

    private static Set<PermissionId> toPermissionIds(List<String> permissionIds) {
        Set<PermissionId> permissions = new LinkedHashSet<>();
        for (String permissionId : permissionIds) {
            permissions.add(new PermissionId(permissionId));
        }
        return permissions;
    }

}
