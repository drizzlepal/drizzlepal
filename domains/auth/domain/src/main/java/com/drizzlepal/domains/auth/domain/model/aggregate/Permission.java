package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

import java.util.Set;

public class Permission extends AbstractAuditableAggregate {

    private PermissionId id;

    private String name;

    private Set<ResourceId> resourceIds;

    public Permission(PermissionId id, String name, Set<ResourceId> resourceIds) {
        this.id = id;
        this.name = name;
        this.resourceIds = resourceIds;
    }

    public PermissionId getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Set<ResourceId> getResourceIds() {
        return resourceIds;
    }

}
