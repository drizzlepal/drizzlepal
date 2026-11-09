package com.drizzlepal.domains.medgo.staffing.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import jakarta.validation.constraints.NotBlank;

/** 更新科室请求。 */
public class DepartmentUpdateInfraRequest implements InfrastructureRequest {

    /**
     * 科室名称
     */
    @NotBlank(message = "科室名称不能为空")
    private String name;

    /**
     * 科室别名
     */
    private String alias;

    /**
     * 科室描述
     */
    private String description;

    /**
     * 排序值
     */
    private int sort;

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

    /** 获取科室描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置科室描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取排序值。 */
    public int getSort() {
        return sort;
    }

    /** 设置排序值。 */
    public void setSort(int sort) {
        this.sort = sort;
    }

}