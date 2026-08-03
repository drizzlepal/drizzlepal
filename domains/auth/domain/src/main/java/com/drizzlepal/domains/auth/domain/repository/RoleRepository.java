package com.drizzlepal.domains.auth.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.Role;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;

public interface RoleRepository {

    Role save(Role role);

    Optional<Role> findById(RoleId roleId);

    List<Role> findAll();

    boolean existsByNameAndIdNot(String name, RoleId id);

    void deleteById(RoleId roleId);

}
