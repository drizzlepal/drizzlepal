package com.drizzlepal.domains.auth.application.repository;

import com.drizzlepal.domains.common.application.repository.ApplicationRepository;

import java.util.Optional;

import com.drizzlepal.domains.auth.application.model.RefreshToken;
import com.drizzlepal.domains.auth.application.model.RefreshTokenId;
import com.drizzlepal.domains.auth.application.model.SessionId;

public interface RefreshTokenRepository extends ApplicationRepository<RefreshToken, RefreshTokenId> {

    RefreshToken save(RefreshToken refreshToken);

    Optional<RefreshToken> findById(RefreshTokenId refreshTokenId);

    Optional<RefreshToken> findActiveByTokenHash(String tokenHash);

    Optional<RefreshToken> findActiveBySessionId(SessionId sessionId);

    void revokeById(RefreshTokenId refreshTokenId);

    void revokeBySessionId(SessionId sessionId);

}
