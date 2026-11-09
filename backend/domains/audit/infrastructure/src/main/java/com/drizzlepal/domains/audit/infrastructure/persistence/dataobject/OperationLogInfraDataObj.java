package com.drizzlepal.domains.audit.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 操作审核日志持久化对象（不可变事件，无软删除/审计列）。
 */
@TableName("operation_logs")
public class OperationLogInfraDataObj implements InfrastructureDataObject {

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
     * 操作用户编码
     */
    private String userId;

    /**
     * 操作用户名
     */
    private String username;

    /**
     * 模块编码
     */
    private String module;

    /**
     * 动作编码
     */
    private String action;

    /**
     * HTTP方法
     */
    private String method;

    /**
     * 请求路径
     */
    private String path;

    /**
     * 目标类型
     */
    private String targetType;

    /**
     * 目标编码
     */
    private String targetId;

    /**
     * 参数脱敏摘要
     */
    private String paramsDigest;

    /**
     * 操作结果
     */
    private String result;

    /**
     * 错误码
     */
    private String errorCode;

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
     * 设备编码
     */
    private String deviceId;

    /**
     * 耗时（毫秒）
     */
    private Integer costMs;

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

    /** 获取操作用户编码。 */
    public String getUserId() {
        return userId;
    }

    /** 设置操作用户编码。 */
    public void setUserId(String userId) {
        this.userId = userId;
    }

    /** 获取操作用户名。 */
    public String getUsername() {
        return username;
    }

    /** 设置操作用户名。 */
    public void setUsername(String username) {
        this.username = username;
    }

    /** 获取模块编码。 */
    public String getModule() {
        return module;
    }

    /** 设置模块编码。 */
    public void setModule(String module) {
        this.module = module;
    }

    /** 获取动作编码。 */
    public String getAction() {
        return action;
    }

    /** 设置动作编码。 */
    public void setAction(String action) {
        this.action = action;
    }

    /** 获取HTTP方法。 */
    public String getMethod() {
        return method;
    }

    /** 设置HTTP方法。 */
    public void setMethod(String method) {
        this.method = method;
    }

    /** 获取请求路径。 */
    public String getPath() {
        return path;
    }

    /** 设置请求路径。 */
    public void setPath(String path) {
        this.path = path;
    }

    /** 获取目标类型。 */
    public String getTargetType() {
        return targetType;
    }

    /** 设置目标类型。 */
    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    /** 获取目标编码。 */
    public String getTargetId() {
        return targetId;
    }

    /** 设置目标编码。 */
    public void setTargetId(String targetId) {
        this.targetId = targetId;
    }

    /** 获取参数脱敏摘要。 */
    public String getParamsDigest() {
        return paramsDigest;
    }

    /** 设置参数脱敏摘要。 */
    public void setParamsDigest(String paramsDigest) {
        this.paramsDigest = paramsDigest;
    }

    /** 获取操作结果。 */
    public String getResult() {
        return result;
    }

    /** 设置操作结果。 */
    public void setResult(String result) {
        this.result = result;
    }

    /** 获取错误码。 */
    public String getErrorCode() {
        return errorCode;
    }

    /** 设置错误码。 */
    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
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

    /** 获取设备编码。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 设置设备编码。 */
    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    /** 获取耗时（毫秒）。 */
    public Integer getCostMs() {
        return costMs;
    }

    /** 设置耗时（毫秒）。 */
    public void setCostMs(Integer costMs) {
        this.costMs = costMs;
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
