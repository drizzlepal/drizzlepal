package com.drizzlepal.domains.auth.infrastructure.persistence.assembler;

import java.util.List;

import com.drizzlepal.domains.auth.domain.model.aggregate.Organization;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationId;
import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatus;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.OrganizationDO;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;

public class OrganizationAssembler implements InfrastructureAssembler {

    private OrganizationAssembler() {}

    public static OrganizationDO toDO(Organization organization) {
        if (organization == null) {
            return null;
        }
        OrganizationDO organizationDO = new OrganizationDO();
        organizationDO.setId(organization.getId().getValue());
        organizationDO.setName(organization.getName());
        organizationDO.setParentId(organization.getParentId() == null ? null : organization.getParentId().getValue());
        organizationDO.setSort(organization.getSort());
        organizationDO.setStatus(organization.getStatus().name());
        organizationDO.setDescription(organization.getDescription());
        organizationDO.setDeleted(false);
        return organizationDO;
    }

    public static Organization toDomain(OrganizationDO organizationDO) {
        if (organizationDO == null) {
            return null;
        }
        Organization organization = new Organization(new OrganizationId(organizationDO.getId()),
                organizationDO.getName(),
                organizationDO.getParentId() == null ? null : new OrganizationId(organizationDO.getParentId()),
                organizationDO.getSort(), OrganizationStatus.valueOf(organizationDO.getStatus()),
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

    public static Organization toDomain(OrganizationDO organizationDO, List<String> tagIds) {
        Organization organization = toDomain(organizationDO);
        if (organization != null) {
            organization.setTagIds(tagIds);
        }
        return organization;
    }

}
