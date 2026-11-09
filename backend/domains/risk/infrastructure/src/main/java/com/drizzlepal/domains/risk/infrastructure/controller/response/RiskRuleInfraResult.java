package com.drizzlepal.domains.risk.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

/**
 * 风控规则响应体。
 */
public class RiskRuleInfraResult implements InfrastructureResponse {

    /**
     * 风控规则标识。
     */
    private String id;

    /**
     * 规则代码，唯一标识。
     */
    private String code;

    /**
     * 规则名称。
     */
    private String name;

    /**
     * 规则所属场景。
     */
    private String scene;

    /**
     * 规则优先级，数值越小优先级越高。
     */
    private int priority;

    /**
     * 规则条件 JSON 表达式。
     */
    private String conditionsJson;

    /**
     * 规则命中后的动作。
     */
    private String action;

    /**
     * 规则描述信息。
     */
    private String message;

    /**
     * 规则状态。
     */
    private String status;

    /**
     * 记录创建时间。
     */
    private LocalDateTime createdAt;

    /**
     * 记录更新时间。
     */
    private LocalDateTime updatedAt;

    /**
     * 记录创建人。
     */
    private String createdBy;

    /**
     * 记录更新人。
     */
    private String updatedBy;

    /** 无参构造。 */
    public RiskRuleInfraResult() {}

    /** 全参构造。 */
    public RiskRuleInfraResult(String id, String code, String name, String scene, int priority, String conditionsJson,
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

    /** 获取风控规则标识。 */
    public String getId() {
        return id;
    }

    /** 获取规则代码，唯一标识。 */
    public String getCode() {
        return code;
    }

    /** 获取规则名称。 */
    public String getName() {
        return name;
    }

    /** 获取规则所属场景。 */
    public String getScene() {
        return scene;
    }

    /** 获取规则优先级，数值越小优先级越高。 */
    public int getPriority() {
        return priority;
    }

    /** 获取规则条件 JSON 表达式。 */
    public String getConditionsJson() {
        return conditionsJson;
    }

    /** 获取规则命中后的动作。 */
    public String getAction() {
        return action;
    }

    /** 获取规则描述信息。 */
    public String getMessage() {
        return message;
    }

    /** 获取规则状态。 */
    public String getStatus() {
        return status;
    }

    /** 获取记录创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取记录更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** 获取记录创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 获取记录更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }
}
