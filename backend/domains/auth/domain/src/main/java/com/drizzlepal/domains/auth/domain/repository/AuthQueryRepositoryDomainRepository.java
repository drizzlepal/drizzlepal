package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;

import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;

public interface AuthQueryRepositoryDomainRepository extends DomainRepository {

    Set<PermissionIdDomainValueObj> findPermissionIdsByUserId(UserIdDomainValueObj userId);

    Set<RoleIdDomainValueObj> findRoleIdsByUserId(UserIdDomainValueObj userId);

    Set<ResourceIdDomainValueObj> findResourceIdsByUserId(UserIdDomainValueObj userId);

    boolean existsActiveSession(SessionIdDomainValueObj sessionId);

}
