package com.drizzlepal.domains.resume.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableName;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

/** 简历-项目经历关联数据对象（无主键/无审计列）。 */
@TableName("resume_project_rel")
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

    public String getResumeId() {
        return resumeId;
    }

    public void setResumeId(String resumeId) {
        this.resumeId = resumeId;
    }

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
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
