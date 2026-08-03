package com.drizzlepal.domains.auth.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.Permission;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;

public interface PermissionRepository {

    Permission save(Permission permission);

    Optional<Permission> findById(PermissionId permissionId);

    List<Permission> findAll();

    boolean existsByNameAndIdNot(String name, PermissionId id);

    void deleteById(PermissionId permissionId);

}
