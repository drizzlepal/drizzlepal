package com.drizzlepal.domains.auth.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.RefreshToken;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenId;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface RefreshTokenRepository extends DomainRepository {

    RefreshToken save(RefreshToken refreshToken);

    Optional<RefreshToken> findById(RefreshTokenId refreshTokenId);

    Optional<RefreshToken> findActiveByTokenHash(String tokenHash);

    Optional<RefreshToken> findActiveBySessionId(SessionId sessionId);

    void revokeById(RefreshTokenId refreshTokenId);

    void revokeBySessionId(SessionId sessionId);

}
