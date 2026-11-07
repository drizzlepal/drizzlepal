package com.drizzlepal.domains.resume.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** 创建/更新技能请求（create 与 update 字段一致）。 */
public class SkillInfraRequest implements InfrastructureRequest {

    /**
     * 技能名称。
     */
    @NotBlank
    private String name;

    /**
     * 技能类别。
     */
    private String category;

    /**
     * 熟练度（1~5）。
     */
    @NotNull
    @Min(1)
    @Max(5)
    private Integer proficiency;

    /**
     * 使用年限。
     */
    private Integer years;

    /**
     * 技能描述。
     */
    private String description;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Integer getProficiency() {
        return proficiency;
    }

    public void setProficiency(Integer proficiency) {
        this.proficiency = proficiency;
    }

    public Integer getYears() {
        return years;
    }

    public void setYears(Integer years) {
        this.years = years;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

}
