package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;

import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;

public interface AuthQueryRepositoryDomainRepository extends DomainRepository {

    /** 按用户 ID 查找权限 ID 集合。 */
    Set<PermissionIdDomainValueObj> findPermissionIdsByUserId(UserIdDomainValueObj userId);

    /** 按用户 ID 查找角色 ID 集合。 */
    Set<RoleIdDomainValueObj> findRoleIdsByUserId(UserIdDomainValueObj userId);

    /** 按用户 ID 查找资源 ID 集合。 */
    Set<ResourceIdDomainValueObj> findResourceIdsByUserId(UserIdDomainValueObj userId);

    /** 判断会话是否处于活跃状态。 */
    boolean existsActiveSession(SessionIdDomainValueObj sessionId);

}
