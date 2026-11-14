package com.drizzlepal.domains.resume.domain.model.aggregate;

import java.util.List;
import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;

/** 技能聚合：个人技能条目，含熟练度与关联知识条目引用。 */
public class SkillDomainAggregate extends AbstractAuditableAggregate {

    /**
     * 最小熟练度
     */
    private static final int MIN_PROFICIENCY = 1;

    /**
     * 最大熟练度
     */
    private static final int MAX_PROFICIENCY = 5;

    /**
     * 技能标识
     */
    private final SkillIdDomainValueObj id;

    /**
     * 归属用户标识
     */
    private final String ownerId;

    /**
     * 技能名称
     */
    private String name;

    /**
     * 技能类别
     */
    private String category;

    /**
     * 熟练度（1~5）
     */
    private int proficiency;

    /**
     * 使用年限
     */
    private Integer years;

    /**
     * 描述
     */
    private String description;

    /**
     * 关联知识条目标识列表
     */
    private List<String> knowledgeIds;

    /**
     * 构造技能聚合。
     *
     * @param id
     *        技能标识
     * @param ownerId
     *        归属用户标识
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
     *        关联知识条目标识列表
     */
    public SkillDomainAggregate(SkillIdDomainValueObj id, String ownerId, String name, String category, int proficiency,
            Integer years, String description, List<String> knowledgeIds) {
        this.id = requireNotNull(id, "技能标识不能为空");
        this.ownerId = requireText(ownerId, "技能归属用户不能为空");
        this.name = requireText(name, "技能名称不能为空");
        this.category = category;
        this.proficiency = requireProficiency(proficiency);
        this.years = years;
        this.description = description;
        this.knowledgeIds = normalizeIds(knowledgeIds);
    }

    /** 获取技能标识。 */
    public SkillIdDomainValueObj getId() {
        return id;
    }

    /** 获取归属用户标识。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 获取技能名称。 */
    public String getName() {
        return name;
    }

    /** 设置技能名称。 */
    public void setName(String name) {
        this.name = requireText(name, "技能名称不能为空");
    }

    /** 获取技能类别。 */
    public String getCategory() {
        return category;
    }

    /** 设置技能类别。 */
    public void setCategory(String category) {
        this.category = category;
    }

    /** 获取熟练度。 */
    public int getProficiency() {
        return proficiency;
    }

    /** 设置熟练度。 */
    public void setProficiency(int proficiency) {
        this.proficiency = requireProficiency(proficiency);
    }

    /** 获取使用年限。 */
    public Integer getYears() {
        return years;
    }

    /** 设置使用年限。 */
    public void setYears(Integer years) {
        this.years = years;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取关联知识条目标识列表。 */
    public List<String> getKnowledgeIds() {
        return knowledgeIds;
    }

    /** 设置关联知识条目标识列表。 */
    public void setKnowledgeIds(List<String> knowledgeIds) {
        this.knowledgeIds = normalizeIds(knowledgeIds);
    }

    /**
     * 更新技能基本信息。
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
    public void updateInfo(String name, String category, int proficiency, Integer years, String description) {
        this.name = requireText(name, "技能名称不能为空");
        this.category = category;
        this.proficiency = requireProficiency(proficiency);
        this.years = years;
        this.description = description;
    }

    /**
     * 替换关联知识条目标识列表（归一化后设置）。
     *
     * @param knowledgeIds
     *        新知识条目 ID 列表
     */
    public void replaceKnowledgeIds(List<String> knowledgeIds) {
        this.knowledgeIds = normalizeIds(knowledgeIds);
    }

    private static int requireProficiency(int proficiency) {
        if (proficiency < MIN_PROFICIENCY || proficiency > MAX_PROFICIENCY) {
            throw new IllegalArgumentException("技能熟练度必须在1~5之间: " + proficiency);
        }
        return proficiency;
    }

    private static List<String> normalizeIds(List<String> ids) {
        if (ids == null) {
            return List.of();
        }
        return ids.stream().filter(Objects::nonNull).filter(value -> !value.isBlank()).distinct().toList();
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private static <T> T requireNotNull(T value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

}
