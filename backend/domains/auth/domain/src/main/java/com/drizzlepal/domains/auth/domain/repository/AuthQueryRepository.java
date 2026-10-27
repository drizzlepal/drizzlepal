package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;

import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;

public interface AuthQueryRepository extends DomainRepository {

    Set<PermissionId> findPermissionIdsByUserId(UserId userId);

    Set<RoleId> findRoleIdsByUserId(UserId userId);

    Set<ResourceId> findResourceIdsByUserId(UserId userId);

    boolean existsActiveSession(SessionId sessionId);

}
