package com.drizzlepal.domains.medgo.staffing.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.Department;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentId;

public interface DepartmentRepository extends DomainRepository<Department, DepartmentId> {

    Department save(Department department);

    Optional<Department> findById(DepartmentId id);

    void deleteById(DepartmentId id);

    boolean existsByNameAndIdNot(String name, String id);

}