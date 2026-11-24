package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableName;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

/** 简历-技能关联数据对象（无主键/无审计列）。 */
@TableName("resume.resume_skill_rel")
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

    /** 获取简历 ID。 */
    public String getResumeId() {
        return resumeId;
    }

    /** 设置简历 ID。 */
    public void setResumeId(String resumeId) {
        this.resumeId = resumeId;
    }

    /** 获取技能 ID。 */
    public String getSkillId() {
        return skillId;
    }

    /** 设置技能 ID。 */
    public void setSkillId(String skillId) {
        this.skillId = skillId;
    }

    /** 获取排序序号。 */
    public Integer getSort() {
        return sort;
    }

    /** 设置排序序号。 */
    public void setSort(Integer sort) {
        this.sort = sort;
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
