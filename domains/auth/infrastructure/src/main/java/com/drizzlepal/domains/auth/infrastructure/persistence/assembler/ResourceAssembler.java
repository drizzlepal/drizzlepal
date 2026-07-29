package com.drizzlepal.domains.auth.infrastructure.persistence.assembler;

import com.drizzlepal.domains.auth.domain.model.Resource;
import com.drizzlepal.domains.auth.domain.model.ResourceId;
import com.drizzlepal.domains.auth.domain.model.ResourceType;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.ResourceDO;

public final class ResourceAssembler {

    private ResourceAssembler() {
    }

    public static ResourceDO toDO(Resource resource) {
        ResourceDO resourceDO = new ResourceDO();
        resourceDO.setId(resource.getId().getValue());
        resourceDO.setType(resource.getType().name());
        resourceDO.setName(resource.getName());
        return resourceDO;
    }

    public static Resource toDomain(ResourceDO resourceDO) {
        return new Resource(new ResourceId(resourceDO.getId()), ResourceType.valueOf(resourceDO.getType()),
                resourceDO.getName());
    }

}
