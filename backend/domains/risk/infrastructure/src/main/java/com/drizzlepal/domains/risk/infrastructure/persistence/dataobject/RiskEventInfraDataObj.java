package com.drizzlepal.domains.risk.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 风险事件持久化对象（不可变流水，无软删除）。
 */
@TableName("risk_event")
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

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getScene() {
        return scene;
    }

    public void setScene(String scene) {
        this.scene = scene;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(int riskScore) {
        this.riskScore = riskScore;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getHitRuleCodesJson() {
        return hitRuleCodesJson;
    }

    public void setHitRuleCodesJson(String hitRuleCodesJson) {
        this.hitRuleCodesJson = hitRuleCodesJson;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(LocalDateTime occurredAt) {
        this.occurredAt = occurredAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }
}
