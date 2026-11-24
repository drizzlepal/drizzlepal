package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableName;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

/** 技能-知识条目关联数据对象（无主键/无审计列）。 */
@TableName("resume.skill_knowledge_rel")
public class SkillKnowledgeRelInfraDataObj implements InfrastructureDataObject {

    /**
     * 技能 ID。
     */
    private String skillId;

    /**
     * 知识条目 ID。
     */
    private String knowledgeId;

    /**
     * 创建时间。
     */
    private LocalDateTime createdAt;

    /** 获取技能 ID。 */
    public String getSkillId() {
        return skillId;
    }

    /** 设置技能 ID。 */
    public void setSkillId(String skillId) {
        this.skillId = skillId;
    }

    /** 获取知识条目 ID。 */
    public String getKnowledgeId() {
        return knowledgeId;
    }

    /** 设置知识条目 ID。 */
    public void setKnowledgeId(String knowledgeId) {
        this.knowledgeId = knowledgeId;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
