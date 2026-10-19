package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;

import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;

public interface UserRepository extends DomainRepository<User, UserId> {

    User save(User user);

    Optional<User> findById(UserId userId);

    Optional<User> findByUsernameOrId(String identifier);

    boolean existsByUsername(String username);

    void deleteById(UserId userId);

}
