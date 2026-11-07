package com.drizzlepal.domains.resume.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 技能响应。 */
public class SkillInfraResult implements InfrastructureResponse {

    /**
     * 技能 ID。
     */
    private final String id;

    /**
     * 技能名称。
     */
    private final String name;

    /**
     * 技能类别。
     */
    private final String category;

    /**
     * 熟练度（1~5）。
     */
    private final int proficiency;

    /**
     * 使用年限。
     */
    private final Integer years;

    /**
     * 描述。
     */
    private final String description;

    /**
     * 关联知识条目 ID 列表。
     */
    private final List<String> knowledgeIds;

    /**
     * 创建时间。
     */
    private final LocalDateTime createdAt;

    /**
     * 构造技能响应。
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
     * @param knowledgeIds
     *        关联知识条目 ID 列表
     * @param createdAt
     *        创建时间
     */
    public SkillInfraResult(String id, String name, String category, int proficiency, Integer years, String description,
            List<String> knowledgeIds, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.proficiency = proficiency;
        this.years = years;
        this.description = description;
        this.knowledgeIds = knowledgeIds;
        this.createdAt = createdAt;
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

    public List<String> getKnowledgeIds() {
        return knowledgeIds;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
