package com.drizzlepal.domains.risk.infrastructure.controller.response;
import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

/**
 * 风险事件响应体。
 */
public  class RiskEventInfraResult implements InfrastructureResponse {

    private String id;

    private String scene;

    private String traceId;

    private String userId;

    private String identifier;

    private String ip;

    private String deviceId;

    private int riskScore;

    private String riskLevel;

    private String decision;

    private String hitRuleCodesJson;

    private String message;

    private LocalDateTime occurredAt;

    private LocalDateTime createdAt;

    /** 无参构造。 */
    public RiskEventInfraResult () {}

    /** 全参构造。 */
    public RiskEventInfraResult (String id, String scene, String traceId, String userId, String identifier, String ip,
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

    public String getId() {
        return id;
    }

    public String getScene() {
        return scene;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getUserId() {
        return userId;
    }

    public String getIdentifier() {
        return identifier;
    }

    public String getIp() {
        return ip;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public String getDecision() {
        return decision;
    }

    public String getHitRuleCodesJson() {
        return hitRuleCodesJson;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
