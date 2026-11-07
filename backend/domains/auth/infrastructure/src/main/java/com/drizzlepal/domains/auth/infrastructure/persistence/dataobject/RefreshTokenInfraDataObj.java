package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("refresh_tokens")
public class RefreshTokenInfraDataObj extends BaseDO implements InfrastructureDataObject {

    /** 主键 ID。 */
    @TableId(value = "id", type = IdType.INPUT)
    private String id;

    /** 会话 ID。 */
    private String sessionId;

    /** 令牌哈希。 */
    private String tokenHash;

    /** 过期时间。 */
    private LocalDateTime expiresAt;

    /** 轮换源令牌 ID。 */
    private String rotatedFromId;

    /** 撤销时间。 */
    private LocalDateTime revokedAt;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public void setTokenHash(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public String getRotatedFromId() {
        return rotatedFromId;
    }

    public void setRotatedFromId(String rotatedFromId) {
        this.rotatedFromId = rotatedFromId;
    }

    public LocalDateTime getRevokedAt() {
        return revokedAt;
    }

    public void setRevokedAt(LocalDateTime revokedAt) {
        this.revokedAt = revokedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
