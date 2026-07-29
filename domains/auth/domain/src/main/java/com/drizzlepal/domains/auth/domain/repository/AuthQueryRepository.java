package com.drizzlepal.domains.auth.domain.repository;

import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.PermissionId;
import com.drizzlepal.domains.auth.domain.model.ResourceId;
import com.drizzlepal.domains.auth.domain.model.SessionId;
import com.drizzlepal.domains.auth.domain.model.UserId;

public interface AuthQueryRepository {

    Set<PermissionId> findPermissionIdsByUserId(UserId userId);

    Set<ResourceId> findResourceIdsByUserId(UserId userId);

    boolean existsActiveSession(SessionId sessionId);

}
