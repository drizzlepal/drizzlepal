package com.drizzlepal.domains.auth.application.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.application.model.Session;
import com.drizzlepal.domains.auth.application.model.SessionId;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;

public interface SessionRepository {

    Session save(Session session);

    Optional<Session> findById(SessionId sessionId);

    Optional<Session> findActiveById(SessionId sessionId);

    List<Session> findActiveByUserId(UserId userId);

    void revokeById(SessionId sessionId);

    void revokeByUserId(UserId userId);

}
