package com.drizzlepal.domains.auth.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 设置项数据对象。 */
@TableName("setting")
public class SettingInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /** 设置项编码。 */
    private String code;

    /** 设置项名称。 */
    private String name;

    /** 设置项描述。 */
    private String description;

    /** 设置项类型。 */
    private String settingType;

    /** 可选值（JSON 格式）。 */
    private String options;

    /** 占位符提示。 */
    private String placeholder;

    /** 是否必填。 */
    private boolean required;

    /** 排序号。 */
    private int sort;

    /** 获取设置项编码。 */
    public String getCode() {
        return code;
    }

    /** 设置设置项编码。 */
    public void setCode(String code) {
        this.code = code;
    }

    /** 获取设置项名称。 */
    public String getName() {
        return name;
    }

    /** 设置设置项名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取设置项描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置设置项描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取设置项类型。 */
    public String getSettingType() {
        return settingType;
    }

    /** 设置设置项类型。 */
    public void setSettingType(String settingType) {
        this.settingType = settingType;
    }

    /** 获取可选值（JSON 格式）。 */
    public String getOptions() {
        return options;
    }

    /** 设置可选值（JSON 格式）。 */
    public void setOptions(String options) {
        this.options = options;
    }

    /** 获取占位符提示。 */
    public String getPlaceholder() {
        return placeholder;
    }

    /** 设置占位符提示。 */
    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
    }

    /** 是否是否必填。 */
    public boolean isRequired() {
        return required;
    }

    /** 设置是否必填。 */
    public void setRequired(boolean required) {
        this.required = required;
    }

    /** 获取排序号。 */
    public int getSort() {
        return sort;
    }

    /** 设置排序号。 */
    public void setSort(int sort) {
        this.sort = sort;
    }

}
