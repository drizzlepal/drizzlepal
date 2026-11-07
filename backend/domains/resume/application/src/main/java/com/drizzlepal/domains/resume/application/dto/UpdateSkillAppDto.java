package com.drizzlepal.domains.resume.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新技能命令。 */
public class UpdateSkillAppDto implements ApplicationDto {

    /** 技能 ID。 */
    private final String id;

    /** 技能名称。 */
    private final String name;

    /** 技能类别。 */
    private final String category;

    /** 熟练度（1~5）。 */
    private final int proficiency;

    /** 使用年限。 */
    private final Integer years;

    /** 描述。 */
    private final String description;

    /**
     * 构造更新技能命令。
     *
     * @param id
     *        技能 ID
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
    public UpdateSkillAppDto(String id, String name, String category, int proficiency, Integer years,
            String description) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.proficiency = proficiency;
        this.years = years;
        this.description = description;
    }

    public String getId() {
        return id;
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
