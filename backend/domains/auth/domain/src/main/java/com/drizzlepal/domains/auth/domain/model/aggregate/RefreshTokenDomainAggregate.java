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

    /** 撤销宽限期过期时间：在该时间前，已撤销的令牌仍可被宽限使用一次。 */
    private LocalDateTime revokedGraceExpiresAt;

    /** 是否已在宽限期内使用过（防止宽限期令牌被重复利用）。 */
    private boolean usedInGracePeriod;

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
     * @param revokedGraceExpiresAt
     *        撤销宽限期过期时间
     * @param usedInGracePeriod
     *        是否已在宽限期内使用过
     */
    public RefreshTokenDomainAggregate(RefreshTokenIdDomainValueObj id, SessionIdDomainValueObj sessionId,
            String tokenHash, LocalDateTime expiresAt, RefreshTokenIdDomainValueObj rotatedFromId,
            LocalDateTime revokedAt, LocalDateTime revokedGraceExpiresAt, boolean usedInGracePeriod) {
        this.id = id;
        this.sessionId = sessionId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.rotatedFromId = rotatedFromId;
        this.revokedAt = revokedAt;
        this.revokedGraceExpiresAt = revokedGraceExpiresAt;
        this.usedInGracePeriod = usedInGracePeriod;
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

    /** 获取撤销宽限期过期时间。 */
    public LocalDateTime getRevokedGraceExpiresAt() {
        return revokedGraceExpiresAt;
    }

    /** 是否已在宽限期内使用过。 */
    public boolean isUsedInGracePeriod() {
        return usedInGracePeriod;
    }

    /**
     * 标记已在宽限期内使用过，防止该令牌被重复利用。
     */
    public void markUsedInGracePeriod() {
        this.usedInGracePeriod = true;
    }

    /**
     * 判断该撤销令牌是否仍处于宽限期内（可被一次性宽限使用）。
     *
     * @param now 当前时间
     * @return 在宽限期内返回 true，否则返回 false
     */
    public boolean isInGracePeriod(LocalDateTime now) {
        return this.getRevokedAt() != null
                && this.getRevokedGraceExpiresAt() != null
                && !this.getRevokedGraceExpiresAt().isBefore(now)
                && !this.usedInGracePeriod;
    }

    /**
     * 校验刷新令牌有效性，无效时抛出异常。
     * 已撤销但仍在宽限期内的令牌，可被一次性宽限通过。
     *
     * @param now
     *        当前时间
     */
    public void ensureRefreshTokenValid(LocalDateTime now) {
        if (this.getRevokedAt() != null && !this.isInGracePeriod(now)) {
            throw new InvalidRefreshTokenExceptionDomainException("刷新令牌已撤销");
        }
        if (!this.getExpiresAt().isAfter(now)) {
            throw new InvalidRefreshTokenExceptionDomainException("刷新令牌已过期");
        }
    }

}
