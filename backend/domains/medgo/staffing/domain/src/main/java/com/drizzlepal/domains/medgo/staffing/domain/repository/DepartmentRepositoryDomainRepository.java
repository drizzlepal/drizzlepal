package com.drizzlepal.domains.medgo.staffing.domain.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DepartmentDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentIdDomainValueObj;

public interface DepartmentRepositoryDomainRepository extends DomainRepository {

    DepartmentDomainAggregate save(DepartmentDomainAggregate department);

    Optional<DepartmentDomainAggregate> findById(DepartmentIdDomainValueObj id);

    void deleteById(DepartmentIdDomainValueObj id);

    boolean existsByNameAndIdNot(String name, String id);

    List<DepartmentDomainAggregate> listByIds(Set<String> deptIds);

}