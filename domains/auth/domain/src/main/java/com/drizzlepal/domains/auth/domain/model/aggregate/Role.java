package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.enums.RoleStatus;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

import java.util.Set;

public class Role extends AbstractAuditableAggregate {

    private RoleId id;

    private String name;

    private RoleStatus status;

    private Set<PermissionId> permissionIds;

    public Role(RoleId id, String name, RoleStatus status, Set<PermissionId> permissionIds) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.permissionIds = permissionIds;
    }

    public RoleId getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public RoleStatus getStatus() {
        return status;
    }

    public Set<PermissionId> getPermissionIds() {
        return permissionIds;
    }

}
