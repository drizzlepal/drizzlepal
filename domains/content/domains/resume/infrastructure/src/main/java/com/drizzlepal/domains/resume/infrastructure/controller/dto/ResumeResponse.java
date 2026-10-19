package com.drizzlepal.domains.resume.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

import java.time.LocalDateTime;
import java.util.List;

/** 简历详情响应（含装配好的技能/项目列表与模板名称）。 */
public class ResumeResponse implements InfrastructureResponse {

    private final String id;

    private final String name;

    private final String targetPosition;

    private final String status;

    private final String templateId;

    private final String templateName;

    private final String profile;

    private final List<SkillResponse> skills;

    private final List<ProjectResponse> projects;

    private final LocalDateTime createdAt;

    /**
     * 构造简历响应。
     *
     * @param id
     *        简历 ID
     * @param name
     *        简历名称
     * @param targetPosition
     *        目标岗位
     * @param status
     *        状态
     * @param templateId
     *        模板 ID
     * @param templateName
     *        模板名称
     * @param profile
     *        个人档案 JSON 字符串
     * @param skills
     *        技能列表
     * @param projects
     *        项目经历列表
     * @param createdAt
     *        创建时间
     */
    public ResumeResponse(String id, String name, String targetPosition, String status, String templateId,
            String templateName, String profile, List<SkillResponse> skills, List<ProjectResponse> projects,
            LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.targetPosition = targetPosition;
        this.status = status;
        this.templateId = templateId;
        this.templateName = templateName;
        this.profile = profile;
        this.skills = skills;
        this.projects = projects;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getTargetPosition() {
        return targetPosition;
    }

    public String getStatus() {
        return status;
    }

    public String getTemplateId() {
        return templateId;
    }

    public String getTemplateName() {
        return templateName;
    }

    public String getProfile() {
        return profile;
    }

    public List<SkillResponse> getSkills() {
        return skills;
    }

    public List<ProjectResponse> getProjects() {
        return projects;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
