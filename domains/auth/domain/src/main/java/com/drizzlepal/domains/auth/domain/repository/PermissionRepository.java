package com.drizzlepal.domains.auth.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.Permission;
import com.drizzlepal.domains.auth.domain.model.PermissionId;

public interface PermissionRepository {

    Permission save(Permission permission);

    Optional<Permission> findById(PermissionId permissionId);

}
