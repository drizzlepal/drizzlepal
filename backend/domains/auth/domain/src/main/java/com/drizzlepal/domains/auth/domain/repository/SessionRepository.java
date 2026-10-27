package com.drizzlepal.domains.auth.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.Session;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface SessionRepository extends DomainRepository {

    Session save(Session session);

    Optional<Session> findById(SessionId sessionId);

    Optional<Session> findActiveById(SessionId sessionId);

    List<Session> findActiveByUserId(UserId userId);

    void revokeById(SessionId sessionId);

    void revokeByUserId(UserId userId);

}
