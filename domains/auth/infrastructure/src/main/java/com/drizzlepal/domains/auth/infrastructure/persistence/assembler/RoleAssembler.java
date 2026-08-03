package com.drizzlepal.domains.auth.infrastructure.persistence.assembler;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.aggregate.Role;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatus;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RoleDO;

public final class RoleAssembler {

    private RoleAssembler() {}

    public static RoleDO toDO(Role role) {
        RoleDO roleDO = new RoleDO();
        roleDO.setId(role.getId().getValue());
        roleDO.setName(role.getName());
        roleDO.setStatus(role.getStatus().name());
        return roleDO;
    }

    public static Role toDomain(RoleDO roleDO, List<String> permissionIds) {
        Set<PermissionId> permissions = toPermissionIds(permissionIds);
        return new Role(new RoleId(roleDO.getId()), roleDO.getName(), RoleStatus.valueOf(roleDO.getStatus()),
                permissions);
    }

    private static Set<PermissionId> toPermissionIds(List<String> permissionIds) {
        Set<PermissionId> permissions = new LinkedHashSet<>();
        for (String permissionId : permissionIds) {
            permissions.add(new PermissionId(permissionId));
        }
        return permissions;
    }

}
