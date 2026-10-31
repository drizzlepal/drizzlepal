package com.drizzlepal.domains.auth.infrastructure.assembler;

import com.drizzlepal.domains.auth.domain.model.aggregate.ResourceDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceTypeDomainEnum;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.ResourceInfraDataObj;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public final class ResourceInfraAssembler implements InfrastructureAssembler {

    private ResourceInfraAssembler() {}

    /**
     * 将资源聚合转换为数据对象。
     *
     * @param resource
     *        资源聚合
     * @return 资源数据对象
     */
    public static ResourceInfraDataObj toDO(ResourceDomainAggregate resource) {
        ResourceInfraDataObj resourceDO = new ResourceInfraDataObj();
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
    public static ResourceDomainAggregate toDomain(ResourceInfraDataObj resourceDO) {
        ResourceDomainAggregate resource = new ResourceDomainAggregate(new ResourceIdDomainValueObj(resourceDO.getId()),
                ResourceTypeDomainEnum.valueOf(resourceDO.getType()), resourceDO.getName());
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
