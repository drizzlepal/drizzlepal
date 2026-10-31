package com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 科室响应。 */
public class DepartmentInfraResult implements InfrastructureResponse {

    private final String id;

    private final String name;

    private final String alias;

    private final String description;

    private final int sort;

    /**
     * 构造科室响应。
     *
     * @param id
     *        科室标识
     * @param name
     *        科室名称
     * @param alias
     *        科室别名
     * @param description
     *        科室简介
     * @param sort
     *        排序值
     */
    public DepartmentInfraResult(String id, String name, String alias, String description, int sort) {
        this.id = id;
        this.name = name;
        this.alias = alias;
        this.description = description;
        this.sort = sort;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAlias() {
        return alias;
    }

    public String getDescription() {
        return description;
    }

    public int getSort() {
        return sort;
    }

}