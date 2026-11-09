package com.drizzlepal.domains.auth.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface SessionRepositoryDomainRepository extends DomainRepository {

    /** 保存会话。 */
    SessionDomainAggregate save(SessionDomainAggregate session);

    /** 按 ID 查找会话。 */
    Optional<SessionDomainAggregate> findById(SessionIdDomainValueObj sessionId);

    /** 按 ID 查找活跃会话。 */
    Optional<SessionDomainAggregate> findActiveById(SessionIdDomainValueObj sessionId);

    /** 按用户 ID 查找活跃会话列表。 */
    List<SessionDomainAggregate> findActiveByUserId(UserIdDomainValueObj userId);

    /** 按 ID 撤销会话。 */
    void revokeById(SessionIdDomainValueObj sessionId);

    /** 按用户 ID 撤销所有会话。 */
    void revokeByUserId(UserIdDomainValueObj userId);

}
