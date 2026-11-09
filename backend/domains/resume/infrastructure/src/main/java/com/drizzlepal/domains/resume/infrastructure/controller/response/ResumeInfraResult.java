package com.drizzlepal.domains.resume.infrastructure.controller.response;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 简历详情响应（含装配好的技能/项目列表与模板名称）。 */
public class ResumeInfraResult implements InfrastructureResponse {

    /**
     * 简历 ID。
     */
    private final String id;

    /**
     * 简历名称。
     */
    private final String name;

    /**
     * 目标岗位。
     */
    private final String targetPosition;

    /**
     * 状态。
     */
    private final String status;

    /**
     * 模板 ID。
     */
    private final String templateId;

    /**
     * 模板名称。
     */
    private final String templateName;

    /**
     * 个人档案 JSON 字符串。
     */
    private final String profile;

    /**
     * 技能列表。
     */
    private final List<SkillInfraResult> skills;

    /**
     * 项目经历列表。
     */
    private final List<ProjectInfraResult> projects;

    /**
     * 创建时间。
     */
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
    public ResumeInfraResult(String id, String name, String targetPosition, String status, String templateId,
            String templateName, String profile, List<SkillInfraResult> skills, List<ProjectInfraResult> projects,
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

    /** 获取简历 ID。 */
    public String getId() {
        return id;
    }

    /** 获取简历名称。 */
    public String getName() {
        return name;
    }

    /** 获取目标岗位。 */
    public String getTargetPosition() {
        return targetPosition;
    }

    /** 获取状态。 */
    public String getStatus() {
        return status;
    }

    /** 获取模板 ID。 */
    public String getTemplateId() {
        return templateId;
    }

    /** 获取模板名称。 */
    public String getTemplateName() {
        return templateName;
    }

    /** 获取个人档案 JSON 字符串。 */
    public String getProfile() {
        return profile;
    }

    /** 获取技能列表。 */
    public List<SkillInfraResult> getSkills() {
        return skills;
    }

    /** 获取项目经历列表。 */
    public List<ProjectInfraResult> getProjects() {
        return projects;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
