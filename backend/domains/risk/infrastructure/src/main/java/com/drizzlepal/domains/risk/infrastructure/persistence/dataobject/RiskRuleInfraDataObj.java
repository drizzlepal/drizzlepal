package com.drizzlepal.domains.risk.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/**
 * 风控规则持久化对象。
 */
@TableName("risk_rule")
public class RiskRuleInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 规则代码（唯一标识）。
     */
    private String code;

    /**
     * 规则名称。
     */
    private String name;

    /**
     * 规则场景。
     */
    private String scene;

    /**
     * 规则优先级（数值越小优先级越高）。
     */
    private int priority;

    /**
     * 规则条件 JSON。
     */
    private String conditionsJson;

    /**
     * 命中后执行的动作。
     */
    private String action;

    /**
     * 拦截/提示信息。
     */
    private String message;

    /**
     * 规则状态。
     */
    private String status;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getScene() {
        return scene;
    }

    public void setScene(String scene) {
        this.scene = scene;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public String getConditionsJson() {
        return conditionsJson;
    }

    public void setConditionsJson(String conditionsJson) {
        this.conditionsJson = conditionsJson;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

}
