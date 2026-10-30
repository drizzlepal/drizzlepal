package com.drizzlepal.domains.resume.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatusDomainEnum;

import jakarta.validation.constraints.NotBlank;

/** 更新简历请求（状态可空表示不变更）。 */
public  class ResumeUpdateInfraRequest implements InfrastructureRequest {

    @NotBlank
    private String name;

    private String targetPosition;

    private String templateId;

    private String profile;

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
