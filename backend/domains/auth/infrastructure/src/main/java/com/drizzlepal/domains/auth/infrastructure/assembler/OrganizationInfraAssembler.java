package com.drizzlepal.domains.auth.infrastructure.assembler;

import java.util.List;

import com.drizzlepal.domains.auth.domain.model.aggregate.OrganizationDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatusDomainEnum;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.OrganizationInfraDataObj;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public class OrganizationInfraAssembler implements InfrastructureAssembler {

    private OrganizationInfraAssembler() {}

    /**
     * 将组织聚合转换为数据对象。
     *
     * @param organization
     *        组织聚合
     * @return 组织数据对象
     */
    public static OrganizationInfraDataObj toDO(OrganizationDomainAggregate organization) {
        if (organization == null) {
            return null;
        }
        OrganizationInfraDataObj organizationDO = new OrganizationInfraDataObj();
        organizationDO.setId(organization.getId().getValue());
        organizationDO.setName(organization.getName());
        organizationDO.setParentId(organization.getParentId() == null ? null : organization.getParentId().getValue());
        organizationDO.setSort(organization.getSort());
        organizationDO.setStatus(organization.getStatus().name());
        organizationDO.setDescription(organization.getDescription());
        organizationDO.setDeleted(false);
        return organizationDO;
    }

    /**
     * 将组织数据对象转换为领域聚合。
     *
     * @param organizationDO
     *        组织数据对象
     * @return 组织聚合
     */
    public static OrganizationDomainAggregate toDomain(OrganizationInfraDataObj organizationDO) {
        if (organizationDO == null) {
            return null;
        }
        OrganizationDomainAggregate organization = new OrganizationDomainAggregate(
                new OrganizationIdDomainValueObj(organizationDO.getId()), organizationDO.getName(),
                organizationDO.getParentId() == null
                        ? null
                        : new OrganizationIdDomainValueObj(organizationDO.getParentId()),
                organizationDO.getSort(), OrganizationStatusDomainEnum.valueOf(organizationDO.getStatus()),
                organizationDO.getDescription());
        organization.setCreatedAt(organizationDO.getCreatedAt());
        organization.setUpdatedAt(organizationDO.getUpdatedAt());
        organization.setCreatedBy(organizationDO.getCreatedBy());
        organization.setUpdatedBy(organizationDO.getUpdatedBy());
        organization.setDeleted(Boolean.TRUE.equals(organizationDO.getDeleted()));
        organization.setDeletedBy(organizationDO.getDeletedBy());
        organization.setDeletedAt(organizationDO.getDeletedAt());
        return organization;
    }

    /**
     * 将组织数据对象转换为带标签的领域聚合。
     *
     * @param organizationDO
     *        组织数据对象
     * @param tagIds
     *        标签 ID 列表
     * @return 组织聚合
     */
    public static OrganizationDomainAggregate toDomain(OrganizationInfraDataObj organizationDO, List<String> tagIds) {
        OrganizationDomainAggregate organization = toDomain(organizationDO);
        if (organization != null) {
            organization.setTagIds(tagIds);
        }
        return organization;
    }

}
