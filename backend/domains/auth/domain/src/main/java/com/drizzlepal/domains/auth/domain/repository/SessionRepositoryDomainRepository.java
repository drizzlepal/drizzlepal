package com.drizzlepal.domains.auth.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.SessionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface SessionRepositoryDomainRepository extends DomainRepository {

    SessionDomainAggregate save(SessionDomainAggregate session);

    Optional<SessionDomainAggregate> findById(SessionIdDomainValueObj sessionId);

    Optional<SessionDomainAggregate> findActiveById(SessionIdDomainValueObj sessionId);

    List<SessionDomainAggregate> findActiveByUserId(UserIdDomainValueObj userId);

    void revokeById(SessionIdDomainValueObj sessionId);

    void revokeByUserId(UserIdDomainValueObj userId);

}
