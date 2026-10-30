package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.OrganizationDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationIdDomainValueObj;

public interface OrganizationRepositoryDomainRepository extends DomainRepository {

    OrganizationDomainAggregate save(OrganizationDomainAggregate organization);

    Optional<OrganizationDomainAggregate> findById(OrganizationIdDomainValueObj organizationId);

    List<OrganizationDomainAggregate> findAll();

    List<OrganizationDomainAggregate> findByParentId(OrganizationIdDomainValueObj parentId);

    boolean existsById(OrganizationIdDomainValueObj organizationId);

    boolean existsByNameAndIdNot(String name, OrganizationIdDomainValueObj id);

    void deleteById(OrganizationIdDomainValueObj organizationId);

    PageResult<OrganizationDomainAggregate> findPage(int page, int size, String keyword);

}
