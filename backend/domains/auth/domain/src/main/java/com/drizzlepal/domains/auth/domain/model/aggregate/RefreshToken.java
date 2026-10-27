package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.exception.InvalidRefreshTokenException;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenId;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionId;

public class RefreshToken extends AbstractDomainValueObject {

    private RefreshTokenId id;

    private SessionId sessionId;

    private String tokenHash;

    private LocalDateTime expiresAt;

    private RefreshTokenId rotatedFromId;

    private LocalDateTime revokedAt;

    /**
     * 构造刷新令牌。
     *
     * @param id            刷新令牌ID
     * @param sessionId     关联会话ID
     * @param tokenHash     令牌哈希值
     * @param expiresAt     过期时间
     * @param rotatedFromId 上一轮令牌ID
     * @param revokedAt     撤销时间
     */
    public RefreshToken(RefreshTokenId id, SessionId sessionId, String tokenHash, LocalDateTime expiresAt,
            RefreshTokenId rotatedFromId, LocalDateTime revokedAt) {
        this.id = id;
        this.sessionId = sessionId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.rotatedFromId = rotatedFromId;
        this.revokedAt = revokedAt;
    }

    public RefreshTokenId getId() {
        return id;
    }

    public SessionId getSessionId() {
        return sessionId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public RefreshTokenId getRotatedFromId() {
        return rotatedFromId;
    }

    public LocalDateTime getRevokedAt() {
        return revokedAt;
    }

    /**
     * 校验刷新令牌有效性，无效时抛出异常。
     *
     * @param now 当前时间
     */
    public void ensureRefreshTokenValid(LocalDateTime now) {
        if (this.getRevokedAt() != null) {
            throw new InvalidRefreshTokenException("刷新令牌已撤销");
        }
        if (!this.getExpiresAt().isAfter(now)) {
            throw new InvalidRefreshTokenException("刷新令牌已过期");
        }
    }

}
