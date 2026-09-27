package com.drizzlepal.domains.medgo.staffing.application.command;

/** 创建科室命令。 */
public class CreateDepartmentCommand {

    private final String name;

    private final String alias;

    private final String description;

    private final int sort;

    /**
     * 构造创建科室命令。
     *
     * @param name
     *        科室名称
     * @param alias
     *        科室别名
     * @param description
     *        科室简介
     * @param sort
     *        排序值
     */
    public CreateDepartmentCommand(String name, String alias, String description, int sort) {
        this.name = name;
        this.alias = alias;
        this.description = description;
        this.sort = sort;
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