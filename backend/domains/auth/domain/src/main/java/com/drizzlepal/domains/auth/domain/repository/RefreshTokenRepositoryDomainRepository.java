package com.drizzlepal.domains.auth.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.RefreshTokenDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface RefreshTokenRepositoryDomainRepository extends DomainRepository {

    RefreshTokenDomainAggregate save(RefreshTokenDomainAggregate refreshToken);

    Optional<RefreshTokenDomainAggregate> findById(RefreshTokenIdDomainValueObj refreshTokenId);

    Optional<RefreshTokenDomainAggregate> findActiveByTokenHash(String tokenHash);

    Optional<RefreshTokenDomainAggregate> findActiveBySessionId(SessionIdDomainValueObj sessionId);

    void revokeById(RefreshTokenIdDomainValueObj refreshTokenId);

    void revokeBySessionId(SessionIdDomainValueObj sessionId);

}
