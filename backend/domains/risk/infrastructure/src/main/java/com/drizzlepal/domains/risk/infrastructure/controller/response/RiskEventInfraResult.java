package com.drizzlepal.domains.risk.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

/**
 * 风险事件响应体。
 */
public class RiskEventInfraResult implements InfrastructureResponse {

    /**
     * 风险事件标识。
     */
    private String id;

    /**
     * 风险事件所属场景。
     */
    private String scene;

    /**
     * 调用链追踪标识。
     */
    private String traceId;

    /**
     * 用户标识。
     */
    private String userId;

    /**
     * 设备或会话标识。
     */
    private String identifier;

    /**
     * 客户端 IP 地址。
     */
    private String ip;

    /**
     * 设备标识。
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
     * 风控决策结果。
     */
    private String decision;

    /**
     * 命中规则代码 JSON。
     */
    private String hitRuleCodesJson;

    /**
     * 风险事件描述信息。
     */
    private String message;

    /**
     * 事件发生时间。
     */
    private LocalDateTime occurredAt;

    /**
     * 记录创建时间。
     */
    private LocalDateTime createdAt;

    /** 无参构造。 */
    public RiskEventInfraResult() {}

    /** 全参构造。 */
    public RiskEventInfraResult(String id, String scene, String traceId, String userId, String identifier, String ip,
            String deviceId, int riskScore, String riskLevel, String decision, String hitRuleCodesJson, String message,
            LocalDateTime occurredAt, LocalDateTime createdAt) {
        this.id = id;
        this.scene = scene;
        this.traceId = traceId;
        this.userId = userId;
        this.identifier = identifier;
        this.ip = ip;
        this.deviceId = deviceId;
        this.riskScore = riskScore;
        this.riskLevel = riskLevel;
        this.decision = decision;
        this.hitRuleCodesJson = hitRuleCodesJson;
        this.message = message;
        this.occurredAt = occurredAt;
        this.createdAt = createdAt;
    }

    /** 获取风险事件标识。 */
    public String getId() {
        return id;
    }

    /** 获取风险事件所属场景。 */
    public String getScene() {
        return scene;
    }

    /** 获取调用链追踪标识。 */
    public String getTraceId() {
        return traceId;
    }

    /** 获取用户标识。 */
    public String getUserId() {
        return userId;
    }

    /** 获取设备或会话标识。 */
    public String getIdentifier() {
        return identifier;
    }

    /** 获取客户端 IP 地址。 */
    public String getIp() {
        return ip;
    }

    /** 获取设备标识。 */
    public String getDeviceId() {
        return deviceId;
    }

    /** 获取风险评分。 */
    public int getRiskScore() {
        return riskScore;
    }

    /** 获取风险等级。 */
    public String getRiskLevel() {
        return riskLevel;
    }

    /** 获取风控决策结果。 */
    public String getDecision() {
        return decision;
    }

    /** 获取命中规则代码 JSON。 */
    public String getHitRuleCodesJson() {
        return hitRuleCodesJson;
    }

    /** 获取风险事件描述信息。 */
    public String getMessage() {
        return message;
    }

    /** 获取事件发生时间。 */
    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    /** 获取记录创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
