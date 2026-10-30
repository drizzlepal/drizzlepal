package com.drizzlepal.domains.risk.infrastructure.controller.response;
import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

/**
 * 风控规则响应体。
 */
public  class RiskRuleInfraResult implements InfrastructureResponse {

    private String id;

    private String code;

    private String name;

    private String scene;

    private int priority;

    private String conditionsJson;

    private String action;

    private String message;

    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private String createdBy;

    private String updatedBy;

    /** 无参构造。 */
    public RiskRuleInfraResult () {}

    /** 全参构造。 */
    public RiskRuleInfraResult (String id, String code, String name, String scene, int priority, String conditionsJson,
            String action, String message, String status, LocalDateTime createdAt, LocalDateTime updatedAt,
            String createdBy, String updatedBy) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.scene = scene;
        this.priority = priority;
        this.conditionsJson = conditionsJson;
        this.action = action;
        this.message = message;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
    }

    public String getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getScene() {
        return scene;
    }

    public int getPriority() {
        return priority;
    }

    public String getConditionsJson() {
        return conditionsJson;
    }

    public String getAction() {
        return action;
    }

    public String getMessage() {
        return message;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }
}
