package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableName;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

/** 简历-项目经历关联数据对象（无主键/无审计列）。 */
@TableName("resume.resume_project_rel")
public class ResumeProjectRelInfraDataObj implements InfrastructureDataObject {

    /**
     * 简历 ID。
     */
    private String resumeId;

    /**
     * 项目经历 ID。
     */
    private String projectId;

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

    /** 获取项目经历 ID。 */
    public String getProjectId() {
        return projectId;
    }

    /** 设置项目经历 ID。 */
    public void setProjectId(String projectId) {
        this.projectId = projectId;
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
