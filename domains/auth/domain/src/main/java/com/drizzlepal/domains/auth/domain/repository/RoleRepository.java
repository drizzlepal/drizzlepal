package com.drizzlepal.domains.auth.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.Role;
import com.drizzlepal.domains.auth.domain.model.RoleId;

public interface RoleRepository {

    Role save(Role role);

    Optional<Role> findById(RoleId roleId);

}
