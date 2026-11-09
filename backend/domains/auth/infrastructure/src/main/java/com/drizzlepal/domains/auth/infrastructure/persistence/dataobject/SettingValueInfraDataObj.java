package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 设置值数据对象。 */
@TableName("setting_value")
public class SettingValueInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /** 设置项 ID。 */
    private String settingId;

    /** 作用域类型。 */
    private String scopeType;

    /** 作用域 ID。 */
    private String scopeId;

    /** 设置值。 */
    private String value;

    /** 获取设置项 ID。 */
    public String getSettingId() {
        return settingId;
    }

    /** 设置设置项 ID。 */
    public void setSettingId(String settingId) {
        this.settingId = settingId;
    }

    /** 获取作用域类型。 */
    public String getScopeType() {
        return scopeType;
    }

    /** 设置作用域类型。 */
    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
    }

    /** 获取作用域 ID。 */
    public String getScopeId() {
        return scopeId;
    }

    /** 设置作用域 ID。 */
    public void setScopeId(String scopeId) {
        this.scopeId = scopeId;
    }

    /** 获取设置值。 */
    public String getValue() {
        return value;
    }

    /** 设置设置值。 */
    public void setValue(String value) {
        this.value = value;
    }

}
