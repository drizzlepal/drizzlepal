package com.drizzlepal.domains.auth.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.Organization;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationId;

public interface OrganizationRepository {

    Organization save(Organization organization);

    Optional<Organization> findById(OrganizationId organizationId);

    List<Organization> findAll();

    List<Organization> findByParentId(OrganizationId parentId);

    boolean existsById(OrganizationId organizationId);

    boolean existsByNameAndIdNot(String name, OrganizationId id);

    void deleteById(OrganizationId organizationId);

}
