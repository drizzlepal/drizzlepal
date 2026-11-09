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

    /** 获取规则代码（唯一标识）。 */
    public String getCode() {
        return code;
    }

    /** 设置规则代码（唯一标识）。 */
    public void setCode(String code) {
        this.code = code;
    }

    /** 获取规则名称。 */
    public String getName() {
        return name;
    }

    /** 设置规则名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取规则场景。 */
    public String getScene() {
        return scene;
    }

    /** 设置规则场景。 */
    public void setScene(String scene) {
        this.scene = scene;
    }

    /** 获取规则优先级（数值越小优先级越高）。 */
    public int getPriority() {
        return priority;
    }

    /** 设置规则优先级（数值越小优先级越高）。 */
    public void setPriority(int priority) {
        this.priority = priority;
    }

    /** 获取规则条件 JSON。 */
    public String getConditionsJson() {
        return conditionsJson;
    }

    /** 设置规则条件 JSON。 */
    public void setConditionsJson(String conditionsJson) {
        this.conditionsJson = conditionsJson;
    }

    /** 获取命中后执行的动作。 */
    public String getAction() {
        return action;
    }

    /** 设置命中后执行的动作。 */
    public void setAction(String action) {
        this.action = action;
    }

    /** 获取拦截/提示信息。 */
    public String getMessage() {
        return message;
    }

    /** 设置拦截/提示信息。 */
    public void setMessage(String message) {
        this.message = message;
    }

    /** 获取规则状态。 */
    public String getStatus() {
        return status;
    }

    /** 设置规则状态。 */
    public void setStatus(String status) {
        this.status = status;
    }

}
