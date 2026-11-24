package com.drizzlepal.domains.risk.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 风险事件持久化对象（不可变流水，无软删除）。
 */
@TableName("risk.risk_event")
public class RiskEventInfraDataObj implements InfrastructureDataObject {

    /**
     * 风险事件 ID。
     */
    @TableId(value = "id", type = IdType.INPUT)
    private String id;

    /**
     * 风控场景。
     */
    private String scene;

    /**
     * 调用链追踪 ID。
     */
    private String traceId;

    /**
     * 用户 ID。
     */
    private String userId;

    /**
     * 业务标识（如设备号、账号）。
     */
    private String identifier;

    /**
     * 客户端 IP。
     */
    private String ip;

    /**
     * 设备 ID。
     */
    private String deviceId;

    /**
     * 风险评分。
     */
    private int riskScore;

    /**
     * 风险等级。
     */
    private String riskLevel;

    /**
     * 风控决策。
     */
    private String decision;

    /**
     * 命中规则代码 JSON。
     */
    private String hitRuleCodesJson;

    /**
     * 拦截/提示信息。
     */
    private String message;

    /**
     * 事件发生时间。
     */
    private LocalDateTime occurredAt;

    /**
     * 创建时间。
     */
    private LocalDateTime createdAt;

    /**
     * 创建人。
     */
    private String createdBy;

    /** 获取风险事件 ID。 */
    public String getId() {
        return id;
    }

    /** 设置风险事件 ID。 */
    public void setId(String id) {
        this.id = id;
    }

    /** 获取风控场景。 */
    public String getScene() {
        return scene;
    }

    /** 设置风控场景。 */
    public void setScene(String scene) {
        this.scene = scene;
    }

    /** 获取调用链追踪 ID。 */
    public String getTraceId() {
        return traceId;
    }

    /** 设置调用链追踪 ID。 */
    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    /** 获取用户 ID。 */
    public String getUserId() {
        return userId;
    }

    /** 设置用户 ID。 */
    public void setUserId(String userId) {
        this.userId = userId;
    }

    /** 获取业务标识（如设备号、账号）。 */
    public String getIdentifier() {
        return identifier;
    }

    /** 设置业务标识（如设备号、账号）。 */
    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    /** 获取客户端 IP。 */
    public String getIp() {
        return ip;
    }

    /** 设置客户端 IP。 */
    public void setIp(String ip) {
        this.ip = ip;
    }

    /** 获取设备 ID。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 设置设备 ID。 */
    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    /** 获取风险评分。 */
    public int getRiskScore() {
        return riskScore;
    }

    /** 设置风险评分。 */
    public void setRiskScore(int riskScore) {
        this.riskScore = riskScore;
    }

    /** 获取风险等级。 */
    public String getRiskLevel() {
        return riskLevel;
    }

    /** 设置风险等级。 */
    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
    }

    /** 获取风控决策。 */
    public String getDecision() {
        return decision;
    }

    /** 设置风控决策。 */
    public void setDecision(String decision) {
        this.decision = decision;
    }

    /** 获取命中规则代码 JSON。 */
    public String getHitRuleCodesJson() {
        return hitRuleCodesJson;
    }

    /** 设置命中规则代码 JSON。 */
    public void setHitRuleCodesJson(String hitRuleCodesJson) {
        this.hitRuleCodesJson = hitRuleCodesJson;
    }

    /** 获取拦截/提示信息。 */
    public String getMessage() {
        return message;
    }

    /** 设置拦截/提示信息。 */
    public void setMessage(String message) {
        this.message = message;
    }

    /** 获取事件发生时间。 */
    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    /** 设置事件发生时间。 */
    public void setOccurredAt(LocalDateTime occurredAt) {
        this.occurredAt = occurredAt;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /** 获取创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 设置创建人。 */
    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }
}
