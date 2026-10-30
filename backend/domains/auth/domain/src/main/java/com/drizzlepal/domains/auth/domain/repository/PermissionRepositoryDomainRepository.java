package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.PermissionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;

public interface PermissionRepositoryDomainRepository extends DomainRepository {

    PermissionDomainAggregate save(PermissionDomainAggregate permission);

    Optional<PermissionDomainAggregate> findById(PermissionIdDomainValueObj permissionId);

    List<PermissionDomainAggregate> findAll();

    boolean existsByNameAndIdNot(String name, PermissionIdDomainValueObj id);

    void deleteById(PermissionIdDomainValueObj permissionId);

    PageResult<PermissionDomainAggregate> findPage(int page, int size, String keyword);

}
