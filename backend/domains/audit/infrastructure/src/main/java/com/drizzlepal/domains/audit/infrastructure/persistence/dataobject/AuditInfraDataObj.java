package com.drizzlepal.domains.audit.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 认证审计日志持久化对象（不可变事件，无软删除/审计列）。
 */
@TableName("audit.audit_logs")
public class AuditInfraDataObj implements InfrastructureDataObject {

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.INPUT)
    private String id;

    /**
     * 链路追踪标识
     */
    private String traceId;

    /**
     * 事件发生时间
     */
    private LocalDateTime occurredAt;

    /**
     * 事件类型（审计事件/权限检查/资源访问等审计事件）。
     */
    private String event;

    /**
     * 审计标识（账号/手机号/资源编码等）。
     */
    private String identifier;

    /**
     * 用户编码
     */
    private String userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 会话编码
     */
    private String sessionId;

    /**
     * 终端类型（Web/App等）
     */
    private String terminal;

    /**
     * 设备编码
     */
    private String deviceId;

    /**
     * 客户端IP
     */
    private String clientIp;

    /**
     * 国家
     */
    private String country;

    /**
     * 省份
     */
    private String province;

    /**
     * 城市
     */
    private String city;

    /**
     * 用户代理字符串
     */
    private String userAgent;

    /**
     * 失败原因
     */
    private String failReason;

    /**
     * 资源标识（权限审计事件的资源编码，如菜单/按钮/接口代码）
     */
    private String resourceId;

    /**
     * 操作结果（权限审计事件：granted/denied/resolved 等）
     */
    private String result;

    /**
     * 详情（权限审计事件的失败原因或补充说明）
     */
    private String detail;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /** 获取主键ID。 */
    public String getId() {
        return id;
    }

    /** 设置主键ID。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取链路追踪标识。 */
    public String getTraceId() {
        return traceId;
    }

    /** 设置链路追踪标识。 */
    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    /** 获取事件发生时间。 */
    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    /** 设置事件发生时间。 */
    public void setOccurredAt(LocalDateTime occurredAt) {
        this.occurredAt = occurredAt;
    }

    /** 获取事件类型（审计事件等）。 */
    public String getEvent() {
        return event;
    }

    /** 设置事件类型（审计事件等）。 */
    public void setEvent(String event) {
        this.event = event;
    }

    /** 获取审计标识（手机号/邮箱/用户名等）。 */
    public String getIdentifier() {
        return identifier;
    }

    /** 设置审计标识（手机号/邮箱/用户名等）。 */
    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    /** 获取用户编码。 */
    public String getUserId() {
        return userId;
    }

    /** 设置用户编码。 */
    public void setUserId(String userId) {
        this.userId = userId;
    }

    /** 获取用户名。 */
    public String getUsername() {
        return username;
    }

    /** 设置用户名。 */
    public void setUsername(String username) {
        this.username = username;
    }

    /** 获取会话编码。 */
    public String getSessionId() {
        return sessionId;
    }

    /** 设置会话编码。 */
    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    /** 获取终端类型（Web/App等）。 */
    public String getTerminal() {
        return terminal;
    }

    /** 设置终端类型（Web/App等）。 */
    public void setTerminal(String terminal) {
        this.terminal = terminal;
    }

    /** 获取设备编码。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 设置设备编码。 */
    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    /** 获取客户端IP。 */
    public String getClientIp() {
        return clientIp;
    }

    /** 设置客户端IP。 */
    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
    }

    /** 获取国家。 */
    public String getCountry() {
        return country;
    }

    /** 设置国家。 */
    public void setCountry(String country) {
        this.country = country;
    }

    /** 获取省份。 */
    public String getProvince() {
        return province;
    }

    /** 设置省份。 */
    public void setProvince(String province) {
        this.province = province;
    }

    /** 获取城市。 */
    public String getCity() {
        return city;
    }

    /** 设置城市。 */
    public void setCity(String city) {
        this.city = city;
    }

    /** 获取用户代理字符串。 */
    public String getUserAgent() {
        return userAgent;
    }

    /** 设置用户代理字符串。 */
    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    /** 获取失败原因。 */
    public String getFailReason() {
        return failReason;
    }

    /** 设置失败原因。 */
    public void setFailReason(String failReason) {
        this.failReason = failReason;
    }

    /** 获取资源标识（权限审计事件的资源编码）。 */
    public String getResourceId() {
        return resourceId;
    }

    /** 设置资源标识。 */
    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    /** 获取操作结果（granted/denied/resolved 等）。 */
    public String getResult() {
        return result;
    }

    /** 设置操作结果。 */
    public void setResult(String result) {
        this.result = result;
    }

    /** 获取详情（权限审计事件的失败原因或补充说明）。 */
    public String getDetail() {
        return detail;
    }

    /** 设置详情。 */
    public void setDetail(String detail) {
        this.detail = detail;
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
