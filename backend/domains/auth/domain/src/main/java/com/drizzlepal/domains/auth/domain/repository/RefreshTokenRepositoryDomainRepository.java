package com.drizzlepal.domains.auth.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.RefreshTokenDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface RefreshTokenRepositoryDomainRepository extends DomainRepository {

    /** 保存刷新令牌。 */
    RefreshTokenDomainAggregate save(RefreshTokenDomainAggregate refreshToken);

    /** 按 ID 查找刷新令牌。 */
    Optional<RefreshTokenDomainAggregate> findById(RefreshTokenIdDomainValueObj refreshTokenId);

    /** 按令牌哈希查找活跃刷新令牌。 */
    Optional<RefreshTokenDomainAggregate> findActiveByTokenHash(String tokenHash);

    /**
     * 按令牌哈希查找刷新令牌（包含已撤销但仍在宽限期内的令牌）。
     * 用于刷新令牌轮转的并发宽限场景。
     */
    Optional<RefreshTokenDomainAggregate> findByTokenHashIncludeRevoked(String tokenHash);

    /** 按会话 ID 查找活跃刷新令牌。 */
    Optional<RefreshTokenDomainAggregate> findActiveBySessionId(SessionIdDomainValueObj sessionId);

    /** 按 ID 撤销刷新令牌，并设置宽限期过期时间。 */
    void revokeById(RefreshTokenIdDomainValueObj refreshTokenId);

    /** 按会话 ID 撤销刷新令牌。 */
    void revokeBySessionId(SessionIdDomainValueObj sessionId);

}
