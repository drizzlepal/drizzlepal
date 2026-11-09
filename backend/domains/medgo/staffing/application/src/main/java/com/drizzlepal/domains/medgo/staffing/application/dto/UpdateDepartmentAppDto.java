package com.drizzlepal.domains.medgo.staffing.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新科室命令。 */
public class UpdateDepartmentAppDto implements ApplicationDto {

    /**
     * 科室标识
     */
    private final String id;

    /**
     * 科室名称
     */
    private final String name;

    /**
     * 科室别名
     */
    private final String alias;

    /**
     * 科室简介
     */
    private final String description;

    /**
     * 排序值
     */
    private final int sort;

    /**
     * 构造更新科室命令。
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
    public UpdateDepartmentAppDto(String id, String name, String alias, String description, int sort) {
        this.id = id;
        this.name = name;
        this.alias = alias;
        this.description = description;
        this.sort = sort;
    }

    /** 获取科室标识。 */
    public String getId() {
        return id;
    }

    /** 获取科室名称。 */
    public String getName() {
        return name;
    }

    /** 获取科室别名。 */
    public String getAlias() {
        return alias;
    }

    /** 获取科室简介。 */
    public String getDescription() {
        return description;
    }

    /** 获取排序值。 */
    public int getSort() {
        return sort;
    }

}