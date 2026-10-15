package com.drizzlepal.domains.resume.application.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

/** 创建技能命令。 */
public class CreateSkillCommand extends AbstractApplicationCommand {

    private final String name;

    private final String category;

    private final int proficiency;

    private final Integer years;

    private final String description;

    /**
     * 构造创建技能命令。
     *
     * @param name
     *        技能名称
     * @param category
     *        技能类别
     * @param proficiency
     *        熟练度（1~5）
     * @param years
     *        使用年限
     * @param description
     *        描述
     */
    public CreateSkillCommand(String name, String category, int proficiency, Integer years, String description) {
        this.name = name;
        this.category = category;
        this.proficiency = proficiency;
        this.years = years;
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public int getProficiency() {
        return proficiency;
    }

    public Integer getYears() {
        return years;
    }

    public String getDescription() {
        return description;
    }

}
