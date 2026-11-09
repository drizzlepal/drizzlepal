package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.domain.exception.InvalidSessionExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SessionStatusDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;

public class SessionDomainAggregate extends AbstractAuditableAggregate {

    /** 会话 ID。 */
    private SessionIdDomainValueObj id;

    /** 用户 ID。 */
    private UserIdDomainValueObj userId;

    /** 设备类型。 */
    private String deviceType;

    /** 设备标识。 */
    private String deviceId;

    /** 客户端 IP。 */
    private String clientIp;

    /** 用户代理字符串。 */
    private String userAgent;

    /** 会话状态。 */
    private SessionStatusDomainValueObj status;

    /** 签发时间。 */
    private LocalDateTime issuedAt;

    /** 最近访问时间。 */
    private LocalDateTime lastAccessAt;

    /** 过期时间。 */
    private LocalDateTime expiresAt;

    /** 撤销时间。 */
    private LocalDateTime revokedAt;

    /**
     * 构造会话。
     *
     * @param id
     *        会话ID
     * @param userId
     *        用户ID
     * @param deviceType
     *        设备类型
     * @param deviceId
     *        设备标识
     * @param clientIp
     *        客户端IP
     * @param userAgent
     *        用户代理
     * @param status
     *        会话状态
     * @param issuedAt
     *        签发时间
     * @param lastAccessAt
     *        最近访问时间
     * @param expiresAt
     *        过期时间
     * @param revokedAt
     *        撤销时间
     */
    public SessionDomainAggregate(SessionIdDomainValueObj id, UserIdDomainValueObj userId, String deviceType,
            String deviceId, String clientIp, String userAgent, SessionStatusDomainValueObj status,
            LocalDateTime issuedAt, LocalDateTime lastAccessAt, LocalDateTime expiresAt, LocalDateTime revokedAt) {
        this.id = id;
        this.userId = userId;
        this.deviceType = deviceType;
        this.deviceId = deviceId;
        this.clientIp = clientIp;
        this.userAgent = userAgent;
        this.status = status;
        this.issuedAt = issuedAt;
        this.lastAccessAt = lastAccessAt;
        this.expiresAt = expiresAt;
        this.revokedAt = revokedAt;
    }

    /** 获取会话 ID。 */
    public SessionIdDomainValueObj getId() {
        return id;
    }

    /** 获取用户 ID。 */
    public UserIdDomainValueObj getUserId() {
        return userId;
    }

    /** 获取设备类型。 */
    public String getDeviceType() {
        return deviceType;
    }

    /** 获取设备标识。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 获取客户端 IP。 */
    public String getClientIp() {
        return clientIp;
    }

    /** 获取用户代理字符串。 */
    public String getUserAgent() {
        return userAgent;
    }

    /** 获取会话状态。 */
    public SessionStatusDomainValueObj getStatus() {
        return status;
    }

    /** 获取签发时间。 */
    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    /** 获取最近访问时间。 */
    public LocalDateTime getLastAccessAt() {
        return lastAccessAt;
    }

    /** 获取过期时间。 */
    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    /** 获取撤销时间。 */
    public LocalDateTime getRevokedAt() {
        return revokedAt;
    }

    /**
     * 撤销会话：启用 → 已撤销。启用时才发生迁移，已撤销/已过期视为终止态幂等，避免重复登出报错。
     */
    public void revoke() {
        if (this.status != SessionStatusDomainValueObj.ACTIVE) {
            return;
        }
        this.status = SessionStatusDomainValueObj.REVOKED;
        this.revokedAt = LocalDateTime.now();
    }

    /**
     * 将会话置为过期：启用 → 已过期。启用时才发生迁移，已撤销/已过期视为终止态幂等。
     */
    public void expire() {
        if (this.status != SessionStatusDomainValueObj.ACTIVE) {
            return;
        }
        this.status = SessionStatusDomainValueObj.EXPIRED;
    }

    /**
     * 校验会话有效性，无效时抛出异常。
     *
     * @param now
     *        当前时间
     */
    public void ensureSessionValid(LocalDateTime now) {
        if (this.getStatus() != SessionStatusDomainValueObj.ACTIVE) {
            throw new InvalidSessionExceptionDomainException("会话已失效");
        }
        if (this.getRevokedAt() != null) {
            throw new InvalidSessionExceptionDomainException("会话已撤销");
        }
        if (!this.getExpiresAt().isAfter(now)) {
            throw new InvalidSessionExceptionDomainException("会话已过期");
        }
    }

}
