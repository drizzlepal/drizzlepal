package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableName;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

/** 简历-技能关联数据对象（无主键/无审计列）。 */
@TableName("resume_skill_rel")
public class ResumeSkillRelInfraDataObj implements InfrastructureDataObject {

    /**
     * 简历 ID。
     */
    private String resumeId;

    /**
     * 技能 ID。
     */
    private String skillId;

    /**
     * 排序序号。
     */
    private Integer sort;

    /**
     * 创建时间。
     */
    private LocalDateTime createdAt;

    public String getResumeId() {
        return resumeId;
    }

    public void setResumeId(String resumeId) {
        this.resumeId = resumeId;
    }

    public String getSkillId() {
        return skillId;
    }

    public void setSkillId(String skillId) {
        this.skillId = skillId;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
