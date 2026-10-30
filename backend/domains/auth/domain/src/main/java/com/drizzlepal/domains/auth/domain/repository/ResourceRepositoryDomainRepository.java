package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.ResourceDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;

public interface ResourceRepositoryDomainRepository extends DomainRepository {

    ResourceDomainAggregate save(ResourceDomainAggregate resource);

    Optional<ResourceDomainAggregate> findById(ResourceIdDomainValueObj resourceId);

    List<ResourceDomainAggregate> findAll();

    void deleteById(ResourceIdDomainValueObj resourceId);

    PageResult<ResourceDomainAggregate> findPage(int page, int size, String keyword);

}
