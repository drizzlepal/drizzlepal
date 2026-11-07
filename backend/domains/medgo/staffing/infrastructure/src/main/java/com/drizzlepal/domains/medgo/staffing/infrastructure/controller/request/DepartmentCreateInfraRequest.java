package com.drizzlepal.domains.medgo.staffing.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import jakarta.validation.constraints.NotBlank;

/** 创建科室请求。 */
public class DepartmentCreateInfraRequest implements InfrastructureRequest {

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

    public int getSort() {
        return sort;
    }

    public void setSort(int sort) {
        this.sort = sort;
    }

}