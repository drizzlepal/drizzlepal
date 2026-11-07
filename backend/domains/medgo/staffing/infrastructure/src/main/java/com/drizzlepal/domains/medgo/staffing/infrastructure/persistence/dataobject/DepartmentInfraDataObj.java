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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAlias() {
        return alias;
    }

    public void setAlias(String alias) {
        this.alias = alias;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

}