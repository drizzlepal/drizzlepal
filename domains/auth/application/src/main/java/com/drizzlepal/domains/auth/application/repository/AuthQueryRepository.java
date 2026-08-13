package com.drizzlepal.domains.auth.application.repository;

import java.util.Set;

import com.drizzlepal.domains.auth.application.model.SessionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;

public interface AuthQueryRepository {

    Set<PermissionId> findPermissionIdsByUserId(UserId userId);

    Set<RoleId> findRoleIdsByUserId(UserId userId);

    Set<ResourceId> findResourceIdsByUserId(UserId userId);

    boolean existsActiveSession(SessionId sessionId);

}
