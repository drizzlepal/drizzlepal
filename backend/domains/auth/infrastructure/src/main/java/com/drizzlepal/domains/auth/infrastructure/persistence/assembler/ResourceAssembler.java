package com.drizzlepal.domains.auth.infrastructure.persistence.assembler;

import com.drizzlepal.domains.auth.domain.model.aggregate.Resource;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceType;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.ResourceDO;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public final class ResourceAssembler implements InfrastructureAssembler {

    private ResourceAssembler() {}

    /**
     * 将资源聚合转换为数据对象。
     *
     * @param resource
     *        资源聚合
     * @return 资源数据对象
     */
    public static ResourceDO toDO(Resource resource) {
        ResourceDO resourceDO = new ResourceDO();
        resourceDO.setId(resource.getId().getValue());
        resourceDO.setType(resource.getType().name());
        resourceDO.setName(resource.getName());
        resourceDO.setBuiltIn(resource.isBuiltIn());
        resourceDO.setTagId(resource.getTagId());
        return resourceDO;
    }

    /**
     * 将资源数据对象转换为领域聚合。
     *
     * @param resourceDO
     *        资源数据对象
     * @return 资源聚合
     */
    public static Resource toDomain(ResourceDO resourceDO) {
        Resource resource = new Resource(new ResourceId(resourceDO.getId()), ResourceType.valueOf(resourceDO.getType()),
                resourceDO.getName());
        resource.setCreatedAt(resourceDO.getCreatedAt());
        resource.setUpdatedAt(resourceDO.getUpdatedAt());
        resource.setCreatedBy(resourceDO.getCreatedBy());
        resource.setUpdatedBy(resourceDO.getUpdatedBy());
        resource.setDeleted(Boolean.TRUE.equals(resourceDO.getDeleted()));
        resource.setDeletedBy(resourceDO.getDeletedBy());
        resource.setDeletedAt(resourceDO.getDeletedAt());
        resource.setBuiltIn(Boolean.TRUE.equals(resourceDO.getBuiltIn()));
        resource.setTagId(resourceDO.getTagId());
        return resource;
    }

}
