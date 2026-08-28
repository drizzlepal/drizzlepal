package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceType;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

public class Resource extends AbstractAuditableAggregate {

    private ResourceId id;

    private ResourceType type;

    private String name;

    public Resource(ResourceId id, ResourceType type, String name) {
        this.id = id;
        this.type = type;
        this.name = name;
    }

    public ResourceId getId() {
        return id;
    }

    public ResourceType getType() {
        return type;
    }

    public String getName() {
        return name;
    }

}
