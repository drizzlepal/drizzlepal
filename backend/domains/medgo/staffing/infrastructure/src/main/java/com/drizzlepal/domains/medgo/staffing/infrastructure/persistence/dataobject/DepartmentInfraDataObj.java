package com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 科室表数据对象。 */
@TableName("medgo_department")
public class DepartmentInfraDataObj extends BaseAuditDO implements InfrastructureDataObject {

    /**
     * 科室名称
     */
    private String name;

    /**
     * 科室别名
     */
    private String alias;

    /**
     * 科室简介
     */
    private String description;

    /**
     * 排序值
     */
    private Integer sort;

    /** 获取科室名称。 */
    public String getName() {
        return name;
    }

    /** 设置科室名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取科室别名。 */
    public String getAlias() {
        return alias;
    }

    /** 设置科室别名。 */
    public void setAlias(String alias) {
        this.alias = alias;
    }

    /** 获取科室简介。 */
    public String getDescription() {
        return description;
    }

    /** 设置科室简介。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取排序值。 */
    public Integer getSort() {
        return sort;
    }

    /** 设置排序值。 */
    public void setSort(Integer sort) {
        this.sort = sort;
    }

}