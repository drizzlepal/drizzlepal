package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("sessions")
public class SessionInfraDataObj extends BaseDO implements InfrastructureDataObject {

    /** 主键 ID。 */
    @TableId(value = "id", type = IdType.INPUT)
    private String id;

    /** 用户 ID。 */
    private String userId;

    /** 设备类型。 */
    private String deviceType;

    /** 设备 ID。 */
    private String deviceId;

    /** 客户端 IP。 */
    private String clientIp;

    /** 用户代理。 */
    private String userAgent;

    /** 会话状态。 */
    private String status;

    /** 签发时间。 */
    private LocalDateTime issuedAt;

    /** 最后访问时间。 */
    private LocalDateTime lastAccessAt;

    /** 过期时间。 */
    private LocalDateTime expiresAt;

    /** 撤销时间。 */
    private LocalDateTime revokedAt;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 更新时间。 */
    private LocalDateTime updatedAt;

    /** 获取主键 ID。 */
    public String getId() {
        return id;
    }

    /** 设置主键 ID。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取用户 ID。 */
    public String getUserId() {
        return userId;
    }

    /** 设置用户 ID。 */
    public void setUserId(String userId) {
        this.userId = userId;
    }

    /** 获取设备类型。 */
    public String getDeviceType() {
        return deviceType;
    }

    /** 设置设备类型。 */
    public void setDeviceType(String deviceType) {
        this.deviceType = deviceType;
    }

    /** 获取设备 ID。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 设置设备 ID。 */
    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    /** 获取客户端 IP。 */
    public String getClientIp() {
        return clientIp;
    }

    /** 设置客户端 IP。 */
    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
    }

    /** 获取用户代理。 */
    public String getUserAgent() {
        return userAgent;
    }

    /** 设置用户代理。 */
    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    /** 获取会话状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置会话状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

    /** 获取签发时间。 */
    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    /** 设置签发时间。 */
    public void setIssuedAt(LocalDateTime issuedAt) {
        this.issuedAt = issuedAt;
    }

    /** 获取最后访问时间。 */
    public LocalDateTime getLastAccessAt() {
        return lastAccessAt;
    }

    /** 设置最后访问时间。 */
    public void setLastAccessAt(LocalDateTime lastAccessAt) {
        this.lastAccessAt = lastAccessAt;
    }

    /** 获取过期时间。 */
    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    /** 设置过期时间。 */
    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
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

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** 设置更新时间。 */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

}
