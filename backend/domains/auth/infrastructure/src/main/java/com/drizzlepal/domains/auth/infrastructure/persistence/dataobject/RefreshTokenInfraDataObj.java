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

    /** 获取主键 ID。 */
    public String getId() {
        return id;
    }

    /** 设置主键 ID。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取会话 ID。 */
    public String getSessionId() {
        return sessionId;
    }

    /** 设置会话 ID。 */
    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    /** 获取令牌哈希。 */
    public String getTokenHash() {
        return tokenHash;
    }

    /** 设置令牌哈希。 */
    public void setTokenHash(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    /** 获取过期时间。 */
    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    /** 设置过期时间。 */
    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    /** 获取轮换源令牌 ID。 */
    public String getRotatedFromId() {
        return rotatedFromId;
    }

    /** 设置轮换源令牌 ID。 */
    public void setRotatedFromId(String rotatedFromId) {
        this.rotatedFromId = rotatedFromId;
    }

    /** 获取撤销时间。 */
    public LocalDateTime getRevokedAt() {
        return revokedAt;
    }

    /** 设置撤销时间。 */
    public void setRevokedAt(LocalDateTime revokedAt) {
        this.revokedAt = revokedAt;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
