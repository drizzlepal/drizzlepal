package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.Permission;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;

public interface PermissionRepository extends DomainRepository {

    Permission save(Permission permission);

    Optional<Permission> findById(PermissionId permissionId);

    List<Permission> findAll();

    boolean existsByNameAndIdNot(String name, PermissionId id);

    void deleteById(PermissionId permissionId);

    PageResult<Permission> findPage(int page, int size, String keyword);

}
