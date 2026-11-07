package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableName;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

/** 技能-知识条目关联数据对象（无主键/无审计列）。 */
@TableName("skill_knowledge_rel")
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

    public String getSkillId() {
        return skillId;
    }

    public void setSkillId(String skillId) {
        this.skillId = skillId;
    }

    public String getKnowledgeId() {
        return knowledgeId;
    }

    public void setKnowledgeId(String knowledgeId) {
        this.knowledgeId = knowledgeId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
