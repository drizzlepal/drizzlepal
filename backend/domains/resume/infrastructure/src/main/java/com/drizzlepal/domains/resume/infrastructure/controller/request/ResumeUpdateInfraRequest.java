package com.drizzlepal.domains.resume.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatusDomainEnum;

import jakarta.validation.constraints.NotBlank;

/** 更新简历请求（状态可空表示不变更）。 */
public class ResumeUpdateInfraRequest implements InfrastructureRequest {

    /**
     * 简历名称。
     */
    @NotBlank
    private String name;

    /**
     * 目标岗位。
     */
    private String targetPosition;

    /**
     * 模板 ID。
     */
    private String templateId;

    /**
     * 个人档案 JSON 字符串。
     */
    private String profile;

    /**
     * 简历状态。
     */
    private ResumeStatusDomainEnum status;

    /** 获取简历名称。 */
    public String getName() {
        return name;
    }

    /** 设置简历名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取目标岗位。 */
    public String getTargetPosition() {
        return targetPosition;
    }

    /** 设置目标岗位。 */
    public void setTargetPosition(String targetPosition) {
        this.targetPosition = targetPosition;
    }

    /** 获取模板 ID。 */
    public String getTemplateId() {
        return templateId;
    }

    /** 设置模板 ID。 */
    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    /** 获取个人档案 JSON 字符串。 */
    public String getProfile() {
        return profile;
    }

    /** 设置个人档案 JSON 字符串。 */
    public void setProfile(String profile) {
        this.profile = profile;
    }

    /** 获取简历状态。 */
    public ResumeStatusDomainEnum getStatus() {
        return status;
    }

    /** 设置简历状态。 */
    public void setStatus(ResumeStatusDomainEnum status) {
        this.status = status;
    }

}
