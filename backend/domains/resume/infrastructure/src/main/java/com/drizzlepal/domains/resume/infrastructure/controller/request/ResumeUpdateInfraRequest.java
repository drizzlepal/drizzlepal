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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTargetPosition() {
        return targetPosition;
    }

    public void setTargetPosition(String targetPosition) {
        this.targetPosition = targetPosition;
    }

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public String getProfile() {
        return profile;
    }

    public void setProfile(String profile) {
        this.profile = profile;
    }

    public ResumeStatusDomainEnum getStatus() {
        return status;
    }

    public void setStatus(ResumeStatusDomainEnum status) {
        this.status = status;
    }

}
