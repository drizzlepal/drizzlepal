package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.RoleDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;

public interface RoleRepositoryDomainRepository extends DomainRepository {

    RoleDomainAggregate save(RoleDomainAggregate role);

    Optional<RoleDomainAggregate> findById(RoleIdDomainValueObj roleId);

    List<RoleDomainAggregate> findAll();

    boolean existsByNameAndIdNot(String name, RoleIdDomainValueObj id);

    void deleteById(RoleIdDomainValueObj roleId);

    PageResult<RoleDomainAggregate> findPage(int page, int size, String keyword);

}
