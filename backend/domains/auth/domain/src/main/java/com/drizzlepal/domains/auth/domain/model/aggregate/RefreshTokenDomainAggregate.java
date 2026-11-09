package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.exception.InvalidRefreshTokenExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.valueobject.RefreshTokenIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;

public class RefreshTokenDomainAggregate extends AbstractAuditableAggregate {

    /** 刷新令牌 ID。 */
    private RefreshTokenIdDomainValueObj id;

    /** 关联会话 ID。 */
    private SessionIdDomainValueObj sessionId;

    /** 令牌哈希值。 */
    private String tokenHash;

    /** 过期时间。 */
    private LocalDateTime expiresAt;

    /** 上一轮令牌 ID。 */
    private RefreshTokenIdDomainValueObj rotatedFromId;

    /** 撤销时间。 */
    private LocalDateTime revokedAt;

    /**
     * 构造刷新令牌。
     *
     * @param id
     *        刷新令牌ID
     * @param sessionId
     *        关联会话ID
     * @param tokenHash
     *        令牌哈希值
     * @param expiresAt
     *        过期时间
     * @param rotatedFromId
     *        上一轮令牌ID
     * @param revokedAt
     *        撤销时间
     */
    public RefreshTokenDomainAggregate(RefreshTokenIdDomainValueObj id, SessionIdDomainValueObj sessionId,
            String tokenHash, LocalDateTime expiresAt, RefreshTokenIdDomainValueObj rotatedFromId,
            LocalDateTime revokedAt) {
        this.id = id;
        this.sessionId = sessionId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.rotatedFromId = rotatedFromId;
        this.revokedAt = revokedAt;
    }

    /** 获取刷新令牌 ID。 */
    public RefreshTokenIdDomainValueObj getId() {
        return id;
    }

    /** 获取关联会话 ID。 */
    public SessionIdDomainValueObj getSessionId() {
        return sessionId;
    }

    /** 获取令牌哈希值。 */
    public String getTokenHash() {
        return tokenHash;
    }

    /** 获取过期时间。 */
    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    /** 获取上一轮令牌 ID。 */
    public RefreshTokenIdDomainValueObj getRotatedFromId() {
        return rotatedFromId;
    }

    /** 获取撤销时间。 */
    public LocalDateTime getRevokedAt() {
        return revokedAt;
    }

    /**
     * 校验刷新令牌有效性，无效时抛出异常。
     *
     * @param now
     *        当前时间
     */
    public void ensureRefreshTokenValid(LocalDateTime now) {
        if (this.getRevokedAt() != null) {
            throw new InvalidRefreshTokenExceptionDomainException("刷新令牌已撤销");
        }
        if (!this.getExpiresAt().isAfter(now)) {
            throw new InvalidRefreshTokenExceptionDomainException("刷新令牌已过期");
        }
    }

}
