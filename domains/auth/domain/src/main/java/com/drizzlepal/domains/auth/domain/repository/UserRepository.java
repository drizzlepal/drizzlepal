package com.drizzlepal.domains.auth.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.User;
import com.drizzlepal.domains.auth.domain.model.UserId;

public interface UserRepository {

    User save(User user);

    Optional<User> findById(UserId userId);

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

}
